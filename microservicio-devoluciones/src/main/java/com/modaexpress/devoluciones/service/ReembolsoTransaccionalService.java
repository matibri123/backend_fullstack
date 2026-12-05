package com.modaexpress.devoluciones.service;

import com.modaexpress.devoluciones.dto.OperacionReembolso;
import com.modaexpress.devoluciones.dto.ReembolsoResponse;
import com.modaexpress.devoluciones.model.*;
import com.modaexpress.devoluciones.repository.ReembolsoRepository;
import com.modaexpress.devoluciones.integration.PagosClient;
import com.modaexpress.devoluciones.exception.*;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.security.core.Authentication;
import org.springframework.security.authentication.AnonymousAuthenticationToken;

import java.time.Instant;

@Service
public class ReembolsoTransaccionalService {

    private final ReembolsoRepository reembolsoRepository;
    private final EstadoReembolsoService estadoService;
    private final HistorialDevolucionService historialService;
    private final EntityManager entityManager;

    public ReembolsoTransaccionalService(
            ReembolsoRepository reembolsoRepository,
            EstadoReembolsoService estadoService,
            HistorialDevolucionService historialService,
            EntityManager entityManager) {

        this.reembolsoRepository = reembolsoRepository;
        this.estadoService = estadoService;
        this.historialService = historialService;
        this.entityManager = entityManager;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public OperacionReembolso prepararEjecucion(
            Long devolucionId,
            Authentication authentication) {

        String responsable = exigirAdministrador(authentication);

        Reembolso reembolso = buscarConBloqueo(devolucionId);

        estadoService.validarTransicion(
            reembolso.getEstado(),
            EstadoReembolso.EN_PROCESAMIENTO
        );

        if (reembolso.getDevolucion().getEstado()
                != EstadoDevolucion.EN_PROCESAMIENTO) {

            throw new ConflictoDevolucionException(
                "La devolucion no se encuentra en procesamiento"
            );
        }

        reembolso.setEstado(
            EstadoReembolso.EN_PROCESAMIENTO
        );

        reembolso.setIntentos(
            reembolso.getIntentos() + 1
        );

        reembolso.setFechaUltimoIntento(Instant.now());

        reembolso.setCodigoError(null);
        reembolso.setMensajeError(null);

        reembolsoRepository.save(reembolso);

        registrar(
            reembolso,
            "INICIAR_REEMBOLSO",
            responsable
        );

        entityManager.flush();

        return convertir(reembolso);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public OperacionReembolso prepararConciliacion(
            Long devolucionId,
            Authentication authentication) {

        exigirAdministrador(authentication);

        Reembolso reembolso = buscarConBloqueo(devolucionId);

        if (!estadoService.requiereConciliacion(
                reembolso.getEstado())) {

            throw new ConflictoDevolucionException(
                "El reembolso no requiere conciliacion"
            );
        }

        return convertir(reembolso);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public ReembolsoResponse registrarResultado(
            Long devolucionId,
            PagosClient.ResultadoReembolso resultado,
            Authentication authentication) {

        String responsable = exigirAdministrador(authentication);

        Reembolso reembolso = buscarConBloqueo(devolucionId);

        if (estadoService.esEstadoFinal(
                reembolso.getEstado())) {

            return ReembolsoResponse.fromEntity(reembolso);
        }

        if (!estadoService.requiereConciliacion(
                reembolso.getEstado())) {

            throw new ConflictoDevolucionException(
                "No existe una ejecucion pendiente de confirmacion"
            );
        }

        EstadoReembolso nuevo =
            EstadoReembolso.EN_CONCILIACION;

        if (resultadoValido(reembolso, resultado)) {

            switch (resultado.estado()) {

                case CONFIRMADA -> {

                    if (resultado.referenciaExterna() != null
                            && !resultado.referenciaExterna().isBlank()
                            && resultado.referenciaExterna().length() <= 150) {

                        nuevo = EstadoReembolso.COMPLETADO;

                        reembolso.setReferenciaExterna(
                            resultado.referenciaExterna()
                        );

                        reembolso.setFechaCompletado(
                            Instant.now()
                        );
                    }
                }

                case RECHAZADA ->
                    nuevo = EstadoReembolso.FALLIDO;

                case PENDIENTE, INCIERTA ->
                    nuevo = EstadoReembolso.EN_CONCILIACION;
            }
        }

        if (reembolso.getEstado() != nuevo) {

            estadoService.validarTransicion(
                reembolso.getEstado(),
                nuevo
            );

            reembolso.setEstado(nuevo);
        }

        if (nuevo == EstadoReembolso.COMPLETADO) {

            reembolso.setCodigoError(null);
            reembolso.setMensajeError(null);

        } else if (nuevo == EstadoReembolso.FALLIDO) {

            reembolso.setCodigoError("PAGO_RECHAZADO");

            reembolso.setMensajeError(
                "El servicio de pagos rechazo el reembolso"
            );

        } else {

            reembolso.setCodigoError("RESULTADO_INCIERTO");

            reembolso.setMensajeError(
                "El resultado requiere conciliacion"
            );
        }

        reembolsoRepository.save(reembolso);

        registrar(
            reembolso,
            "RESULTADO_REEMBOLSO_" + nuevo.name(),
            responsable
        );

        entityManager.flush();

        return ReembolsoResponse.fromEntity(reembolso);
    }

    private boolean resultadoValido(
            Reembolso reembolso,
            PagosClient.ResultadoReembolso resultado) {

        return resultado != null
            && resultado.estado() != null
            && resultado.monto() != null
            && reembolso.getMonto().compareTo(
                resultado.monto()
            ) == 0
            && reembolso.getMoneda().equals(
                resultado.moneda()
            );
    }

    private Reembolso buscarConBloqueo(
            Long devolucionId) {

        if (devolucionId == null || devolucionId <= 0) {

            throw new OperacionInvalidaException(
                "Identificador de devolucion invalido"
            );
        }

        Devolucion devolucion = entityManager.find(
            Devolucion.class,
            devolucionId,
            LockModeType.PESSIMISTIC_WRITE
        );

        if (devolucion == null) {

            throw new RecursoNoEncontradoException(
                "Devolucion no encontrada"
            );
        }

        Long reembolsoId = reembolsoRepository
            .findByDevolucion_Id(devolucionId)
            .orElseThrow(() ->
                new RecursoNoEncontradoException(
                    "Reembolso no encontrado"
                )
            ).getId();

        return entityManager.find(
            Reembolso.class,
            reembolsoId,
            LockModeType.PESSIMISTIC_WRITE
        );
    }

    private OperacionReembolso convertir(
            Reembolso reembolso) {

        return new OperacionReembolso(
            reembolso.getId(),
            reembolso.getDevolucion().getId(),
            reembolso.getPagoId(),
            reembolso.getMonto(),
            reembolso.getMoneda(),
            reembolso.getClaveIdempotencia()
        );
    }

    private void registrar(
            Reembolso reembolso,
            String accion,
            String responsable) {

        Devolucion devolucion = reembolso.getDevolucion();

        historialService.registrar(
            devolucion,
            devolucion.getEstado(),
            devolucion.getEstado(),
            accion,
            responsable,
            "ROLE_ADMIN",
            reembolso.getEstado().name()
        );
    }

    private String exigirAdministrador(
            Authentication authentication) {

        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken
                || authentication.getName() == null
                || authentication.getName().isBlank()
                || authentication.getName().length() > 254
                || authentication.getAuthorities().stream()
                    .noneMatch(authority ->
                        "ROLE_ADMIN".equals(
                            authority.getAuthority()
                        )
                    )) {

            throw new AccesoDenegadoException(
                "Se requieren permisos de administrador"
            );
        }

        return authentication.getName();
    }
}
