-- Datos ficticios para desarrollo local. Solo el perfil dev incluye esta carpeta en
-- spring.flyway.locations; prod nunca la ejecuta. Si ya están cargados, no hace nada.
-- Contraseña de todos los tutores: Tutor369!

DO $$
DECLARE
    nombres TEXT[] := ARRAY['Ana','Bruno','Carla','Diego','Elena','Fabio','Gabriela','Hugo','Inés','Joaquín','Karen','Leonardo'];
    apellidos TEXT[] := ARRAY['Quispe','Flores','Sánchez','Rodríguez','García','Rojas','Huamán','Mamani','Vásquez','Ramos',
                              'Díaz','Torres','López','Gonzales','Pérez','Chávez','Mendoza','Espinoza','Castillo','Núñez'];
    tutores BIGINT[];
    colegios_ids BIGINT[];
    b RECORD;
    v_sede BIGINT; v_clave BIGINT; v_bloque BIGINT; v_lote BIGINT; v_imagen BIGINT; v_registro BIGINT; v_tutor BIGINT;
    v_colegio BIGINT; v_estado TEXT; v_fecha TIMESTAMPTZ; v_ruta TEXT; i INT;
BEGIN
    IF EXISTS (SELECT 1 FROM sedes WHERE nombre = 'Sede Demo Centro') THEN RETURN; END IF;

    INSERT INTO usuarios (nombre_completo, correo, password_hash, rol, estado, desactivado_en, created_at, updated_at)
    SELECT 'Tutor Demo ' || n, 'tutor' || n || '@demo.test',
           '$2a$10$icFRx2LIgYU7pDUvOpyEI.uuQ//Af0DlQFrZdEfP8VU93PYG9eyg2', 'TUTOR',
           CASE WHEN n = 5 THEN 'INACTIVO' ELSE 'ACTIVO' END,
           CASE WHEN n = 5 THEN now() - INTERVAL '59 days' END, now() - INTERVAL '70 days', now()
    FROM generate_series(1, 5) n
    ON CONFLICT (correo) DO NOTHING;
    SELECT array_agg(id ORDER BY correo) INTO tutores FROM usuarios WHERE correo LIKE 'tutor_@demo.test';

    INSERT INTO sedes (nombre, direccion, fecha_evento, estado, created_at, updated_at) VALUES
        ('Sede Demo Centro', 'Av. Ficticia 100', CURRENT_DATE, 'EN_CURSO', now() - INTERVAL '15 days', now()),
        ('Sede Demo Norte', 'Jr. Inventado 200', CURRENT_DATE + 30, 'PROGRAMADA', now() - INTERVAL '10 days', now()),
        ('Sede Demo Sur', 'Calle Ejemplo 300', CURRENT_DATE - 60, 'CERRADA', now() - INTERVAL '75 days', now());

    INSERT INTO usuario_sedes (usuario_id, sede_id, fecha_asignacion, activo_en_sede)
    SELECT tutores[x.tutor], s.id, now() - INTERVAL '5 days', x.activo
    FROM (VALUES (1, 'Sede Demo Centro', TRUE), (2, 'Sede Demo Centro', TRUE), (3, 'Sede Demo Centro', TRUE),
                 (4, 'Sede Demo Norte', TRUE), (1, 'Sede Demo Sur', FALSE), (5, 'Sede Demo Sur', FALSE)) x(tutor, sede, activo)
    JOIN sedes s ON s.nombre = x.sede;

    INSERT INTO colegios (nombre, nombre_normalizado, created_at, updated_at)
    SELECT c, translate(lower(c), 'áéíóúüñ', 'aeiouun'), now(), now()
    FROM unnest(ARRAY['I.E. Demo Los Álamos','I.E. Demo San Martín','I.E. Demo Corazón de Cristo','I.E. Demo Nuevo Perú',
                      'I.E. Demo Santa Lucía','I.E. Demo José Olaya','I.E. Demo El Porvenir','I.E. Demo Niño Jesús']) c
    ON CONFLICT (nombre) DO NOTHING;
    SELECT array_agg(id ORDER BY id) INTO colegios_ids FROM colegios WHERE nombre LIKE 'I.E. Demo %';

    INSERT INTO apellido_comunes (apellido, apellido_normalizado)
    SELECT a, translate(lower(a), 'áéíóúüñ', 'aeiouun') FROM unnest(apellidos) a
    ON CONFLICT (apellido) DO NOTHING;

    -- CIENCIA queda sin claves a propósito, para poder probar el alta de una clave.
    INSERT INTO clave_respuestas (curso, nivel, grado, creado_por_id, version, created_at, updated_at)
    SELECT c, g.nivel, g.grado, tutores[1], 1, now() - INTERVAL '70 days', now()
    FROM unnest(ARRAY['MATEMATICA','COMUNICACION']) c
    CROSS JOIN (VALUES ('PRIMARIA','PRIMERO'),('PRIMARIA','SEGUNDO'),('PRIMARIA','TERCERO'),('PRIMARIA','CUARTO'),
                       ('PRIMARIA','QUINTO'),('PRIMARIA','SEXTO'),('SECUNDARIA','PRIMERO'),('SECUNDARIA','SEGUNDO'),
                       ('SECUNDARIA','TERCERO'),('SECUNDARIA','CUARTO'),('SECUNDARIA','QUINTO')) g(nivel, grado)
    ON CONFLICT (curso, nivel, grado) DO NOTHING;
    INSERT INTO clave_respuesta_detalles (clave_respuestas_id, numero_pregunta, opcion_correcta)
    SELECT k.id, n, chr((65 + (n * 3 + n / 4 + k.id) % 5)::INT)
    FROM clave_respuestas k CROSS JOIN generate_series(1, 20) n
    WHERE NOT EXISTS (SELECT 1 FROM clave_respuesta_detalles d WHERE d.clave_respuestas_id = k.id);

    SELECT id INTO v_clave FROM clave_respuestas WHERE curso = 'MATEMATICA' AND nivel = 'PRIMARIA' AND grado = 'TERCERO';
    UPDATE clave_respuestas SET version = version + 1 WHERE id = v_clave;
    INSERT INTO clave_correcciones (clave_respuestas_id, tipo, numero_pregunta, opcion_anterior, opcion_nueva, motivo,
                                    aplicado_por_id, fichas_recalculadas, created_at)
    SELECT v_clave, 'ERROR_REGISTRO', 5, chr(65 + (ascii(opcion_correcta) - 64) % 5), opcion_correcta,
           'Corregida antes del evento (dato de prueba)', tutores[1], 0, now() - INTERVAL '65 days'
    FROM clave_respuesta_detalles WHERE clave_respuestas_id = v_clave AND numero_pregunta = 5;

    FOR b IN
        SELECT * FROM (VALUES
            ('Sede Demo Centro', 'MATEMATICA',   'PRIMARIA',   'TERCERO', 1, 'COMPLETADO', 12),
            ('Sede Demo Centro', 'COMUNICACION', 'PRIMARIA',   'QUINTO',  2, 'REVISION',   12),
            ('Sede Demo Centro', 'MATEMATICA',   'SECUNDARIA', 'SEGUNDO', 3, 'SUBIENDO',    5),
            ('Sede Demo Centro', 'MATEMATICA',   'INICIAL',    'CINCO',   1, 'COMPLETADO',  6),
            ('Sede Demo Centro', 'COMUNICACION', 'SECUNDARIA', 'CUARTO',  0, 'LIBRE',       0),
            ('Sede Demo Norte',  'MATEMATICA',   'PRIMARIA',   'TERCERO', 0, 'LIBRE',       0),
            ('Sede Demo Norte',  'COMUNICACION', 'PRIMARIA',   'PRIMERO', 4, 'LIBRE',       0),
            ('Sede Demo Sur',    'MATEMATICA',   'PRIMARIA',   'TERCERO', 1, 'COMPLETADO',  8),
            ('Sede Demo Sur',    'MATEMATICA',   'SECUNDARIA', 'QUINTO',  5, 'COMPLETADO',  8)
        ) t(sede, curso, nivel, grado, tutor, modo, fichas)
    LOOP
        SELECT id, LEAST(fecha_evento::TIMESTAMPTZ, now() - INTERVAL '3 hours') INTO v_sede, v_fecha FROM sedes WHERE nombre = b.sede;
        v_tutor := CASE WHEN b.tutor > 0 THEN tutores[b.tutor] END;

        INSERT INTO bloques (sede_id, curso, nivel, grado, tutor_asignado_id, bloqueado_desde, completado, completado_en,
                             completado_por_id, created_at, updated_at)
        VALUES (v_sede, b.curso, b.nivel, b.grado, v_tutor,
                CASE WHEN b.modo <> 'LIBRE' THEN v_fecha END, b.modo = 'COMPLETADO',
                CASE WHEN b.modo = 'COMPLETADO' THEN v_fecha + INTERVAL '2 hours' END,
                CASE WHEN b.modo = 'COMPLETADO' THEN v_tutor END, v_fecha, v_fecha)
        RETURNING id INTO v_bloque;
        CONTINUE WHEN b.modo = 'LIBRE';

        INSERT INTO lotes (bloque_id, tutor_id, estado, total_fotos_esperadas, total_fotos_recibidas, ultima_foto_tomada_at,
                           created_at, updated_at)
        VALUES (v_bloque, v_tutor, CASE WHEN b.modo = 'SUBIENDO' THEN 'SUBIENDO' ELSE 'PROCESADO' END,
                CASE WHEN b.modo = 'SUBIENDO' THEN 10 ELSE b.fichas END, b.fichas, v_fecha + INTERVAL '30 minutes', v_fecha, v_fecha)
        RETURNING id INTO v_lote;

        SELECT id INTO v_clave FROM clave_respuestas WHERE curso = b.curso AND nivel = b.nivel AND grado = b.grado;

        FOR i IN 1..b.fichas LOOP
            v_ruta := format('demo/lotes/%s/%s', v_lote, i);
            INSERT INTO imagenes (lote_id, orden_en_lote, storage_path, storage_path_censurada, bytes, hash_sha256, created_at, updated_at)
            VALUES (v_lote, i, v_ruta, v_ruta || '_censurada', 250000 + i * 1000, encode(sha256(v_ruta::BYTEA), 'hex'), v_fecha, v_fecha)
            RETURNING id INTO v_imagen;
            CONTINUE WHEN b.modo = 'SUBIENDO';

            v_estado := CASE WHEN b.modo = 'COMPLETADO' THEN 'CONFIRMADO'
                             ELSE (ARRAY['EXTRAIDO','EN_REVISION','CON_OBSERVACION','CONFIRMADO'])[1 + i % 4] END;
            v_colegio := colegios_ids[1 + (i + v_bloque) % array_length(colegios_ids, 1)];

            INSERT INTO registros (lote_id, bloque_id, imagen_id, nombre, apellidos, colegio_id, colegio_texto_extraido,
                                   hora_finalizacion, correctas, incorrectas, estado, tiene_observacion, confianza_promedio,
                                   revisor_actual_id, revisor_tomada_at, confirmado_por_id, confirmado_at, created_at, updated_at)
            VALUES (v_lote, v_bloque, v_imagen, nombres[1 + (i + v_bloque) % 12],
                    apellidos[1 + (i * 3 + v_bloque) % 20] || ' ' || apellidos[1 + (i * 7 + v_bloque * 2) % 20],
                    v_colegio, (SELECT nombre_normalizado FROM colegios WHERE id = v_colegio),
                    TIME '10:00' + i * INTERVAL '3 minutes',
                    CASE WHEN b.nivel = 'INICIAL' THEN 5 + i % 5 ELSE 0 END, CASE WHEN b.nivel = 'INICIAL' THEN i % 3 ELSE 0 END,
                    v_estado, v_estado = 'CON_OBSERVACION', CASE WHEN v_estado = 'CON_OBSERVACION' THEN 0.580 ELSE 0.900 + i * 0.005 END,
                    CASE WHEN v_estado = 'EN_REVISION' THEN v_tutor END, CASE WHEN v_estado = 'EN_REVISION' THEN now() END,
                    CASE WHEN v_estado = 'CONFIRMADO' THEN v_tutor END,
                    CASE WHEN v_estado = 'CONFIRMADO' THEN v_fecha + INTERVAL '1 hour' END, v_fecha, v_fecha)
            RETURNING id INTO v_registro;

            IF b.nivel <> 'INICIAL' THEN
                INSERT INTO respuesta_alumnos (registro_id, numero_pregunta, opcion_marcada, es_correcta, estados_opciones_json,
                                               revisada_por_humano, created_at, updated_at)
                SELECT v_registro, m.numero_pregunta, CASE WHEN m.tipo IN ('CORRECTA','INCORRECTA') THEN m.marcada END,
                       CASE m.tipo WHEN 'CORRECTA' THEN TRUE WHEN 'BLANCO' THEN NULL ELSE FALSE END,
                       (SELECT jsonb_object_agg(o, CASE WHEN (m.tipo <> 'BLANCO' AND o = m.marcada) OR (m.tipo = 'ANULADA' AND o = m.correcta)
                                                        THEN 'MARCADA' ELSE 'VACIA' END)
                        FROM unnest(ARRAY['A','B','C','D','E']) o),
                       v_estado = 'CONFIRMADO', v_fecha, v_fecha
                FROM (SELECT t.*, CASE WHEN t.tipo = 'CORRECTA' THEN t.correcta ELSE chr(65 + (ascii(t.correcta) - 64) % 5) END AS marcada
                      FROM (SELECT d.numero_pregunta, d.opcion_correcta AS correcta,
                                   CASE WHEN p.h < i % 3 THEN 'BLANCO'
                                        WHEN p.h = 3 AND i % 4 = 0 THEN 'ANULADA'
                                        WHEN p.h BETWEEN 4 AND 4 + (i * 5 + v_bloque) % 9 THEN 'INCORRECTA'
                                        ELSE 'CORRECTA' END AS tipo
                            FROM clave_respuesta_detalles d
                            CROSS JOIN LATERAL (SELECT (d.numero_pregunta * 11 + i * 7 + v_bloque) % 20 AS h) p
                            WHERE d.clave_respuestas_id = v_clave) t) m;

                UPDATE registros r
                SET correctas = c.correctas, incorrectas = c.incorrectas, anuladas = c.anuladas, blancos = c.blancos
                FROM (SELECT count(*) FILTER (WHERE es_correcta) AS correctas,
                             count(*) FILTER (WHERE NOT es_correcta AND opcion_marcada IS NOT NULL) AS incorrectas,
                             count(*) FILTER (WHERE NOT es_correcta AND opcion_marcada IS NULL) AS anuladas,
                             count(*) FILTER (WHERE es_correcta IS NULL) AS blancos
                      FROM respuesta_alumnos WHERE registro_id = v_registro) c
                WHERE r.id = v_registro;
            END IF;
            UPDATE registros SET puntaje = correctas * 20 - incorrectas WHERE id = v_registro;

            IF v_estado = 'CONFIRMADO' THEN
                INSERT INTO auditoria_acciones (usuario_id, accion, entidad, entidad_id, created_at)
                VALUES (v_tutor, 'ConfirmarRegistroCommand', 'Registro', v_registro, v_fecha + INTERVAL '1 hour');
            END IF;
        END LOOP;
    END LOOP;
END $$;
