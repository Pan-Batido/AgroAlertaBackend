package cl.duoc.agroalerta.agroalerta_backend.service;

import cl.duoc.agroalerta.agroalerta_backend.dto.Respuestas.*;
import cl.duoc.agroalerta.agroalerta_backend.model.*;
import cl.duoc.agroalerta.agroalerta_backend.repository.*;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

/** Arma el "estado de sensores" segun el rol: tecnico = BUENO/MALO, supervisor = valor + unidad + estado. */
@Service
public class SensorService {
    private static final List<String> ORDEN = List.of("HUMEDAD_SUELO", "TEMPERATURA", "HUMEDAD_RELATIVA",
            "RADIACION_SOLAR", "NIVEL_ESTANQUE", "CAUDAL");

    private final EstacionRepository estacionRepository;
    private final LecturaRepository lecturaRepository;
    private final ParametroSensorRepository parametroRepository;
    private final OperacionSensorRepository operacionRepository;
    private final long maxAntiguedadMin;

    public SensorService(EstacionRepository estacionRepository, LecturaRepository lecturaRepository,
                         ParametroSensorRepository parametroRepository,
                         OperacionSensorRepository operacionRepository,
                         @Value("${agroalerta.lectura.max-antiguedad-min:10}") long maxAntiguedadMin) {
        this.estacionRepository = estacionRepository;
        this.lecturaRepository = lecturaRepository;
        this.parametroRepository = parametroRepository;
        this.operacionRepository = operacionRepository;
        this.maxAntiguedadMin = maxAntiguedadMin;
    }

    public SensoresInfo obtener(Long estacionId, Rol rol) {
        Estacion estacion = estacionRepository.findById(estacionId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Estacion no encontrada"));
        Lectura lectura = lecturaRepository.findFirstByEstacionIdOrderByTomadaEnDesc(estacionId).orElse(null);

        // Sin lectura reciente no se puede afirmar que el sensor este bien
        boolean obsoleta = lectura == null || Duration.between(lectura.getTomadaEn(),
                LocalDateTime.now(ZoneOffset.UTC)).toMinutes() > maxAntiguedadMin;

        Map<String, OperacionSensor.Estado> operaciones = new HashMap<>();
        for (OperacionSensor o : operacionRepository.findByEstacionId(estacionId)) {
            operaciones.put(o.getCodigoSensor(), o.getEstado());
        }

        List<SensorInfo> sensores = new ArrayList<>();
        EstadoSensor general = EstadoSensor.BUENO;
        for (String codigo : ORDEN) {
            ParametroSensor p = parametroRepository.findById(codigo).orElse(null);
            if (p == null) continue;
            var valor = lectura == null ? null : lectura.valor(codigo);
            OperacionSensor.Estado operacion = operaciones.getOrDefault(codigo, OperacionSensor.Estado.OK);
            // Un sensor en mantencion o con error tampoco se considera confiable
            boolean malo = operacion != OperacionSensor.Estado.OK || obsoleta || valor == null || !p.enRango(valor);
            EstadoSensor estado = malo ? EstadoSensor.MALO : EstadoSensor.BUENO;
            if (malo) general = EstadoSensor.MALO;

            if (rol == Rol.SUPERVISOR) {
                sensores.add(new SensorInfo(codigo, p.getNombre(), valor == null ? null : valor.doubleValue(), p.getUnidad(), estado, operacion));
            } else {
                sensores.add(new SensorInfo(codigo, p.getNombre(), null, null, estado, operacion));
            }
        }
        Long tomadaEn = lectura == null ? null : cl.duoc.agroalerta.agroalerta_backend.dto.Respuestas.ms(lectura.getTomadaEn());
        return new SensoresInfo(estacion.getId(), estacion.getNombre(), rol, tomadaEn, general, sensores);
    }

    /** El tecnico cambia el estado operativo de un sensor (OK / EN_MANTENCION / ERROR). */
    public OperacionInfo cambiarOperacion(Long estacionId, String codigo, OperacionSensor.Estado estado, String usuario) {
        Estacion estacion = estacionRepository.findById(estacionId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Estacion no encontrada"));
        if (!ORDEN.contains(codigo)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Sensor no encontrado");
        }
        OperacionSensor o = operacionRepository.findByEstacionIdAndCodigoSensor(estacionId, codigo)
                .orElseGet(() -> new OperacionSensor(estacion, codigo, estado, usuario));
        o.setEstado(estado);
        o.setActualizadoPor(usuario);
        o.setActualizadoEn(LocalDateTime.now(ZoneOffset.UTC));
        o = operacionRepository.save(o);
        return new OperacionInfo(estacionId, codigo, o.getEstado(), cl.duoc.agroalerta.agroalerta_backend.dto.Respuestas.ms(o.getActualizadoEn()), o.getActualizadoPor());
    }
}
