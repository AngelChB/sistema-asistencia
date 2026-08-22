USE [master]
GO

IF DB_ID(N'asistencia_laboral_produccion') IS NULL
BEGIN
EXEC(N'CREATE DATABASE [asistencia_laboral_produccion]')
END
GO

USE [asistencia_laboral_produccion]
GO

SET ANSI_NULLS ON
GO

SET QUOTED_IDENTIFIER ON
GO

/* =========================================================
   TABLA: AREAS
   ========================================================= */

CREATE TABLE [dbo].[areas]
(
    [id_area] BIGINT IDENTITY(1,1) NOT NULL,
    [activo] BIT NOT NULL,
    [descripcion] VARCHAR(250) NULL,
    [nombre] VARCHAR(100) NOT NULL,

    CONSTRAINT [PK_areas]
    PRIMARY KEY CLUSTERED ([id_area] ASC),

    CONSTRAINT [UQ_areas_nombre]
    UNIQUE ([nombre])
    )
    GO

/* =========================================================
   TABLA: HORARIOS
   ========================================================= */

CREATE TABLE [dbo].[horarios]
(
    [id_horario] BIGINT IDENTITY(1,1) NOT NULL,
    [activo] BIT NOT NULL,
    [hora_entrada] TIME(7) NOT NULL,
    [hora_salida] TIME(7) NOT NULL,
    [nombre] VARCHAR(100) NOT NULL,
    [tolerancia_minutos] INT NOT NULL,

    CONSTRAINT [PK_horarios]
    PRIMARY KEY CLUSTERED ([id_horario] ASC),

    CONSTRAINT [UQ_horarios_nombre]
    UNIQUE ([nombre]),

    CONSTRAINT [CK_horarios_tolerancia]
    CHECK
(
    [tolerancia_minutos] >= 0
     AND [tolerancia_minutos] <= 120
         ),

    CONSTRAINT [CK_horarios_horas]
    CHECK
(
    [hora_salida] > [hora_entrada]
                    )
    )
    GO

/* =========================================================
   TABLA: USUARIOS
   ========================================================= */

CREATE TABLE [dbo].[usuarios]
(
    [id_usuario] BIGINT IDENTITY(1,1) NOT NULL,
    [activo] BIT NOT NULL,
    [contrasena] VARCHAR(255) NOT NULL,
    [nombre_usuario] VARCHAR(50) NOT NULL,
    [rol] VARCHAR(30) NOT NULL,

    CONSTRAINT [PK_usuarios]
    PRIMARY KEY CLUSTERED ([id_usuario] ASC),

    CONSTRAINT [UQ_usuarios_nombre_usuario]
    UNIQUE ([nombre_usuario])
    )
    GO

/* =========================================================
   TABLA: EMPLEADOS
   ========================================================= */

CREATE TABLE [dbo].[empleados]
(
    [id_empleado] BIGINT IDENTITY(1,1) NOT NULL,
    [activo] BIT NOT NULL,
    [apellidos] VARCHAR(100) NOT NULL,
    [correo] VARCHAR(150) NOT NULL,
    [dni] VARCHAR(8) NOT NULL,
    [fecha_ingreso] DATE NOT NULL,
    [nombres] VARCHAR(100) NOT NULL,
    [telefono] VARCHAR(20) NULL,
    [id_area] BIGINT NOT NULL,
    [id_horario] BIGINT NOT NULL,

    CONSTRAINT [PK_empleados]
    PRIMARY KEY CLUSTERED ([id_empleado] ASC),

    CONSTRAINT [UQ_empleados_dni]
    UNIQUE ([dni]),

    CONSTRAINT [UQ_empleados_correo]
    UNIQUE ([correo]),

    CONSTRAINT [CK_empleados_dni]
    CHECK
(
    LEN([dni]) = 8
    AND [dni] NOT LIKE '%[^0-9]%'
    )
    )
    GO

/* =========================================================
   TABLA: ASISTENCIAS
   ========================================================= */

