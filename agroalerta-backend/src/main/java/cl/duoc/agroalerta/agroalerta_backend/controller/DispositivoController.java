package cl.duoc.agroalerta.agroalerta_backend.controller;

import cl.duoc.agroalerta.agroalerta_backend.dto.Solicitudes.RegistroDispositivo;
import cl.duoc.agroalerta.agroalerta_backend.model.Dispositivo;
import cl.duoc.agroalerta.agroalerta_backend.model.Usuario;
import cl.duoc.agroalerta.agroalerta_backend.repository.DispositivoRepository;
import cl.duoc.agroalerta.agroalerta_backend.repository.UsuarioRepository;
import jakarta.validation.Valid;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

/** Guarda el token FCM del telefono (el envio de push real queda como mejora futura). */
@RestController
@RequestMapping("/api/dispositivos")
public class DispositivoController {
    private final DispositivoRepository dispositivoRepository;
    private final UsuarioRepository usuarioRepository;

    public DispositivoController(DispositivoRepository dispositivoRepository, UsuarioRepository usuarioRepository) {
        this.dispositivoRepository = dispositivoRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void registrar(@Valid @RequestBody RegistroDispositivo req, Authentication auth) {
        Usuario u = usuarioRepository.findByUsername(auth.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario no valido"));
        Dispositivo d = dispositivoRepository.findByFcmToken(req.fcmToken()).orElseGet(Dispositivo::new);
        d.setUsuario(u);
        d.setFcmToken(req.fcmToken());
        if (req.plataforma() != null && !req.plataforma().isBlank()) d.setPlataforma(req.plataforma());
        d.setActualizadoEn(LocalDateTime.now(ZoneOffset.UTC));
        dispositivoRepository.save(d);
    }
}
