-- Crear extensiones si es necesario
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";

  -- Insertar configuraciones de escalamiento por defecto
INSERT INTO configuracion_escalamiento (rol_aplicable, tiempo_escalamiento_minutos, tiempo_alerta_proximidad_minutos, activo)
VALUES
    ('D', 60, 30, true),
    ('C', 120, 60, true),
    ('B', 240, 120, true),
    ('A', 0, 0, false)
    ON CONFLICT DO NOTHING;

-- Insertar usuario administrador por defecto
-- Password: admin123 (encriptado con BCrypt)
INSERT INTO usuarios (nombre, email, password, rol, superior_id, hierarchy_path, nivel_jerarquico)
VALUES
    ('Administrador', 'admin@empresa.com', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'A', NULL, '/1/', 0)
    ON CONFLICT DO NOTHING;
