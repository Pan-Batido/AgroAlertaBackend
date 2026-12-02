package cl.duoc.agroalerta.agroalerta_backend.controller;

import cl.duoc.agroalerta.agroalerta_backend.dto.Login;
import cl.duoc.agroalerta.agroalerta_backend.dto.Registro;
import cl.duoc.agroalerta.agroalerta_backend.dto.Solicitudes;
import cl.duoc.agroalerta.agroalerta_backend.dto.Respuestas.UsuarioInfo;
import cl.duoc.agroalerta.agroalerta_backend.model.Usuario;
import cl.duoc.agroalerta.agroalerta_backend.repository.UsuarioRepository;
import cl.duoc.agroalerta.agroalerta_backend.security.JwtUtil;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    public AuthController(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder, JwtUtil jwtUtil) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
    }

    @PostMapping("/login")
    public Login.Response login(@Valid @RequestBody Login.Request req) {
        Usuario u = usuarioRepository.findByUsername(req.username()).orElse(null);
        if (u == null || !u.isActivo() || !passwordEncoder.matches(req.password(), u.getPasswordHash())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Credenciales invalidas");
        }
        String token = jwtUtil.generarToken(u.getUsername(), u.getRol().name());
        return new Login.Response(token, u.getRol(), u.getNombre());
    }

    /** Crea la cuenta con el rol elegido y devuelve el token para entrar de inmediato. */
    @PostMapping("/registro")
    @ResponseStatus(HttpStatus.CREATED)
    public Login.Response registro(@Valid @RequestBody Registro.Request req) {
        String username = req.username().trim();
        if (usuarioRepository.findByUsername(username).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El usuario ya existe");
        }
        Usuario u = new Usuario();
        u.setUsername(username);
        u.setNombre(req.nombre().trim());
        u.setRol(req.rol());
        u.setTelefono(req.telefono());
        u.setPasswordHash(passwordEncoder.encode(req.password()));
        usuarioRepository.save(u);
        String token = jwtUtil.generarToken(u.getUsername(), u.getRol().name());
        return new Login.Response(token, u.getRol(), u.getNombre());
    }

    /** Cada usuario registra su celular para recibir las alertas por SMS. */
    @PutMapping("/telefono")
    public UsuarioInfo telefono(@Valid @RequestBody Solicitudes.CambioTelefono req, Authentication auth) {
        Usuario u = usuarioRepository.findByUsername(auth.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario no valido"));
        u.setTelefono(req.telefono());
        usuarioRepository.save(u);
        return new UsuarioInfo(u.getId(), u.getUsername(), u.getNombre(), u.getRol());
    }

    @GetMapping("/me")
    public UsuarioInfo me(Authentication auth) {
        Usuario u = usuarioRepository.findByUsername(auth.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario no valido"));
        return new UsuarioInfo(u.getId(), u.getUsername(), u.getNombre(), u.getRol());
    }
}
