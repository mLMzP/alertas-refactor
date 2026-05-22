
// ==================== SQL DE INICIALIZACIÓN ====================

/*
-- Script SQL para inicializar datos de prueba

-- Configuraciones de escalamiento por rol
INSERT INTO configuracion_escalamiento (rol_aplicable, tiempo_escalamiento_minutos, tiempo_alerta_proximidad_minutos, activo) VALUES
('D', 60, 30, true),   -- Rol D: escala después de 60 min, alerta 30 min antes
('C', 120, 60, true),  -- Rol C: escala después de 120 min
('B', 240, 120, true), -- Rol B: escala después de 240 min
('A', 0, 0, false);    -- Rol A: no escala (es el nivel máximo)

-- Usuarios de ejemplo con jerarquía
-- Nivel A (CEO)
INSERT INTO usuarios (nombre, email, password, rol, superior_id, hierarchy_path, nivel_jerarquico) VALUES
('CEO Juan Pérez', 'ceo@empresa.com', '$2a$10$encrypted_password', 'A', NULL, '/1/', 0);

-- Nivel B (Gerentes)
INSERT INTO usuarios (nombre, email, password, rol, superior_id, hierarchy_path, nivel_jerarquico) VALUES
('Gerente María García', 'maria@empresa.com', '$2a$10$encrypted_password', 'B', 1, '/1/2/', 1),
('Gerente Carlos López', 'carlos@empresa.com', '$2a$10$encrypted_password', 'B', 1, '/1/3/', 1);

-- Nivel C (Supervisores)
INSERT INTO usuarios (nombre, email, password, rol, superior_id, hierarchy_path, nivel_jerarquico) VALUES
('Supervisor Ana Martínez', 'ana@empresa.com', '$2a$10$encrypted_password', 'C', 2, '/1/2/4/', 2),
('Supervisor Luis Rodríguez', 'luis@empresa.com', '$2a$10$encrypted_password', 'C', 2, '/1/2/5/', 2),
('Supervisor Elena Torres', 'elena@empresa.com', '$2a$10$encrypted_password', 'C', 3, '/1/3/6/', 2);

-- Nivel D (Empleados)
INSERT INTO usuarios (nombre, email, password, rol, superior_id, hierarchy_path, nivel_jerarquico) VALUES
('Empleado Pedro Sánchez', 'pedro@empresa.com', '$2a$10$encrypted_password', 'D', 4, '/1/2/4/7/', 3),
('Empleado Laura Gómez', 'laura@empresa.com', '$2a$10$encrypted_password', 'D', 4, '/1/2/4/8/', 3),
('Empleado Miguel Fernández', 'miguel@empresa.com', '$2a$10$encrypted_password', 'D', 5, '/1/2/5/9/', 3),
('Empleado Carmen Ruiz', 'carmen@empresa.com', '$2a$10$encrypted_password', 'D', 6, '/1/3/6/10/', 3);

-- Tareas de ejemplo
INSERT INTO tareas (titulo, descripcion, asignado_a_id, estado, fecha_creacion, fecha_limite, es_critica) VALUES
('Completar informe mensual', 'Elaborar y enviar el informe de ventas de enero', 7, 'PENDIENTE', NOW(), NOW() + INTERVAL '2 days', false),
('Revisar presupuesto', 'Analizar el presupuesto del proyecto X', 8, 'EN_PROGRESO', NOW() - INTERVAL '1 day', NOW() + INTERVAL '1 day', true),
('Actualizar sistema', 'Implementar las nuevas funcionalidades del sistema', 9, 'PENDIENTE', NOW(), NOW() - INTERVAL '1 hour', true);
*/