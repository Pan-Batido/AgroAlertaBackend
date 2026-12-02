package cl.duoc.agroalerta.agroalerta_backend.dto;

import cl.duoc.agroalerta.agroalerta_backend.model.Rol;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class Registro {
    /** Cualquier persona puede crear su cuenta eligiendo el rol (decision del equipo para esta entrega). */
    public record Request(
            @NotBlank @Pattern(regexp = "^[A-Za-z0-9._-]{3,50}$", message = "Usuario: 3 a 50 caracteres (letras, numeros, . _ -)") String username,
            @NotBlank @Size(min = 6, max = 72, message = "La contrasena debe tener entre 6 y 72 caracteres") String password,
            @NotBlank @Size(max = 100) String nombre,
            @NotNull Rol rol,
            @Pattern(regexp = "^\\+[1-9][0-9]{7,14}$", message = "Telefono en formato internacional, por ejemplo +56912345678") String telefono) {}
}
