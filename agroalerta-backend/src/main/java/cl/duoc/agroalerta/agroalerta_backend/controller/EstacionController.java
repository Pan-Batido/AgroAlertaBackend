package cl.duoc.agroalerta.agroalerta_backend.controller;

import cl.duoc.agroalerta.agroalerta_backend.dto.Respuestas.EstacionInfo;
import cl.duoc.agroalerta.agroalerta_backend.dto.Respuestas.SensoresInfo;
import cl.duoc.agroalerta.agroalerta_backend.dto.Respuestas.OperacionInfo;
import cl.duoc.agroalerta.agroalerta_backend.dto.Solicitudes.CambioEstadoSensor;
import cl.duoc.agroalerta.agroalerta_backend.model.Usuario;
import jakarta.validation.Valid;
import cl.duoc.agroalerta.agroalerta_backend.repository.EstacionRepository;
import cl.duoc.agroalerta.agroalerta_backend.repository.UsuarioRepository;
import cl.duoc.agroalerta.agroalerta_backend.service.SensorService;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/estaciones")
public class EstacionController {
    private final EstacionRepository estacionRepository;
    private final UsuarioRepository usuarioRepository;
    private final SensorService sensorService;

    public EstacionController(EstacionRepository estacionRepository, UsuarioRepository usuarioRepository,
                              SensorService sensorService) {
        this.estacionRepository = estacionRepository;
        this.usuarioRepository = usuarioRepository;
        this.sensorService = sensorService;
    }

    @GetMapping
    public List<EstacionInfo> listar() {
        return estacionRepository.findAllByOrderByOrdenAsc().stream()
                .map(e -> new EstacionInfo(e.getId(), e.getCodigo(), e.getNombre(), e.getTipo())).toList();
    }

    /** Lo que se devuelve depende del rol del usuario: tecnico = BUENO/MALO, supervisor = detalle. */
    @GetMapping("/{id}/sensores")
    public SensoresInfo sensores(@PathVariable Long id, Authentication auth) {
        Usuario u = usuarioRepository.findByUsername(auth.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario no valido"));
        return sensorService.obtener(id, u.getRol());
    }

    /** Solo el tecnico (ver SecurityConfig) cambia el estado operativo de un sensor. */
    @PutMapping("/{id}/sensores/{codigo}/estado")
    public OperacionInfo cambiarEstado(@PathVariable Long id, @PathVariable String codigo,
                                       @Valid @RequestBody CambioEstadoSensor req, Authentication auth) {
        return sensorService.cambiarOperacion(id, codigo, req.estado(), auth.getName());
    }
}
