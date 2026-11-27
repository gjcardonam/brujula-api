DELETE FROM parametros_sistema WHERE clave = 'max_intentos_practica';

UPDATE parametros_sistema
SET descripcion = 'Horas que descansa un ejercicio de práctica después de responderlo mal',
    actualizado_en = now()
WHERE clave = 'horas_espera_reintento';

INSERT INTO parametros_sistema (clave, valor, descripcion) VALUES
    ('horas_espera_tras_acierto', '168',
     'Horas que descansa un ejercicio de práctica después de responderlo bien'),
    ('minutos_por_pregunta_simulacro', '2',
     'Minutos por pregunta con los que se calcula cuántas preguntas tiene un simulacro según su duración')
ON CONFLICT (clave) DO NOTHING;

CREATE TABLE preguntas_simulacro (
    id_simulacro BIGINT   NOT NULL,
    posicion     SMALLINT NOT NULL,
    id_ejercicio BIGINT   NOT NULL,
    CONSTRAINT pk_preguntas_simulacro PRIMARY KEY (id_simulacro, posicion),
    CONSTRAINT fk_preguntas_simulacro_simulacro FOREIGN KEY (id_simulacro)
        REFERENCES simulacros (id_simulacro) ON DELETE RESTRICT,
    CONSTRAINT fk_preguntas_simulacro_ejercicio FOREIGN KEY (id_ejercicio)
        REFERENCES ejercicios (id_ejercicio) ON DELETE RESTRICT,
    CONSTRAINT ux_preguntas_simulacro_ejercicio UNIQUE (id_simulacro, id_ejercicio),
    CONSTRAINT ck_preguntas_simulacro_posicion_positiva CHECK (posicion > 0)
);

CREATE INDEX ix_intentos_usuario_ejercicio_practica ON intentos (id_usuario, id_ejercicio, respondido_en DESC)
    WHERE id_simulacro IS NULL;

ALTER TABLE simulacros ADD COLUMN total_preguntas SMALLINT;
ALTER TABLE simulacros ADD CONSTRAINT ck_simulacros_total_preguntas CHECK (total_preguntas IS NULL OR total_preguntas > 0);
