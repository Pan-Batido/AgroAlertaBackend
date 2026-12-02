package cl.duoc.agroalerta.agroalerta_backend.service;

import cl.duoc.agroalerta.agroalerta_backend.dto.Respuestas;
import cl.duoc.agroalerta.agroalerta_backend.dto.Respuestas.*;
import cl.duoc.agroalerta.agroalerta_backend.model.*;
import cl.duoc.agroalerta.agroalerta_backend.repository.*;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import org.springframework.stereotype.Service;

/** Resumen de datos del predio para el gerente: todo sale de la base de datos. */
@Service
public class ResumenService {
    private final EstacionRepository estacionRepository;
    private final LecturaRepository lecturaRepository;
    private final AlertaRepository alertaRepository;
    private final ActuadorRepository actuadorRepository;
    private final SensorService sensorService;

    public ResumenService(EstacionRepository estacionRepository, LecturaRepository lecturaRepository,
                          AlertaRepository alertaRepository, ActuadorRepository actuadorRepository,
                          SensorService sensorService) {
        this.estacionRepository = estacionRepository;
        this.lecturaRepository = lecturaRepository;
        this.alertaRepository = alertaRepository;
        this.actuadorRepository = actuadorRepository;
        this.sensorService = sensorService;
    }

    public Resumen obtener() {
        List<Estacion> estaciones = estacionRepository.findAllByOrderByOrdenAsc();
        List<Lectura> ultimas = new ArrayList<>();
        List<ResumenEstacion> filas = new ArrayList<>();
        int total = 0, ok = 0, mantencion = 0, error = 0;

        for (Estacion e : estaciones) {
            SensoresInfo info = sensorService.obtener(e.getId(), Rol.TECNICO);
            for (SensorInfo s : info.sensores()) {
                total++;
                switch (s.operacion()) {
                    case OK -> ok++;
                    case EN_MANTENCION -> mantencion++;
                    case ERROR -> error++;
                }
            }
            Lectura l = lecturaRepository.findFirstByEstacionIdOrderByTomadaEnDesc(e.getId()).orElse(null);
            if (l != null) ultimas.add(l);
            long activos = actuadorRepository.findByEstacionIdOrderByIdAsc(e.getId()).stream()
                    .filter(Actuador::isActivo).count();
            filas.add(new ResumenEstacion(e.getId(), e.getCodigo(), e.getNombre(), info.estadoGeneral(),
                    alertaRepository.countByEstacionIdAndEstado(e.getId(), Alerta.Estado.PENDIENTE), activos,
                    l == null ? null : Respuestas.ms(l.getTomadaEn())));
        }

        Promedios prom = new Promedios(
                promedio(ultimas, Lectura::getHumedadSuelo), promedio(ultimas, Lectura::getTemperatura),
                promedio(ultimas, Lectura::getHumedadRelativa), promedio(ultimas, Lectura::getRadiacionSolar),
                promedio(ultimas, Lectura::getNivelEstanque), promedio(ultimas, Lectura::getCaudal));

        return new Resumen(estaciones.size(), total, ok, mantencion, error,
                alertaRepository.countByEstado(Alerta.Estado.PENDIENTE),
                alertaRepository.countByEstadoAndSeveridad(Alerta.Estado.PENDIENTE, Alerta.Severidad.CRITICA),
                actuadorRepository.countByActivo(true), actuadorRepository.count(), prom, filas);
    }

    private static Double promedio(List<Lectura> lecturas, Function<Lectura, BigDecimal> campo) {
        if (lecturas.isEmpty()) return null;
        double suma = 0;
        for (Lectura l : lecturas) suma += campo.apply(l).doubleValue();
        return Math.round(suma / lecturas.size() * 10.0) / 10.0;
    }
}
