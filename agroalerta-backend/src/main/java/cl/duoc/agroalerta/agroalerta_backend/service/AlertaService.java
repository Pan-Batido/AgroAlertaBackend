package cl.duoc.agroalerta.agroalerta_backend.service;

import cl.duoc.agroalerta.agroalerta_backend.dto.Respuestas;
import cl.duoc.agroalerta.agroalerta_backend.dto.Respuestas.AlertaInfo;
import cl.duoc.agroalerta.agroalerta_backend.model.*;
import cl.duoc.agroalerta.agroalerta_backend.repository.*;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AlertaService {
    private final AlertaRepository alertaRepository;
    private final AccionAlertaRepository accionRepository;
    private final UsuarioRepository usuarioRepository;

    public AlertaService(AlertaRepository alertaRepository, AccionAlertaRepository accionRepository,
                         UsuarioRepository usuarioRepository) {
        this.alertaRepository = alertaRepository;
        this.accionRepository = accionRepository;
        this.usuarioRepository = usuarioRepository;
    }

    public List<AlertaInfo> listar(Alerta.Severidad severidad, Alerta.Estado estado, Long desdeMs, int limite) {
        LocalDateTime desde = desdeMs == null ? null : LocalDateTime.ofInstant(Instant.ofEpochMilli(desdeMs), ZoneOffset.UTC);
        return alertaRepository.findAllByOrderByDetectadaEnDesc().stream()
                .filter(a -> severidad == null || a.getSeveridad() == severidad)
                .filter(a -> estado == null || a.getEstado() == estado)
                .filter(a -> desde == null || !a.getDetectadaEn().isBefore(desde))
                .limit(Math.max(1, Math.min(limite, 200)))
                .map(this::aInfo)
                .toList();
    }

    public AlertaInfo obtener(Long id) {
        return aInfo(buscar(id));
    }

    /** Idempotente: si la app reintenta el envio, no se duplica el registro. */
    @Transactional
    public AlertaInfo aceptar(Long alertaId, String username, Long fechaDispositivoMs) {
        Alerta alerta = buscar(alertaId);
        Usuario usuario = usuarioRepository.findByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario no valido"));

        LocalDateTime ahora = LocalDateTime.now(ZoneOffset.UTC);
        LocalDateTime fecha = fechaDispositivoMs == null ? ahora
                : LocalDateTime.ofInstant(Instant.ofEpochMilli(fechaDispositivoMs), ZoneOffset.UTC);
        if (fecha.isAfter(ahora)) fecha = ahora;

        if (!accionRepository.existsByAlertaIdAndUsuarioIdAndAccion(alertaId, usuario.getId(), "ACEPTADA")) {
            AccionAlerta accion = new AccionAlerta();
            accion.setAlerta(alerta);
            accion.setUsuario(usuario);
            accion.setFechaDispositivo(fecha);
            accionRepository.save(accion);
        }
        if (alerta.getEstado() == Alerta.Estado.PENDIENTE) {
            alerta.setEstado(Alerta.Estado.ATENDIDA);
            alerta.setAtendidaEn(fecha);
        }
        return aInfo(alerta);
    }

    private Alerta buscar(Long id) {
        return alertaRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Alerta no encontrada"));
    }

    private AlertaInfo aInfo(Alerta a) {
        String atendidaPor = accionRepository.findFirstByAlertaIdOrderByFechaServidorAsc(a.getId())
                .map(x -> x.getUsuario().getNombre()).orElse(null);
        return new AlertaInfo(a.getId(), a.getEstacion().getId(), a.getEstacion().getNombre(), a.getTipo(),
                a.getSeveridad(), a.getTitulo(), a.getMensaje(), a.getEstado(),
                Respuestas.ms(a.getDetectadaEn()), Respuestas.ms(a.getAtendidaEn()), atendidaPor);
    }
}
