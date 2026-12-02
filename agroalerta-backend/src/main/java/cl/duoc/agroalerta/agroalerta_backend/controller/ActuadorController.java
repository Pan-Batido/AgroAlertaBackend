package cl.duoc.agroalerta.agroalerta_backend.controller;

import cl.duoc.agroalerta.agroalerta_backend.dto.Respuestas;
import cl.duoc.agroalerta.agroalerta_backend.dto.Respuestas.ActuadorInfo;
import cl.duoc.agroalerta.agroalerta_backend.dto.Solicitudes.CambioActuador;
import cl.duoc.agroalerta.agroalerta_backend.model.Actuador;
import cl.duoc.agroalerta.agroalerta_backend.repository.ActuadorRepository;
import jakarta.validation.Valid;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api")
public class ActuadorController {
    private final ActuadorRepository actuadorRepository;

    public ActuadorController(ActuadorRepository actuadorRepository) {
        this.actuadorRepository = actuadorRepository;
    }

    @GetMapping("/estaciones/{id}/actuadores")
    public List<ActuadorInfo> listar(@PathVariable Long id) {
        return actuadorRepository.findByEstacionIdOrderByIdAsc(id).stream().map(ActuadorController::aInfo).toList();
    }

    @PatchMapping("/actuadores/{id}")
    public ActuadorInfo cambiar(@PathVariable Long id, @Valid @RequestBody CambioActuador req) {
        Actuador a = actuadorRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Actuador no encontrado"));
        a.setActivo(req.activo());
        a.setActualizadoEn(LocalDateTime.now(ZoneOffset.UTC));
        return aInfo(actuadorRepository.save(a));
    }

    private static ActuadorInfo aInfo(Actuador a) {
        return new ActuadorInfo(a.getId(), a.getEstacion().getId(), a.getNombre(), a.getTipo(), a.isActivo(),
                Respuestas.ms(a.getActualizadoEn()));
    }
}
