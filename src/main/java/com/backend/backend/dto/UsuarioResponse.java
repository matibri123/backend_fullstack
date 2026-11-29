package com.backend.backend.dto;

import com.backend.backend.model.Usuario;

public record UsuarioResponse(

    Long id,
    String nombre,
    String correo,
    String rol,
    boolean activo

) {
    public static UsuarioResponse fromEntity(Usuario usuario) {
        return new UsuarioResponse(
                usuario.getId(),
                usuario.getNombre(),
                usuario.getCorreo(),
                usuario.getRol().name(),
                usuario.isActivo()
        );
    }
}