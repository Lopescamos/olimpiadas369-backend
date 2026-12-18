package com.olimpiadas369.backend;

import com.jayway.jsonpath.JsonPath;
import com.olimpiadas369.backend.registro.domain.services.Normalizador;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.nio.charset.StandardCharsets;

import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.flyway.enabled=true",
        "spring.flyway.locations=classpath:db/migration,classpath:db/datos-prueba",
        "spring.jpa.hibernate.ddl-auto=validate",
        "app.admin-inicial.nombre=Admin",
        "app.admin-inicial.correo=admin@example.com",
        "app.admin-inicial.password=clave-de-prueba"
})
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
@Testcontainers(disabledWithoutDocker = true)
class DatosDePruebaPostgresTest {

    @Autowired private MockMvc mvc;
    @Autowired private JdbcTemplate jdbc;

    @Test
    void losPuntajesCuadranConLasRespuestasYLaClave() {
        assertEquals(46, contar("registros"));
        assertEquals(0, contar("registros WHERE puntaje <> correctas * 20 - incorrectas"));
        assertEquals(0, contar("""
                registros r JOIN bloques b ON b.id = r.bloque_id WHERE b.nivel <> 'INICIAL'
                AND (r.correctas + r.incorrectas + r.anuladas + r.blancos <> 20
                     OR (SELECT count(*) FROM respuesta_alumnos a WHERE a.registro_id = r.id) <> 20)"""));
        assertEquals(0, contar("""
                respuesta_alumnos a JOIN registros r ON r.id = a.registro_id JOIN bloques b ON b.id = r.bloque_id
                JOIN clave_respuestas k ON k.curso = b.curso AND k.nivel = b.nivel AND k.grado = b.grado
                JOIN clave_respuesta_detalles d ON d.clave_respuestas_id = k.id AND d.numero_pregunta = a.numero_pregunta
                WHERE a.opcion_marcada IS NOT NULL AND a.es_correcta <> (a.opcion_marcada = d.opcion_correcta)"""));
        jdbc.queryForList("SELECT nombre, nombre_normalizado FROM colegios").forEach(c ->
                assertEquals(Normalizador.normalizar((String) c.get("nombre")), c.get("nombre_normalizado")));
    }

    @Test
    void volverAEjecutarloNoDuplicaNada() throws Exception {
        jdbc.execute(new ClassPathResource("db/datos-prueba/R__datos_de_prueba.sql").getContentAsString(StandardCharsets.UTF_8));

        assertEquals(3, contar("sedes"));
        assertEquals(9, contar("bloques"));
        assertEquals(46, contar("registros"));
    }

    @Test
    void elAdminInicialYLosTutoresEntranYVenLosDatos() throws Exception {
        login("tutor1@demo.test", "Tutor369!");
        String admin = "Bearer " + login("admin@example.com", "clave-de-prueba");
        Long bloqueId = jdbc.queryForObject("""
                SELECT b.id FROM bloques b JOIN sedes s ON s.id = b.sede_id
                WHERE s.nombre = 'Sede Demo Centro' AND b.nivel = 'PRIMARIA' AND b.completado""", Long.class);

        mvc.perform(get("/api/v1/sedes").header("Authorization", admin)).andExpect(jsonPath("$", hasSize(3)));
        mvc.perform(get("/api/v1/registros/confirmados").param("bloqueId", String.valueOf(bloqueId)).header("Authorization", admin))
                .andExpect(jsonPath("$", hasSize(12)));
        mvc.perform(get("/api/v1/exportacion/bloques/{id}.xlsx", bloqueId).header("Authorization", admin)).andExpect(status().isOk());
    }

    private int contar(String desde) {
        return jdbc.queryForObject("SELECT count(*) FROM " + desde, Integer.class);
    }

    private String login(String correo, String password) throws Exception {
        String body = mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content("""
                        {"correo":"%s","password":"%s"}""".formatted(correo, password)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.token");
    }
}
