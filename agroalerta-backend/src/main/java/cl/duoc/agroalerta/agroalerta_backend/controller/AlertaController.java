package cl.duoc.agroalerta.agroalerta_backend.controller;

import cl.duoc.agroalerta.agroalerta_backend.dto.Respuestas.AlertaInfo;
import cl.duoc.agroalerta.agroalerta_backend.dto.Solicitudes.AceptarAlerta;
import cl.duoc.agroalerta.agroalerta_backend.model.Alerta;
import cl.duoc.agroalerta.agroalerta_backend.service.AlertaService;
import java.util.List;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/alertas")
public class AlertaController {
    private final AlertaService alertaService;

    public AlertaController(AlertaService alertaService) {
        this.alertaService = alertaService;
    }

    @GetMapping
    public List<AlertaInfo> listar(@RequestParam(required = false) Alerta.Severidad severidad,
                                   @RequestParam(required = false) Alerta.Estado estado,
                                   @RequestParam(required = false) Long desde,
                                   @RequestParam(defaultValue = "100") int limite) {
        return alertaService.listar(severidad, estado, desde, limite);
    }

    @GetMapping("/{id}")
    public AlertaInfo obtener(@PathVariable Long id) {
        return alertaService.obtener(id);
    }

    @PostMapping("/{id}/aceptar")
    public AlertaInfo aceptar(@PathVariable Long id, Authentication auth,
                              @RequestBody(required = false) AceptarAlerta req) {
        return alertaService.aceptar(id, auth.getName(), req == null ? null : req.fechaDispositivo());
    }
}
