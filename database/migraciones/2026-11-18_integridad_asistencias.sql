USE [asistencia_laboral];
GO
-- Ejecutar en la base seleccionada en SSMS, con el servidor de la aplicación detenido.
-- Las asignaciones anteriores que nunca se guardaron solo pueden inicializarse con los datos actuales.
SET XACT_ABORT ON;
GO
BEGIN TRANSACTION;
GO
IF COL_LENGTH('dbo.areas', 'version') IS NULL
    ALTER TABLE dbo.areas ADD version BIGINT NOT NULL
        CONSTRAINT DF_areas_version DEFAULT (0) WITH VALUES;
GO
IF COL_LENGTH('dbo.horarios', 'version') IS NULL
    ALTER TABLE dbo.horarios ADD version BIGINT NOT NULL
        CONSTRAINT DF_horarios_version DEFAULT (0) WITH VALUES;
GO
IF COL_LENGTH('dbo.usuarios', 'version') IS NULL
    ALTER TABLE dbo.usuarios ADD version BIGINT NOT NULL
        CONSTRAINT DF_usuarios_version DEFAULT (0) WITH VALUES;
GO
IF COL_LENGTH('dbo.empleados', 'version') IS NULL
    ALTER TABLE dbo.empleados ADD version BIGINT NOT NULL
        CONSTRAINT DF_empleados_version DEFAULT (0) WITH VALUES;
GO
IF COL_LENGTH('dbo.asistencias', 'version') IS NULL
    ALTER TABLE dbo.asistencias ADD version BIGINT NOT NULL
        CONSTRAINT DF_asistencias_version DEFAULT (0) WITH VALUES;
GO
IF COL_LENGTH('dbo.asistencias', 'area_registrada') IS NULL
    ALTER TABLE dbo.asistencias ADD area_registrada VARCHAR(100) NULL;
GO
IF COL_LENGTH('dbo.asistencias', 'horario_registrado') IS NULL
    ALTER TABLE dbo.asistencias ADD horario_registrado VARCHAR(100) NULL;
GO
IF COL_LENGTH('dbo.asistencias', 'entrada_programada') IS NULL
    ALTER TABLE dbo.asistencias ADD entrada_programada TIME(7) NULL;
GO
IF COL_LENGTH('dbo.asistencias', 'tolerancia_programada') IS NULL
    ALTER TABLE dbo.asistencias ADD tolerancia_programada INT NULL;
GO
ALTER TABLE dbo.auditorias ALTER COLUMN detalle VARCHAR(8000) NOT NULL;
GO
UPDATE asistencia
SET area_registrada = COALESCE(asistencia.area_registrada, area.nombre),
    horario_registrado = COALESCE(asistencia.horario_registrado, horario.nombre),
    entrada_programada = COALESCE(asistencia.entrada_programada, horario.hora_entrada),
    tolerancia_programada = COALESCE(asistencia.tolerancia_programada, horario.tolerancia_minutos)
FROM dbo.asistencias asistencia
JOIN dbo.empleados empleado ON empleado.id_empleado = asistencia.id_empleado
JOIN dbo.areas area ON area.id_area = empleado.id_area
JOIN dbo.horarios horario ON horario.id_horario = empleado.id_horario
WHERE asistencia.area_registrada IS NULL OR asistencia.horario_registrado IS NULL
    OR asistencia.entrada_programada IS NULL OR asistencia.tolerancia_programada IS NULL;
GO
COMMIT TRANSACTION;
GO
PRINT 'Migración de asistencia completada';
