package cl.duoc.agroalerta.agroalerta_backend.dto;

import cl.duoc.agroalerta.agroalerta_backend.model.Rol;
import jakarta.validation.constraints.NotBlank;

public class Login {
    public record Request(@NotBlank String username, @NotBlank String password) {}

    public record Response(String token, Rol rol, String nombre) {}
}
