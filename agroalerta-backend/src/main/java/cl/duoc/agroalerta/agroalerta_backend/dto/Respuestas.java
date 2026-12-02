package cl.duoc.agroalerta.agroalerta_backend.dto;

import cl.duoc.agroalerta.agroalerta_backend.model.*;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

/** Cuerpos JSON que devuelve el backend. Las fechas viajan como epoch en milisegundos (UTC). */
public class Respuestas {

    public enum EstadoSensor { BUENO, MALO }

    public static Long ms(LocalDateTime t) {
        return t == null ? null : t.toInstant(ZoneOffset.UTC).toEpochMilli();
    }

    public record UsuarioInfo(Long id, String username, String nombre, Rol rol) {}

    public record EstacionInfo(Long id, String codigo, String nombre, Estacion.Tipo tipo) {}

    /** El tecnico recibe valor=null y unidad=null (no se serializan); el supervisor recibe todo. */
    public record SensorInfo(String codigo, String nombre, Double valor, String unidad, EstadoSensor estado,
                             OperacionSensor.Estado operacion) {}

    public record SensoresInfo(Long estacionId, String estacionNombre, Rol vista, Long tomadaEn,
                               EstadoSensor estadoGeneral, List<SensorInfo> sensores) {}

    public record LecturaInfo(Long id, Long estacionId, Long tomadaEn, double humedadSuelo, double temperatura,
                              double humedadRelativa, double radiacionSolar, double nivelEstanque, double caudal) {}

    public record ActuadorInfo(Long id, Long estacionId, String nombre, Actuador.Tipo tipo, boolean activo, Long actualizadoEn) {}

    public record AlertaInfo(Long id, Long estacionId, String estacionNombre, Alerta.Tipo tipo, Alerta.Severidad severidad,
                             String titulo, String mensaje, Alerta.Estado estado, Long detectadaEn, Long atendidaEn,
                             String atendidaPor) {}

    public record OperacionInfo(Long estacionId, String codigo, OperacionSensor.Estado operacion, Long actualizadoEn,
                                String actualizadoPor) {}

    public record Promedios(Double humedadSuelo, Double temperatura, Double humedadRelativa, Double radiacionSolar,
                            Double nivelEstanque, Double caudal) {}

    public record ResumenEstacion(Long id, String codigo, String nombre, EstadoSensor estadoGeneral,
                                  long alertasPendientes, long actuadoresActivos, Long ultimaLecturaEn) {}

    /** Resumen del predio para el gerente. */
    public record Resumen(int totalEstaciones, int sensoresTotal, int sensoresOk, int sensoresEnMantencion,
                          int sensoresError, long alertasPendientes, long alertasCriticas,
                          long actuadoresActivos, long actuadoresTotal, Promedios promedios,
                          List<ResumenEstacion> estaciones) {}
}
