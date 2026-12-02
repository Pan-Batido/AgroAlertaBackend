package cl.duoc.agroalerta.agroalerta_backend.controller;

import cl.duoc.agroalerta.agroalerta_backend.dto.Respuestas.Resumen;
import cl.duoc.agroalerta.agroalerta_backend.service.ResumenService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/resumen")
public class ResumenController {
    private final ResumenService resumenService;

    public ResumenController(ResumenService resumenService) {
        this.resumenService = resumenService;
    }

    /** Solo el gerente (ver SecurityConfig). */
    @GetMapping
    public Resumen resumen() {
        return resumenService.obtener();
    }
}
