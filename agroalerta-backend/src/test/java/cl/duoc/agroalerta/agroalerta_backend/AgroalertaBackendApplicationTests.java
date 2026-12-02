package cl.duoc.agroalerta.agroalerta_backend;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class AgroalertaBackendApplicationTests {

    @Autowired MockMvc mvc;

    private String login(String user, String pass) throws Exception {
        String body = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + user + "\",\"password\":\"" + pass + "\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return "Bearer " + JsonPath.read(body, "$.token");
    }

    private String tecnico() throws Exception { return login("tecnico", "Tecnico-123"); }
    private String supervisor() throws Exception { return login("supervisor", "Supervisor-123"); }

    /** Id de la estacion en la posicion indicada (0 = C1, 2 = C3, 3 = C4). */
    private int estacionId(String auth, int indice) throws Exception {
        String body = mvc.perform(get("/api/estaciones").header("Authorization", auth))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$[" + indice + "].id");
    }

    private String lectura(int estacionId, double temperatura) {
        return "{\"estacionId\":" + estacionId + ",\"humedadSuelo\":60,\"temperatura\":" + temperatura
                + ",\"humedadRelativa\":70,\"radiacionSolar\":100,\"nivelEstanque\":80,\"caudal\":15}";
    }

    @Test
    void loginConClaveIncorrectaDevuelve401() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"tecnico\",\"password\":\"mala\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void sinTokenDevuelve401() throws Exception {
        mvc.perform(get("/api/estaciones")).andExpect(status().isUnauthorized());
    }

    @Test
    void tecnicoVeSoloBuenoOMalo() throws Exception {
        String auth = tecnico();
        int c3 = estacionId(auth, 2);
        mvc.perform(get("/api/estaciones/" + c3 + "/sensores").header("Authorization", auth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.vista").value("TECNICO"))
                .andExpect(jsonPath("$.sensores", hasSize(6)))
                .andExpect(jsonPath("$.sensores[*].valor").doesNotExist())
                .andExpect(jsonPath("$.sensores[*].unidad").doesNotExist())
                .andExpect(jsonPath("$.sensores[*].estado", everyItem(anyOf(is("BUENO"), is("MALO")))))
                // Cuartel 3 se siembra con estanque en 42 % (minimo 45 %) => MALO
                .andExpect(jsonPath("$.sensores[?(@.codigo=='NIVEL_ESTANQUE')].estado").value("MALO"))
                .andExpect(jsonPath("$.estadoGeneral").value("MALO"));
    }

    @Test
    void supervisorVeValorYUnidad() throws Exception {
        String auth = supervisor();
        int c3 = estacionId(auth, 2);
        mvc.perform(get("/api/estaciones/" + c3 + "/sensores").header("Authorization", auth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.vista").value("SUPERVISOR"))
                .andExpect(jsonPath("$.sensores[?(@.codigo=='TEMPERATURA')].valor").value(12.4))
                .andExpect(jsonPath("$.sensores[?(@.codigo=='TEMPERATURA')].unidad").value("°C"));
    }

    @Test
    void historialYRegistroDeLecturasSonSoloDelSupervisor() throws Exception {
        String t = tecnico();
        int c3 = estacionId(t, 2);
        mvc.perform(get("/api/estaciones/" + c3 + "/lecturas").header("Authorization", t))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/lecturas").header("Authorization", t).contentType(MediaType.APPLICATION_JSON)
                        .content(lectura(c3, 12)))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/estaciones/" + c3 + "/lecturas").header("Authorization", supervisor()))
                .andExpect(status().isOk());
    }

    @Test
    void lecturaConHeladaGeneraAlertaCritica() throws Exception {
        String auth = supervisor();
        int c1 = estacionId(auth, 0);
        mvc.perform(post("/api/lecturas").header("Authorization", auth).contentType(MediaType.APPLICATION_JSON)
                        .content(lectura(c1, 1.0)))
                .andExpect(status().isCreated());
        mvc.perform(get("/api/alertas?severidad=CRITICA&estado=PENDIENTE").header("Authorization", auth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.tipo=='HELADA' && @.estacionId==" + c1 + ")]", hasSize(1)));
    }

    @Test
    void aceptarAlertaEsIdempotenteYRegistraQuien() throws Exception {
        String auth = tecnico();
        int c4 = estacionId(auth, 3);
        mvc.perform(post("/api/lecturas").header("Authorization", supervisor()).contentType(MediaType.APPLICATION_JSON)
                        .content(lectura(c4, 0.5)))
                .andExpect(status().isCreated());
        String lista = mvc.perform(get("/api/alertas?estado=PENDIENTE").header("Authorization", auth))
                .andReturn().getResponse().getContentAsString();
        int alertaId = ((Number) ((java.util.List<?>) JsonPath.read(lista, "$[?(@.estacionId==" + c4 + ")].id")).get(0)).intValue();

        long hace = System.currentTimeMillis() - 60_000;
        for (int i = 0; i < 2; i++) { // el segundo intento simula el reintento de la app
            mvc.perform(post("/api/alertas/" + alertaId + "/aceptar").header("Authorization", auth)
                            .contentType(MediaType.APPLICATION_JSON).content("{\"fechaDispositivo\":" + hace + "}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.estado").value("ATENDIDA"))
                    .andExpect(jsonPath("$.atendidaPor").value("Técnico de campo"))
                    .andExpect(jsonPath("$.atendidaEn").value(hace));
        }
    }

    @Test
    void alertaInexistenteDevuelve404() throws Exception {
        mvc.perform(get("/api/alertas/999999").header("Authorization", tecnico())).andExpect(status().isNotFound());
    }

    @Test
    void lecturaIncompletaDevuelve400() throws Exception {
        mvc.perform(post("/api/lecturas").header("Authorization", supervisor()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"estacionId\":1}"))
                .andExpect(status().isBadRequest());
    }

    private String gerente() throws Exception { return login("gerente", "Gerente-123"); }

    @Test
    void registroCreaCuentaConElRolElegidoYPermiteEntrar() throws Exception {
        String body = "{\"username\":\"ana.gerente\",\"password\":\"clave123\",\"nombre\":\"Ana Soto\",\"rol\":\"GERENTE\"}";
        mvc.perform(post("/api/auth/registro").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.rol").value("GERENTE"))
                .andExpect(jsonPath("$.token").isNotEmpty());
        login("ana.gerente", "clave123");
        // mismo usuario otra vez => 409
        mvc.perform(post("/api/auth/registro").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isConflict());
    }

    @Test
    void registroConDatosInvalidosDevuelve400() throws Exception {
        mvc.perform(post("/api/auth/registro").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"ab\",\"password\":\"123\",\"nombre\":\"\",\"rol\":\"TECNICO\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void gerenteVeElResumenDelPredio() throws Exception {
        mvc.perform(get("/api/resumen").header("Authorization", gerente()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalEstaciones").value(5))
                .andExpect(jsonPath("$.sensoresTotal").value(30))
                .andExpect(jsonPath("$.actuadoresTotal").value(3))
                .andExpect(jsonPath("$.estaciones", hasSize(5)));
    }

    @Test
    void resumenEsSoloDelGerente() throws Exception {
        mvc.perform(get("/api/resumen").header("Authorization", tecnico())).andExpect(status().isForbidden());
        mvc.perform(get("/api/resumen").header("Authorization", supervisor())).andExpect(status().isForbidden());
    }

    @Test
    void tecnicoCambiaElEstadoDeUnSensor() throws Exception {
        String t = tecnico();
        int c2 = estacionId(t, 1);
        String url = "/api/estaciones/" + c2 + "/sensores/CAUDAL/estado";
        mvc.perform(put(url).header("Authorization", t).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"estado\":\"EN_MANTENCION\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.operacion").value("EN_MANTENCION"))
                .andExpect(jsonPath("$.actualizadoPor").value("tecnico"));
        mvc.perform(get("/api/estaciones/" + c2 + "/sensores").header("Authorization", t))
                .andExpect(jsonPath("$.sensores[?(@.codigo=='CAUDAL')].operacion").value("EN_MANTENCION"))
                .andExpect(jsonPath("$.sensores[?(@.codigo=='CAUDAL')].estado").value("MALO"));
        // se deja como estaba para no afectar otros tests
        mvc.perform(put(url).header("Authorization", t).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"estado\":\"OK\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void soloElTecnicoCambiaEstadosDeSensor() throws Exception {
        String s = supervisor();
        int c2 = estacionId(s, 1);
        mvc.perform(put("/api/estaciones/" + c2 + "/sensores/CAUDAL/estado").header("Authorization", s)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"estado\":\"ERROR\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(put("/api/estaciones/" + c2 + "/sensores/NO_EXISTE/estado").header("Authorization", tecnico())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"estado\":\"ERROR\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void soloElSupervisorActivaYDesactivaActuadores() throws Exception {
        String s = supervisor();
        int c3 = estacionId(s, 2);
        String lista = mvc.perform(get("/api/estaciones/" + c3 + "/actuadores").header("Authorization", s))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        int actuadorId = JsonPath.read(lista, "$[0].id");
        String url = "/api/actuadores/" + actuadorId;

        mvc.perform(patch(url).header("Authorization", tecnico()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"activo\":true}"))
                .andExpect(status().isForbidden());
        mvc.perform(patch(url).header("Authorization", s).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"activo\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activo").value(true));
        mvc.perform(patch(url).header("Authorization", s).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"activo\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activo").value(false));
    }

    @Test
    void usuarioRegistraSuTelefonoParaRecibirSms() throws Exception {
        String t = tecnico();
        mvc.perform(put("/api/auth/telefono").header("Authorization", t).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"telefono\":\"+56912345678\"}"))
                .andExpect(status().isOk());
        mvc.perform(put("/api/auth/telefono").header("Authorization", t).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"telefono\":\"912345678\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(put("/api/auth/telefono").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"telefono\":\"+56912345678\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void registroAceptaTelefonoOpcional() throws Exception {
        mvc.perform(post("/api/auth/registro").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"luis.sms\",\"password\":\"clave123\",\"nombre\":\"Luis\",\"rol\":\"SUPERVISOR\",\"telefono\":\"+56987654321\"}"))
                .andExpect(status().isCreated());
        // con SMS desactivado (sin variables TWILIO_*) una lectura con helada igual se registra sin error
        int c2 = estacionId(supervisor(), 1);
        mvc.perform(post("/api/lecturas").header("Authorization", supervisor()).contentType(MediaType.APPLICATION_JSON)
                        .content(lectura(c2, 0.5)))
                .andExpect(status().isCreated());
    }
}
