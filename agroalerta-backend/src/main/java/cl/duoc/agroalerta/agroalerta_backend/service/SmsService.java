package cl.duoc.agroalerta.agroalerta_backend.service;

import cl.duoc.agroalerta.agroalerta_backend.model.Alerta;
import cl.duoc.agroalerta.agroalerta_backend.model.Usuario;
import cl.duoc.agroalerta.agroalerta_backend.repository.UsuarioRepository;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Envia un SMS (via Twilio) a todos los usuarios con telefono cuando se crea una alerta.
 * Si TWILIO_ACCOUNT_SID / TWILIO_AUTH_TOKEN / TWILIO_FROM no estan definidas, no envia nada (solo deja una linea en el log).
 */
@Service
public class SmsService {
    private static final Logger log = LoggerFactory.getLogger(SmsService.class);

    private final UsuarioRepository usuarioRepository;
    private final HttpClient http = HttpClient.newHttpClient();

    @Value("${agroalerta.sms.account-sid:}")
    private String accountSid;
    @Value("${agroalerta.sms.auth-token:}")
    private String authToken;
    @Value("${agroalerta.sms.from:}")
    private String from;

    public SmsService(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    private boolean habilitado() {
        return !accountSid.isBlank() && !authToken.isBlank() && !from.isBlank();
    }

    /** Nunca lanza excepciones: un fallo del SMS no debe impedir que se guarde la lectura o la alerta. */
    public void notificarAlerta(Alerta a) {
        try {
            List<String> destinos = usuarioRepository.findByActivoTrueAndTelefonoIsNotNull().stream()
                    .map(Usuario::getTelefono).toList();
            if (destinos.isEmpty()) return;
            if (!habilitado()) {
                log.info("SMS desactivado (faltan variables TWILIO_*): alerta '{}' no enviada a {} destinatario(s)",
                        a.getTitulo(), destinos.size());
                return;
            }
            String texto = "AgroAlerta " + a.getSeveridad() + ": " + a.getTitulo() + ". " + a.getMensaje();
            for (String to : destinos) {
                CompletableFuture.runAsync(() -> enviar(to, texto));
            }
        } catch (Exception e) {
            log.warn("No se pudo preparar el envio de SMS: {}", e.getMessage());
        }
    }

    private void enviar(String to, String texto) {
        try {
            String body = "To=" + enc(to) + "&From=" + enc(from) + "&Body=" + enc(texto);
            String credenciales = Base64.getEncoder()
                    .encodeToString((accountSid + ":" + authToken).getBytes(StandardCharsets.UTF_8));
            HttpRequest req = HttpRequest.newBuilder(
                            URI.create("https://api.twilio.com/2010-04-01/Accounts/" + accountSid + "/Messages.json"))
                    .header("Authorization", "Basic " + credenciales)
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .build();
            HttpResponse<String> resp = http.send(req, HttpResponse.BodyHandlers.ofString());
            if (resp.statusCode() / 100 != 2) {
                log.warn("Twilio respondio {} al enviar un SMS", resp.statusCode());
            }
        } catch (Exception e) {
            log.warn("No se pudo enviar un SMS: {}", e.getMessage());
        }
    }

    private static String enc(String s) {
        return URLEncoder.encode(s, StandardCharsets.UTF_8);
    }
}
