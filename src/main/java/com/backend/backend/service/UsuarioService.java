package com.backend.backend.service;

import com.backend.backend.dto.UsuarioCreateRequest;
import com.backend.backend.dto.UsuarioResponse;
import com.backend.backend.dto.UsuarioUpdateRequest;
import com.backend.backend.model.Rol;
import com.backend.backend.model.Usuario;
import com.backend.backend.repository.BoletaRepository;
import com.backend.backend.repository.UsuarioRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;

@Service
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final BoletaRepository boletaRepository;
    private final PasswordEncoder passwordEncoder;

    public UsuarioService(
            UsuarioRepository usuarioRepository,
            BoletaRepository boletaRepository,
            PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.boletaRepository = boletaRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public UsuarioResponse obtenerPerfil(String correo) {
        Usuario usuario = usuarioRepository.findByCorreo(correo)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Usuario no encontrado"
                ));
        return UsuarioResponse.fromEntity(usuario);
    }

    @Transactional(readOnly = true)
    public List<UsuarioResponse> listar() {
        return usuarioRepository.findAll()
                .stream()
                .map(UsuarioResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public UsuarioResponse buscarPorId(Long id) {
        return UsuarioResponse.fromEntity(obtenerEntidadPorId(id));
    }

    @Transactional
    public UsuarioResponse crear(UsuarioCreateRequest request) {
        String correo = request.correo().trim().toLowerCase(Locale.ROOT);

        if (usuarioRepository.existsByCorreo(correo)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "El correo ya está registrado: " + correo
            );
        }

        validarLongitudBCrypt(request.password());

        Usuario usuario = new Usuario(
                request.nombre().trim(),
                correo,
                passwordEncoder.encode(request.password()),
                request.rol()
        );
        usuario.setActivo(request.activo() != null ? request.activo() : true);

        Usuario guardado = usuarioRepository.save(usuario);
        return UsuarioResponse.fromEntity(guardado);
    }

    @Transactional
    public UsuarioResponse actualizar(Long id, UsuarioUpdateRequest request, String correoAdminActual) {
        Usuario usuario = obtenerEntidadPorId(id);
        String correo = request.correo().trim().toLowerCase(Locale.ROOT);

        usuarioRepository.findByCorreo(correo)
                .ifPresent(existente -> {
                    if (!existente.getId().equals(id)) {
                        throw new ResponseStatusException(
                                HttpStatus.CONFLICT,
                                "El correo ya está en uso por otro usuario"
                        );
                    }
                });

        if (usuario.getCorreo().equalsIgnoreCase(correoAdminActual)) {
            if (!request.activo()) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "No puedes desactivar tu propia cuenta de administrador"
                );
            }
            if (request.rol() != Rol.ADMIN) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "No puedes quitarte a ti mismo el rol de ADMIN"
                );
            }
        }

        usuario.setNombre(request.nombre().trim());
        usuario.setCorreo(correo);
        usuario.setRol(request.rol());
        usuario.setActivo(request.activo());

        if (request.password() != null && !request.password().isBlank()) {
            validarLongitudBCrypt(request.password());
            usuario.setPassword(passwordEncoder.encode(request.password()));
        }

        Usuario actualizado = usuarioRepository.save(usuario);
        return UsuarioResponse.fromEntity(actualizado);
    }

    @Transactional
    public UsuarioResponse cambiarActivo(Long id, boolean activo, String correoAdminActual) {
        Usuario usuario = obtenerEntidadPorId(id);

        if (usuario.getCorreo().equalsIgnoreCase(correoAdminActual) && !activo) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "No puedes desactivar tu propia cuenta de administrador"
            );
        }

        usuario.setActivo(activo);
        Usuario actualizado = usuarioRepository.save(usuario);
        return UsuarioResponse.fromEntity(actualizado);
    }

    @Transactional
    public void eliminar(Long id, String correoAdminActual) {
        Usuario usuario = obtenerEntidadPorId(id);

        if (usuario.getCorreo().equalsIgnoreCase(correoAdminActual)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "No puedes eliminar tu propia cuenta de administrador"
            );
        }

        if (!boletaRepository.findByUsuarioIdOrderByFechaDesc(id).isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "No se puede eliminar el usuario porque tiene boletas asociadas. Desactívelo en su lugar."
            );
        }

        usuarioRepository.delete(usuario);
    }

    private void validarLongitudBCrypt(String password) {
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La contraseña supera el límite de 72 bytes de BCrypt"
            );
        }
    }

    private Usuario obtenerEntidadPorId(Long id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Usuario no encontrado con ID: " + id
                ));
    }
}