package com.olimpiadas369.backend;

import com.jayway.jsonpath.JsonPath;
import com.olimpiadas369.backend.registro.domain.model.aggregates.RespuestaAlumno;
import com.olimpiadas369.backend.registro.domain.model.valueobjects.Opcion;
import com.olimpiadas369.backend.registro.domain.repositories.RegistroRepository;
import com.olimpiadas369.backend.registro.domain.repositories.RespuestaAlumnoRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.testcontainers.junit.jupiter.Testcontainers;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Recorre el flujo real sobre Postgres con las migraciones de Flyway, que el perfil test (H2) no ejecuta. */
@SpringBootTest(properties = {
        "spring.flyway.enabled=true",
        "spring.jpa.hibernate.ddl-auto=validate",
        "app.admin-inicial.nombre=Admin",
        "app.admin-inicial.correo=" + FlujoCompletoPostgresTest.CORREO,
        "app.admin-inicial.password=" + FlujoCompletoPostgresTest.PASSWORD
})
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
@Testcontainers(disabledWithoutDocker = true)
class FlujoCompletoPostgresTest {

    static final String CORREO = "admin@example.com";
    static final String PASSWORD = "clave-de-prueba";

    @Autowired private MockMvc mvc;
    @Autowired private RegistroRepository registros;
    @Autowired private RespuestaAlumnoRepository respuestas;

    private String token;

    @Test
    void desdeLaClaveHastaElExcel() throws Exception {
        token = login();
        long sedeId = crear("/api/v1/sedes", """
                {"nombre":"Sede Norte","fechaEvento":"2026-12-20"}""");

        String bloque = """
                {"sedeId":%d,"curso":"MATEMATICA","nivel":"PRIMARIA","grado":"PRIMERO"}""".formatted(sedeId);
        enviar(post("/api/v1/bloques"), bloque).andExpect(status().isUnprocessableContent());

        enviar(post("/api/v1/claves"), clave("PRIMARIA", 19)).andExpect(status().isBadRequest());
        enviar(post("/api/v1/claves"), clave("INICIAL", 20)).andExpect(status().isUnprocessableContent());
        long claveId = crear("/api/v1/claves", clave("PRIMARIA", 20));
        enviar(post("/api/v1/claves"), clave("PRIMARIA", 20)).andExpect(status().isConflict());

        long bloqueId = crear("/api/v1/bloques", bloque);
        long loteId = crear("/api/v1/lotes", """
                {"bloqueId":%d,"tutorId":1,"totalFotosEsperadas":1}""".formatted(bloqueId));
        long registroId = id(mvc.perform(autenticado(post("/api/v1/vision/procesar-imagen/{id}", subirFoto(loteId))))
                .andExpect(status().isCreated()));
        mvc.perform(autenticado(get("/api/v1/registros/{id}", registroId)))
                .andExpect(jsonPath("$.bloqueId").value(bloqueId))
                .andExpect(jsonPath("$.estado").value("EXTRAIDO"));

        simularCalificacionConLaPregunta1Incorrecta(registroId);
        mvc.perform(autenticado(post("/api/v1/registros/{id}/confirmar", registroId))).andExpect(status().isOk());

        enviar(put("/api/v1/claves/{id}", claveId), """
                {"numeroPregunta":1,"opcionNueva":"B","motivo":"error de registro"}""").andExpect(status().isOk());
        enviar(post("/api/v1/claves/{id}/pregunta-invalida", claveId), """
                {"numeroPregunta":2,"motivo":"ambigua"}""").andExpect(status().isOk());
        enviar(put("/api/v1/claves/{id}", claveId), """
                {"numeroPregunta":21,"opcionNueva":"B"}""").andExpect(status().isNotFound());

        mvc.perform(autenticado(get("/api/v1/claves").param("curso", "MATEMATICA").param("nivel", "PRIMARIA").param("grado", "PRIMERO")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value(2))
                .andExpect(jsonPath("$.detalles", hasSize(20)))
                .andExpect(jsonPath("$.detalles[0].opcionCorrecta").value("B"))
                .andExpect(jsonPath("$.detalles[1].opcionCorrecta").value("A"));
        mvc.perform(autenticado(get("/api/v1/claves/{id}/correcciones", claveId)))
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[?(@.tipo=='ERROR_REGISTRO')].opcionAnterior").value("A"))
                .andExpect(jsonPath("$[?(@.tipo=='ERROR_REGISTRO')].aplicadoPorId").value(1))
                .andExpect(jsonPath("$[?(@.tipo=='ERROR_REGISTRO')].fichasRecalculadas").value(1));
        mvc.perform(autenticado(get("/api/v1/registros/confirmados").param("bloqueId", String.valueOf(bloqueId))))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].correctas").value(1))
                .andExpect(jsonPath("$[0].incorrectas").value(0))
                .andExpect(jsonPath("$[0].puntaje").value(21));

        mvc.perform(autenticado(get("/api/v1/exportacion/bloques/{id}.xlsx", bloqueId))).andExpect(status().isOk());
    }

