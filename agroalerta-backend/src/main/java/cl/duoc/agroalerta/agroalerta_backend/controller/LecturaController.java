package cl.duoc.agroalerta.agroalerta_backend.controller;

import cl.duoc.agroalerta.agroalerta_backend.dto.Respuestas.LecturaInfo;
import cl.duoc.agroalerta.agroalerta_backend.dto.Solicitudes.NuevaLectura;
import cl.duoc.agroalerta.agroalerta_backend.service.LecturaService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

/** Ambos endpoints son solo para SUPERVISOR (se restringe en SecurityConfig). */
@RestController
@RequestMapping("/api")
public class LecturaController {
    private final LecturaService lecturaService;

    public LecturaController(LecturaService lecturaService) {
        this.lecturaService = lecturaService;
    }

    @PostMapping("/lecturas")
    @ResponseStatus(HttpStatus.CREATED)
    public LecturaInfo registrar(@Valid @RequestBody NuevaLectura req) {
        return lecturaService.registrar(req);
    }

    @GetMapping("/estaciones/{id}/lecturas")
    public List<LecturaInfo> historial(@PathVariable Long id) {
        return lecturaService.historial(id);
    }
}
