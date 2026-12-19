package com.olimpiadas369.backend.registro.interfaces.rest;

import com.olimpiadas369.backend.registro.application.commandservices.ClaveRespuestasCommandService;
import com.olimpiadas369.backend.registro.application.queryservices.RegistroQueryService;
import com.olimpiadas369.backend.registro.domain.model.queries.GetClaveRespuestasByScopeQuery;
import com.olimpiadas369.backend.registro.domain.model.queries.GetCorreccionesByClaveQuery;
import com.olimpiadas369.backend.registro.domain.model.valueobjects.Curso;
import com.olimpiadas369.backend.registro.domain.model.valueobjects.Grado;
import com.olimpiadas369.backend.registro.domain.model.valueobjects.Nivel;
import com.olimpiadas369.backend.registro.infrastructure.security.CurrentUser;
import com.olimpiadas369.backend.registro.interfaces.rest.resources.*;
import com.olimpiadas369.backend.registro.interfaces.rest.transform.ClaveTransforms;
import com.olimpiadas369.backend.shared.interfaces.rest.transform.ResponseEntityAssembler;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

import static org.springframework.http.MediaType.APPLICATION_JSON_VALUE;

@RestController
@RequestMapping(value = "/api/v1/claves", produces = APPLICATION_JSON_VALUE)
@Tag(name = "Claves de respuestas")
public class ClavesController {

    private final ClaveRespuestasCommandService commands;
    private final RegistroQueryService queries;
    public ClavesController(ClaveRespuestasCommandService commands, RegistroQueryService queries) {
        this.commands = commands; this.queries = queries;
    }

    @GetMapping
    @PreAuthorize("hasRole('TUTOR') or hasRole('ADMIN')")
    @Operation(summary = "Consultar la clave vigente de un curso+nivel+grado")
    public ResponseEntity<ClaveRespuestasResource> getByScope(@RequestParam Curso curso, @RequestParam Nivel nivel,
                                                              @RequestParam Grado grado) {
        return queries.handle(new GetClaveRespuestasByScopeQuery(curso, nivel, grado)).map(ClaveTransforms::toResourceFromEntity)
                .map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PostMapping
    @PreAuthorize("hasRole('TUTOR') or hasRole('ADMIN')")
    @Operation(summary = "Crear la clave de un curso+nivel+grado (20 respuestas A-E)")
    public ResponseEntity<?> create(@Valid @RequestBody CreateClaveRespuestasResource r, @CurrentUser Long usuarioId) {
        return ResponseEntityAssembler.toResponseEntityFromResult(
                commands.handle(ClaveTransforms.toCommandFromResource(r, usuarioId)), id -> id, HttpStatus.CREATED);
    }

    @PutMapping("/{claveId}")
    @PreAuthorize("hasRole('TUTOR') or hasRole('ADMIN')")
    @Operation(summary = "Caso A: corregir una opción de la clave y recalcular las fichas confirmadas")
    public ResponseEntity<?> corregir(@PathVariable Long claveId, @Valid @RequestBody CorregirClaveResource r,
                                      @CurrentUser Long usuarioId) {
        return ResponseEntityAssembler.toResponseEntityFromResult(
                commands.handle(ClaveTransforms.toCommandFromResource(claveId, r, usuarioId)), id -> id, HttpStatus.OK);
    }

    @PostMapping("/{claveId}/pregunta-invalida")
    @PreAuthorize("hasRole('TUTOR') or hasRole('ADMIN')")
    @Operation(summary = "Caso B: pregunta mal planteada, +1 punto a todas las fichas confirmadas")
    public ResponseEntity<?> preguntaInvalida(@PathVariable Long claveId, @Valid @RequestBody PreguntaInvalidaResource r,
                                              @CurrentUser Long usuarioId) {
        return ResponseEntityAssembler.toResponseEntityFromResult(
                commands.handle(ClaveTransforms.toCommandFromResource(claveId, r, usuarioId)), id -> id, HttpStatus.OK);
    }

    @GetMapping("/{claveId}/correcciones")
    @PreAuthorize("hasRole('TUTOR') or hasRole('ADMIN')")
    @Operation(summary = "Historial de correcciones de una clave")
    public ResponseEntity<List<ClaveCorreccionResource>> getCorrecciones(@PathVariable Long claveId) {
        return ResponseEntity.ok(queries.handle(new GetCorreccionesByClaveQuery(claveId)).stream()
                .map(ClaveTransforms::toResourceFromEntity).toList());
    }
}