CREATE TABLE [dbo].[asistencias]
(
    [id_asistencia] BIGINT IDENTITY(1,1) NOT NULL,
    [estado] VARCHAR(20) NOT NULL,
    [fecha] DATE NOT NULL,
    [hora_entrada] TIME(7) NULL,
    [hora_salida] TIME(7) NULL,
    [observacion] VARCHAR(250) NULL,
    [id_empleado] BIGINT NOT NULL,

    CONSTRAINT [PK_asistencias]
    PRIMARY KEY CLUSTERED ([id_asistencia] ASC),

    CONSTRAINT [UQ_asistencias_empleado_fecha]
    UNIQUE ([id_empleado], [fecha]),

    CONSTRAINT [CK_asistencias_estado]
    CHECK
(
    [estado] IN
(
     'PRESENTE',
     'TARDANZA',
     'FALTA',
     'JUSTIFICADO'
)
    ),

    CONSTRAINT [CK_asistencias_horas]
    CHECK
(
    (
    [estado] IN ('FALTA', 'JUSTIFICADO')
    AND [hora_entrada] IS NULL
    AND [hora_salida] IS NULL
    )
    OR
(
    [estado] IN ('PRESENTE', 'TARDANZA')
    AND [hora_entrada] IS NOT NULL
    AND
(
    [hora_salida] IS NULL
     OR [hora_salida] > [hora_entrada]
                        )
    )
    )
    )
    GO

/* =========================================================
   TABLA: AUDITORIAS
   ========================================================= */

CREATE TABLE [dbo].[auditorias]
(
    [id_auditoria] BIGINT IDENTITY(1,1) NOT NULL,
    [accion] VARCHAR(80) NOT NULL,
    [detalle] VARCHAR(255) NOT NULL,
    [fecha_hora] DATETIME2(7) NOT NULL,
    [nombre_usuario] VARCHAR(50) NOT NULL,

    CONSTRAINT [PK_auditorias]
    PRIMARY KEY CLUSTERED ([id_auditoria] ASC)
    )
    GO

/* =========================================================
   CLAVES FORANEAS
   ========================================================= */

ALTER TABLE [dbo].[empleados]
    WITH CHECK ADD CONSTRAINT [FK_empleados_areas]
    FOREIGN KEY ([id_area])
    REFERENCES [dbo].[areas] ([id_area])
    GO

ALTER TABLE [dbo].[empleados]
    CHECK CONSTRAINT [FK_empleados_areas]
    GO

ALTER TABLE [dbo].[empleados]
    WITH CHECK ADD CONSTRAINT [FK_empleados_horarios]
    FOREIGN KEY ([id_horario])
    REFERENCES [dbo].[horarios] ([id_horario])
    GO

ALTER TABLE [dbo].[empleados]
    CHECK CONSTRAINT [FK_empleados_horarios]
    GO

ALTER TABLE [dbo].[asistencias]
    WITH CHECK ADD CONSTRAINT [FK_asistencias_empleados]
    FOREIGN KEY ([id_empleado])
    REFERENCES [dbo].[empleados] ([id_empleado])
    GO

ALTER TABLE [dbo].[asistencias]
    CHECK CONSTRAINT [FK_asistencias_empleados]
    GO

/* =========================================================
   INDICES
   ========================================================= */

CREATE INDEX [IX_empleados_id_area]
    ON [dbo].[empleados] ([id_area])
    GO

CREATE INDEX [IX_empleados_id_horario]
    ON [dbo].[empleados] ([id_horario])
    GO

CREATE INDEX [IX_asistencias_fecha]
    ON [dbo].[asistencias] ([fecha])
    GO

CREATE INDEX [IX_asistencias_estado]
    ON [dbo].[asistencias] ([estado])
    GO

CREATE INDEX [IX_auditorias_fecha_hora]
    ON [dbo].[auditorias] ([fecha_hora])
    GO

    PRINT 'La estructura de asistencia_laboral fue creada correctamente.'
    GO