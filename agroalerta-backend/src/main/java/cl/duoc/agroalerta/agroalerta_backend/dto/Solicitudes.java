package cl.duoc.agroalerta.agroalerta_backend.dto;

import cl.duoc.agroalerta.agroalerta_backend.model.OperacionSensor;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.math.BigDecimal;

/** Cuerpos JSON que envia la app (o los sensores) al backend. */
public class Solicitudes {

    /** tomadaEn: epoch en milisegundos; si va vacio se usa la hora del servidor. */
    public record NuevaLectura(@NotNull Long estacionId, Long tomadaEn,
                               @NotNull BigDecimal humedadSuelo, @NotNull BigDecimal temperatura,
                               @NotNull BigDecimal humedadRelativa, @NotNull BigDecimal radiacionSolar,
                               @NotNull BigDecimal nivelEstanque, @NotNull BigDecimal caudal) {}

    public record CambioEstadoSensor(@NotNull OperacionSensor.Estado estado) {}

    public record CambioTelefono(@NotBlank @Pattern(regexp = "^\\+[1-9][0-9]{7,14}$", message = "Telefono en formato internacional, por ejemplo +56912345678") String telefono) {}

    public record CambioActuador(@NotNull Boolean activo) {}

    /** fechaDispositivo: momento real del toque en el telefono (epoch ms), aunque se envie despues. */
    public record AceptarAlerta(Long fechaDispositivo) {}

    public record RegistroDispositivo(@NotBlank String fcmToken, String plataforma) {}
}
