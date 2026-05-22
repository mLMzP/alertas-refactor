-- Agregar columna a la tabla existente
ALTER TABLE configuracion_escalamiento
    ADD COLUMN tipo_escalamiento VARCHAR(20) DEFAULT 'INMEDIATO';

-- Actualizar configuraciones existentes
UPDATE configuracion_escalamiento
SET tipo_escalamiento = 'INMEDIATO'
WHERE rol_aplicable IN ('D', 'C', 'B');

UPDATE configuracion_escalamiento
SET tipo_escalamiento = 'INMEDIATO'
WHERE rol_aplicable = 'A';