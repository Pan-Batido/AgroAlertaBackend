package cl.duoc.agroalerta.agroalerta_backend.config;

import cl.duoc.agroalerta.agroalerta_backend.dto.Solicitudes.NuevaLectura;
import cl.duoc.agroalerta.agroalerta_backend.model.*;
import cl.duoc.agroalerta.agroalerta_backend.repository.*;
import cl.duoc.agroalerta.agroalerta_backend.service.LecturaService;
import java.math.BigDecimal;
import java.security.SecureRandom;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Al arrancar crea (solo si faltan) los usuarios de prueba y los datos base del predio.
 * Las contrasenas se leen de SEED_PASS_TECNICO / SEED_PASS_SUPERVISOR / SEED_PASS_GERENTE; si no existen, se generan y se muestran en el log.
 */
@Component
public class DataInitializer implements CommandLineRunner {
    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);
    private static final String LETRAS = "abcdefghijkmnpqrstuvwxyzABCDEFGHJKLMNPQRSTUVWXYZ23456789";

    private final UsuarioRepository usuarioRepository;
    private final EstacionRepository estacionRepository;
    private final ParametroSensorRepository parametroRepository;
    private final ActuadorRepository actuadorRepository;
    private final OperacionSensorRepository operacionRepository;
    private final LecturaService lecturaService;
    private final PasswordEncoder passwordEncoder;

    @Value("${agroalerta.seed.pass-tecnico:}")
    private String passTecnico;
    @Value("${agroalerta.seed.pass-supervisor:}")
    private String passSupervisor;
    @Value("${agroalerta.seed.pass-gerente:}")
    private String passGerente;

    public DataInitializer(UsuarioRepository usuarioRepository, EstacionRepository estacionRepository,
                           ParametroSensorRepository parametroRepository, ActuadorRepository actuadorRepository,
                           OperacionSensorRepository operacionRepository, LecturaService lecturaService, PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.estacionRepository = estacionRepository;
        this.parametroRepository = parametroRepository;
        this.actuadorRepository = actuadorRepository;
        this.operacionRepository = operacionRepository;
        this.lecturaService = lecturaService;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        crearUsuario("tecnico", "Técnico de campo", Rol.TECNICO, passTecnico);
        crearUsuario("supervisor", "Supervisor de predio", Rol.SUPERVISOR, passSupervisor);
        crearUsuario("gerente", "Gerente del predio", Rol.GERENTE, passGerente);

        if (parametroRepository.count() == 0) {
            parametroRepository.saveAll(List.of(
                    new ParametroSensor("HUMEDAD_SUELO", "Humedad suelo", "%", 0, 40, 85),
                    new ParametroSensor("TEMPERATURA", "Temperatura", "°C", 1, 2, 35),
                    new ParametroSensor("HUMEDAD_RELATIVA", "Humedad relativa", "%", 0, 30, 95),
                    new ParametroSensor("RADIACION_SOLAR", "Radiación solar", "W/m²", 0, 0, 1100),
                    new ParametroSensor("NIVEL_ESTANQUE", "Nivel estanque", "%", 0, 45, 100),
                    new ParametroSensor("CAUDAL", "Caudal", "L/s", 1, 10, 25)));
        }

        if (estacionRepository.count() == 0) {
            List<Estacion> e = estacionRepository.saveAll(List.of(
                    new Estacion("C1", "Cuartel 1 · Sur", Estacion.Tipo.CUARTEL, 1),
                    new Estacion("C2", "Cuartel 2 · Este", Estacion.Tipo.CUARTEL, 2),
                    new Estacion("C3", "Cuartel 3 · Norte", Estacion.Tipo.CUARTEL, 3),
                    new Estacion("C4", "Cuartel 4 · Oeste", Estacion.Tipo.CUARTEL, 4),
                    new Estacion("EP", "Bombas de impulsión", Estacion.Tipo.PRINCIPAL, 5)));
            actuadorRepository.saveAll(List.of(
                    new Actuador(e.get(2), "Válvula riego sector C3", Actuador.Tipo.VALVULA, false),
                    new Actuador(e.get(2), "Sistema antiheladas C3", Actuador.Tipo.ANTIHELADA, false),
                    new Actuador(e.get(4), "Bomba principal", Actuador.Tipo.BOMBA, true)));
            // Lectura inicial por estacion; Cuartel 3 igual al mock de Figma (estanque 42 % => alerta de nivel)
            for (Estacion est : e) {
                boolean c3 = est.getCodigo().equals("C3");
                lecturaService.registrar(new NuevaLectura(est.getId(), null,
                        bd(c3 ? 67 : 62), bd(c3 ? 12.4 : 14.0), bd(c3 ? 81 : 70),
                        bd(c3 ? 245 : 300), bd(c3 ? 42 : 72), bd(c3 ? 18.6 : 17.5)));
            }
        }

        // Estado operativo inicial de cada sensor: OK
        if (operacionRepository.count() == 0) {
            for (Estacion est : estacionRepository.findAll()) {
                for (ParametroSensor p : parametroRepository.findAll()) {
                    operacionRepository.save(new OperacionSensor(est, p.getCodigo(), OperacionSensor.Estado.OK, "sistema"));
                }
            }
        }
    }

    private void crearUsuario(String username, String nombre, Rol rol, String clave) {
        if (usuarioRepository.findByUsername(username).isPresent()) return;
        boolean generada = clave == null || clave.isBlank();
        if (generada) clave = aleatoria(14);
        Usuario u = new Usuario();
        u.setUsername(username);
        u.setNombre(nombre);
        u.setRol(rol);
        u.setPasswordHash(passwordEncoder.encode(clave));
        usuarioRepository.save(u);
        if (generada) log.warn("Usuario '{}' creado con contrasena generada (solo se muestra ahora): {}", username, clave);
    }

    private static BigDecimal bd(double v) { return BigDecimal.valueOf(v); }

    private static String aleatoria(int n) {
        SecureRandom r = new SecureRandom();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < n; i++) sb.append(LETRAS.charAt(r.nextInt(LETRAS.length())));
        return sb.toString();
    }
}