    @Test
    void corsSoloAceptaElOrigenConfigurado() throws Exception {
        mvc.perform(preflight("http://localhost:4200")).andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:4200"));
        mvc.perform(preflight("http://otro-sitio.example")).andExpect(status().isForbidden())
                .andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
    }

    private static MockHttpServletRequestBuilder preflight(String origin) {
        return options("/api/v1/sedes").header("Origin", origin)
                .header("Access-Control-Request-Method", "POST")
                .header("Access-Control-Request-Headers", "authorization,content-type");
    }

    private String login() throws Exception {
        String body = mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content("""
                        {"correo":"%s","password":"%s"}""".formatted(CORREO, PASSWORD)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.token");
    }

    private static String clave(String nivel, int preguntas) {
        String detalles = IntStream.rangeClosed(1, preguntas)
                .mapToObj("{\"numeroPregunta\":%d,\"opcionCorrecta\":\"A\"}"::formatted).collect(Collectors.joining(","));
        return """
                {"curso":"MATEMATICA","nivel":"%s","grado":"PRIMERO","detalles":[%s]}""".formatted(nivel, detalles);
    }

    private long subirFoto(long loteId) throws Exception {
        var out = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(200, 300, BufferedImage.TYPE_INT_RGB), "jpg", out);
        return id(mvc.perform(autenticado(multipart("/api/v1/imagenes")
                        .file(new MockMultipartFile("file", "ficha.jpg", "image/jpeg", out.toByteArray()))
                        .param("loteId", String.valueOf(loteId)).param("ordenEnLote", "1")))
                .andExpect(status().isCreated()));
    }

    /** La calificación automática contra la clave todavía no existe (ver state/pendientes.md). */
    private void simularCalificacionConLaPregunta1Incorrecta(long registroId) {
        respuestas.save(new RespuestaAlumno(registroId, (short) 1, Opcion.B, false, "{}"));
        var registro = registros.findById(registroId).orElseThrow();
        registro.setIncorrectas((short) 1);
        registros.save(registro);
    }

    private long crear(String url, String json) throws Exception {
        return id(enviar(post(url), json).andExpect(status().isCreated()));
    }

    private ResultActions enviar(MockHttpServletRequestBuilder request, String json) throws Exception {
        return mvc.perform(autenticado(request.contentType(MediaType.APPLICATION_JSON).content(json)));
    }

    private <B extends org.springframework.test.web.servlet.request.AbstractMockHttpServletRequestBuilder<B>> B autenticado(B request) {
        return request.header("Authorization", "Bearer " + token);
    }

    private static long id(ResultActions result) throws Exception {
        return Long.parseLong(result.andReturn().getResponse().getContentAsString());
    }
}
