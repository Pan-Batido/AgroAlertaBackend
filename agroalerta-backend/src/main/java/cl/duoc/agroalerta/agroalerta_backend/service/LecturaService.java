package cl.duoc.agroalerta.agroalerta_backend.service;

import cl.duoc.agroalerta.agroalerta_backend.dto.Respuestas;
import cl.duoc.agroalerta.agroalerta_backend.dto.Respuestas.LecturaInfo;
import cl.duoc.agroalerta.agroalerta_backend.dto.Solicitudes.NuevaLectura;
import cl.duoc.agroalerta.agroalerta_backend.model.*;
import cl.duoc.agroalerta.agroalerta_backend.repository.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class LecturaService {
    private final EstacionRepository estacionRepository;
    private final LecturaRepository lecturaRepository;
    private final ParametroSensorRepository parametroRepository;
    private final AlertaRepository alertaRepository;
    private final SmsService smsService;

    public LecturaService(EstacionRepository estacionRepository, LecturaRepository lecturaRepository,
                          ParametroSensorRepository parametroRepository, AlertaRepository alertaRepository, SmsService smsService) {
        this.estacionRepository = estacionRepository;
        this.lecturaRepository = lecturaRepository;
        this.parametroRepository = parametroRepository;
        this.alertaRepository = alertaRepository;
        this.smsService = smsService;
    }

    @Transactional
    public LecturaInfo registrar(NuevaLectura req) {
        Estacion estacion = estacionRepository.findById(req.estacionId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Estacion no encontrada"));

        Lectura l = new Lectura();
        l.setEstacion(estacion);
        l.setTomadaEn(req.tomadaEn() == null ? LocalDateTime.now(ZoneOffset.UTC)
                : LocalDateTime.ofInstant(Instant.ofEpochMilli(req.tomadaEn()), ZoneOffset.UTC));
        l.setHumedadSuelo(r(req.humedadSuelo()));
        l.setTemperatura(r(req.temperatura()));
        l.setHumedadRelativa(r(req.humedadRelativa()));
        l.setRadiacionSolar(r(req.radiacionSolar()));
        l.setNivelEstanque(r(req.nivelEstanque()));
        l.setCaudal(r(req.caudal()));
        l = lecturaRepository.save(l);

        generarAlertas(l);
        return aInfo(l);
    }

    public List<LecturaInfo> historial(Long estacionId) {
        if (!estacionRepository.existsById(estacionId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Estacion no encontrada");
        }
        return lecturaRepository.findTop50ByEstacionIdOrderByTomadaEnDesc(estacionId).stream().map(this::aInfo).toList();
    }

    /** Reglas simples: si la lectura cruza un umbral se crea una alerta (salvo que ya haya una pendiente igual). */
    private void generarAlertas(Lectura l) {
        Map<String, ParametroSensor> p = parametroRepository.findAll().stream()
                .collect(Collectors.toMap(ParametroSensor::getCodigo, Function.identity()));
        Estacion e = l.getEstacion();

        BigDecimal tMin = p.get("TEMPERATURA").getMinOk();
        if (l.getTemperatura().compareTo(tMin) <= 0) {
            crear(l, Alerta.Tipo.HELADA, Alerta.Severidad.CRITICA, "Riesgo severo de helada",
                    "Temperatura de " + l.getTemperatura() + " °C en " + e.getNombre() + ".");
        } else if (l.getTemperatura().compareTo(tMin.add(BigDecimal.valueOf(2))) <= 0) {
            crear(l, Alerta.Tipo.HELADA, Alerta.Severidad.ADVERTENCIA, "Riesgo de helada",
                    "Temperatura de " + l.getTemperatura() + " °C en " + e.getNombre() + ", cerca del umbral.");
        }

        ParametroSensor caudal = p.get("CAUDAL");
        if (!caudal.enRango(l.getCaudal())) {
            Alerta.Severidad sev = l.getCaudal().compareTo(caudal.getMaxOk()) > 0
                    ? Alerta.Severidad.CRITICA : Alerta.Severidad.ADVERTENCIA;
            crear(l, Alerta.Tipo.FUGA, sev, "Fuga / Obstrucción detectada",
                    "Caudal de " + l.getCaudal() + " L/s fuera de rango en " + e.getNombre() + ".");
        }

        if (l.getNivelEstanque().compareTo(p.get("NIVEL_ESTANQUE").getMinOk()) < 0) {
            crear(l, Alerta.Tipo.NIVEL_AGUA, Alerta.Severidad.ADVERTENCIA, "Nivel de estanque bajo",
                    "Nivel de " + l.getNivelEstanque() + " % en " + e.getNombre() + ".");
        }

        if (l.getHumedadSuelo().compareTo(p.get("HUMEDAD_SUELO").getMinOk()) < 0) {
            crear(l, Alerta.Tipo.HUMEDAD_SUELO, Alerta.Severidad.ADVERTENCIA, "Humedad de suelo baja",
                    "Humedad de suelo de " + l.getHumedadSuelo() + " % en " + e.getNombre() + ".");
        }
    }

    private void crear(Lectura l, Alerta.Tipo tipo, Alerta.Severidad sev, String titulo, String mensaje) {
        Long estacionId = l.getEstacion().getId();
        if (alertaRepository.existsByEstacionIdAndTipoAndEstado(estacionId, tipo, Alerta.Estado.PENDIENTE)) return;
        Alerta a = new Alerta();
        a.setEstacion(l.getEstacion());
        a.setTipo(tipo);
        a.setSeveridad(sev);
        a.setTitulo(titulo);
        a.setMensaje(mensaje);
        a.setDetectadaEn(l.getTomadaEn());
        a = alertaRepository.save(a);
        smsService.notificarAlerta(a); // SMS a quienes registraron su celular
    }

    private static BigDecimal r(BigDecimal v) { return v.setScale(1, RoundingMode.HALF_UP); }

    private LecturaInfo aInfo(Lectura l) {
        return new LecturaInfo(l.getId(), l.getEstacion().getId(), Respuestas.ms(l.getTomadaEn()),
                l.getHumedadSuelo().doubleValue(), l.getTemperatura().doubleValue(), l.getHumedadRelativa().doubleValue(),
                l.getRadiacionSolar().doubleValue(), l.getNivelEstanque().doubleValue(), l.getCaudal().doubleValue());
    }
}
