-- Eliminar la base de datos si existe (¡CUIDADO EN PRODUCCIÓN!)
DROP DATABASE IF EXISTS alertas_db;

-- Crear la base de datos
CREATE DATABASE alertas_db
    WITH
    OWNER = postgres
    ENCODING = 'UTF8'
    LC_COLLATE = 'en_US.UTF-8'
    LC_CTYPE = 'en_US.UTF-8'
    TABLESPACE = pg_default
    CONNECTION LIMIT = -1;

-- Conectar a la nueva base de datos
\c alertas_db

-- Crear extensiones útiles
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";
CREATE EXTENSION IF NOT EXISTS "pg_trgm"; -- Para búsqueda de texto

-- ==================== CREAR TABLAS ====================

-- Tabla de usuarios
CREATE TABLE usuarios (
                          id BIGSERIAL PRIMARY KEY,
                          nombre VARCHAR(255) NOT NULL,
                          email VARCHAR(255) UNIQUE NOT NULL,
                          password VARCHAR(255) NOT NULL,
                          rol VARCHAR(50) NOT NULL CHECK (rol IN ('A', 'B', 'C', 'D')),
                          superior_id BIGINT REFERENCES usuarios(id) ON DELETE SET NULL,
                          hierarchy_path VARCHAR(1000),
                          nivel_jerarquico INTEGER,
                          activo BOOLEAN DEFAULT true,
                          fecha_creacion TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                          fecha_modificacion TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Índices para usuarios
CREATE INDEX idx_usuarios_superior ON usuarios(superior_id);
CREATE INDEX idx_usuarios_hierarchy_path ON usuarios(hierarchy_path);
CREATE INDEX idx_usuarios_rol ON usuarios(rol);
CREATE INDEX idx_usuarios_email ON usuarios(email);

-- Tabla de tareas
CREATE TABLE tareas (
                        id BIGSERIAL PRIMARY KEY,
                        titulo VARCHAR(500) NOT NULL,
                        descripcion TEXT,
                        asignado_a_id BIGINT NOT NULL REFERENCES usuarios(id) ON DELETE CASCADE,
                        estado VARCHAR(50) NOT NULL CHECK (estado IN ('PENDIENTE', 'EN_PROGRESO', 'COMPLETADA', 'VENCIDA', 'ESCALADA')),
                        fecha_creacion TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                        fecha_limite TIMESTAMP NOT NULL,
                        fecha_completada TIMESTAMP,
                        es_critica BOOLEAN DEFAULT false
);

-- Índices para tareas
CREATE INDEX idx_tareas_asignado ON tareas(asignado_a_id);
CREATE INDEX idx_tareas_estado ON tareas(estado);
CREATE INDEX idx_tareas_fecha_limite ON tareas(fecha_limite);
CREATE INDEX idx_tareas_asignado_estado ON tareas(asignado_a_id, estado);

-- Tabla de alertas
CREATE TABLE alertas (
                         id BIGSERIAL PRIMARY KEY,
                         tarea_id BIGINT NOT NULL REFERENCES tareas(id) ON DELETE CASCADE,
                         destinatario_id BIGINT NOT NULL REFERENCES usuarios(id) ON DELETE CASCADE,
                         tipo VARCHAR(50) NOT NULL CHECK (tipo IN ('TAREA_ASIGNADA', 'TAREA_PROXIMA_VENCER', 'TAREA_VENCIDA', 'TAREA_ESCALADA')),
                         estado VARCHAR(50) NOT NULL CHECK (estado IN ('PENDIENTE', 'ENVIADA', 'LEIDA', 'ESCALADA')),
                         fecha_creacion TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                         fecha_enviada TIMESTAMP,
                         fecha_leida TIMESTAMP,
                         nivel_escalamiento INTEGER DEFAULT 0,
                         alerta_padre_id BIGINT REFERENCES alertas(id) ON DELETE SET NULL,
                         mensaje TEXT NOT NULL
);

-- Índices para alertas
CREATE INDEX idx_alertas_destinatario ON alertas(destinatario_id);
CREATE INDEX idx_alertas_tarea ON alertas(tarea_id);
CREATE INDEX idx_alertas_estado ON alertas(estado);
CREATE INDEX idx_alertas_destinatario_estado ON alertas(destinatario_id, estado);

-- Tabla de configuración de escalamiento
CREATE TABLE configuracion_escalamiento (
                                            id BIGSERIAL PRIMARY KEY,
                                            rol_aplicable VARCHAR(50) NOT NULL UNIQUE CHECK (rol_aplicable IN ('A', 'B', 'C', 'D')),
                                            tiempo_escalamiento_minutos INTEGER NOT NULL,
                                            tiempo_alerta_proximidad_minutos INTEGER NOT NULL,
                                            activo BOOLEAN DEFAULT true
);

-- Tabla de datos (genérica)
CREATE TABLE datos (
                       id BIGSERIAL PRIMARY KEY,
                       titulo VARCHAR(500) NOT NULL,
                       contenido TEXT,
                       tipo VARCHAR(50) NOT NULL,
                       usuario_id BIGINT NOT NULL REFERENCES usuarios(id) ON DELETE CASCADE,
                       fecha_creacion TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                       fecha_modificacion TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                       es_confidencial BOOLEAN DEFAULT false,
                       activo BOOLEAN DEFAULT true,
                       etiquetas VARCHAR(500),
                       prioridad VARCHAR(20),
                       ruta_archivo VARCHAR(1000),
                       tamano_archivo BIGINT,
                       mime_type VARCHAR(100),
                       metadatos TEXT,
                       valor DECIMAL(19,4),
                       unidad VARCHAR(50),
                       observaciones VARCHAR(2000),
                       num_visualizaciones INTEGER DEFAULT 0,
                       ultima_visualizacion TIMESTAMP
);

-- Índices para datos
CREATE INDEX idx_datos_usuario ON datos(usuario_id);
CREATE INDEX idx_datos_tipo ON datos(tipo);
CREATE INDEX idx_datos_fecha_creacion ON datos(fecha_creacion);
CREATE INDEX idx_datos_usuario_tipo ON datos(usuario_id, tipo);
