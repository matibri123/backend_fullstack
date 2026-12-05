package com.modaexpress.auditoria.controller;

import com.modaexpress.auditoria.dto.*;
import com.modaexpress.auditoria.model.*;
import com.modaexpress.auditoria.service.*;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityRequirementEntry;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/auditoria")
@Tag(
    name = "Auditoria y Seguridad",
    description = "Gestion de eventos, alertas y estadisticas de seguridad"
)
public class AuditoriaController {

    private final AuditoriaService auditoriaService;
    private final AlertaService alertaService;
    private final EstadisticasService estadisticasService;

    public AuditoriaController(
            AuditoriaService auditoriaService,
            AlertaService alertaService,
            EstadisticasService estadisticasService) {

        this.auditoriaService = auditoriaService;
        this.alertaService = alertaService;
        this.estadisticasService = estadisticasService;
    }

    @Operation(
        summary = "Registrar un evento de auditoria",
        description = "Registra eventos enviados por microservicios autorizados. Requiere X-Service-Name y X-API-Key."
    )
    @SecurityRequirement(combine = {
        @SecurityRequirementEntry(name = "serviceName"),
        @SecurityRequirementEntry(name = "apiKeyAuth")
    })
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Evento registrado correctamente"),
        @ApiResponse(responseCode = "400", description = "Datos invalidos"),
        @ApiResponse(responseCode = "401", description = "Credenciales invalidas"),
        @ApiResponse(responseCode = "403", description = "Identidad del servicio incorrecta")
    })
    @PostMapping("/eventos")
    @PreAuthorize("hasRole('SERVICIO')")
    public ResponseEntity<EventoResponse> registrarEvento(

            @Valid @RequestBody EventoRequest request,

            @Parameter(hidden = true)
            Authentication authentication) {

        if (authentication == null
                || !authentication.isAuthenticated()) {

            throw new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "Servicio no autenticado"
            );
        }

        if (!authentication.getName()
                .equals(request.microservicio())) {

            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "El servicio no coincide con la identidad autenticada"
            );
        }

        return ResponseEntity
            .status(HttpStatus.CREATED)
            .body(auditoriaService.registrarEvento(request));
    }

    @Operation(
        summary = "Listar eventos de auditoria",
        description = "Consulta eventos paginados. Permite utilizar un filtro a la vez. Acceso exclusivo para administradores."
    )
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Eventos obtenidos correctamente"),
        @ApiResponse(responseCode = "400", description = "Filtros o paginacion invalidos"),
        @ApiResponse(responseCode = "401", description = "Token invalido o ausente"),
        @ApiResponse(responseCode = "403", description = "Permisos insuficientes")
    })
    @GetMapping("/eventos")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Page<EventoResponse>> listarEventos(

            @Parameter(description = "Tipo de evento")
            @RequestParam(required = false)
            TipoEvento tipoEvento,

            @Parameter(description = "Nivel de severidad")
            @RequestParam(required = false)
            NivelSeveridad severidad,

            @Parameter(description = "Nombre del microservicio")
            @RequestParam(required = false)
            String microservicio,

            @Parameter(description = "Identificador de correlacion")
            @RequestParam(required = false)
            String correlationId,

            @Parameter(description = "Numero de pagina", example = "0")
            @RequestParam(defaultValue = "0")
            int page,

            @Parameter(description = "Cantidad de registros por pagina, entre 1 y 100", example = "20")
            @RequestParam(defaultValue = "20")
            int size) {

        Pageable pageable = crearPaginacion(
            page, size, "fecha"
        );

        int filtros = 0;

        if (tipoEvento != null) filtros++;
        if (severidad != null) filtros++;
        if (microservicio != null) filtros++;
        if (correlationId != null) filtros++;

        if (filtros > 1) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Utilice un filtro a la vez"
            );
        }

        if (tipoEvento != null) {
            return ResponseEntity.ok(
                auditoriaService.buscarPorTipo(
                    tipoEvento, pageable
                )
            );
        }

        if (severidad != null) {
            return ResponseEntity.ok(
                auditoriaService.buscarPorSeveridad(
                    severidad, pageable
                )
            );
        }

        if (microservicio != null) {
            return ResponseEntity.ok(
                auditoriaService.buscarPorMicroservicio(
                    microservicio, pageable
                )
            );
        }

        if (correlationId != null) {
            return ResponseEntity.ok(
                auditoriaService.buscarPorCorrelationId(
                    correlationId, pageable
                )
            );
        }

        return ResponseEntity.ok(
            auditoriaService.listarEventos(pageable)
        );
    }

    @Operation(
        summary = "Buscar evento por ID",
        description = "Obtiene los detalles de un evento de auditoria mediante su identificador."
    )
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Evento encontrado"),
        @ApiResponse(responseCode = "400", description = "Identificador invalido"),
        @ApiResponse(responseCode = "401", description = "Token invalido o ausente"),
        @ApiResponse(responseCode = "403", description = "Permisos insuficientes"),
        @ApiResponse(responseCode = "404", description = "Evento no encontrado")
    })
    @GetMapping("/eventos/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<EventoResponse> buscarEvento(

            @Parameter(description = "ID del evento", example = "1")
            @PathVariable Long id) {

        return ResponseEntity.ok(
            auditoriaService.buscarPorId(id)
        );
    }

    @Operation(
        summary = "Listar alertas de seguridad",
        description = "Consulta alertas paginadas. Permite filtrar por estado o severidad, utilizando un filtro a la vez."
    )
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Alertas obtenidas correctamente"),
        @ApiResponse(responseCode = "400", description = "Filtros o paginacion invalidos"),
        @ApiResponse(responseCode = "401", description = "Token invalido o ausente"),
        @ApiResponse(responseCode = "403", description = "Permisos insuficientes")
    })
    @GetMapping("/alertas")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Page<AlertaResponse>> listarAlertas(

            @Parameter(description = "Estado de la alerta")
            @RequestParam(required = false)
            EstadoAlerta estado,

            @Parameter(description = "Nivel de severidad")
            @RequestParam(required = false)
            NivelSeveridad severidad,

            @Parameter(description = "Numero de pagina", example = "0")
            @RequestParam(defaultValue = "0")
            int page,

            @Parameter(description = "Cantidad de alertas por pagina, entre 1 y 100", example = "20")
            @RequestParam(defaultValue = "20")
            int size) {

        Pageable pageable = crearPaginacion(
            page, size, "fechaCreacion"
        );

        if (estado != null && severidad != null) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Utilice un filtro a la vez"
            );
        }

        if (estado != null) {
            return ResponseEntity.ok(
                alertaService.buscarPorEstado(
                    estado, pageable
                )
            );
        }

        if (severidad != null) {
            return ResponseEntity.ok(
                alertaService.buscarPorSeveridad(
                    severidad, pageable
                )
            );
        }

        return ResponseEntity.ok(
            alertaService.listarAlertas(pageable)
        );
    }

    @Operation(
        summary = "Obtener estadisticas de seguridad",
        description = "Devuelve indicadores de eventos, autenticaciones, accesos denegados, tokens invalidos y alertas para el dashboard administrativo."
    )
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Estadisticas obtenidas correctamente"),
        @ApiResponse(responseCode = "401", description = "Token invalido o ausente"),
        @ApiResponse(responseCode = "403", description = "Permisos insuficientes")
    })
    @GetMapping("/estadisticas")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<EstadisticasResponse>
            obtenerEstadisticas() {

        return ResponseEntity.ok(
            estadisticasService.obtenerEstadisticas()
        );
    }

    @Operation(
        summary = "Revisar o resolver una alerta",
        description = "Permite actualizar el estado de una alerta y registrar las observaciones del administrador. Las alertas resueltas no pueden modificarse nuevamente."
    )
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Alerta actualizada correctamente"),
        @ApiResponse(responseCode = "400", description = "Estado o datos invalidos"),
        @ApiResponse(responseCode = "401", description = "Token invalido o ausente"),
        @ApiResponse(responseCode = "403", description = "Permisos insuficientes"),
        @ApiResponse(responseCode = "404", description = "Alerta no encontrada"),
        @ApiResponse(responseCode = "409", description = "Conflicto de estado de la alerta")
    })
    @PatchMapping("/alertas/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<AlertaResponse> revisarAlerta(

            @Parameter(description = "ID de la alerta", example = "1")
            @PathVariable Long id,

            @Valid @RequestBody
            RevisarAlertaRequest request,

            @Parameter(hidden = true)
            Authentication authentication) {

        return ResponseEntity.ok(
            alertaService.revisarAlerta(
                id,
                request,
                authentication.getName()
            )
        );
    }

    private Pageable crearPaginacion(
            int page,
            int size,
            String campoOrden) {

        if (page < 0 || size < 1 || size > 100) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Pagina o tamano de pagina invalido"
            );
        }

        return PageRequest.of(
            page,
            size,
            Sort.by(
                Sort.Order.desc(campoOrden),
                Sort.Order.desc("id")
            )
        );
    }
}