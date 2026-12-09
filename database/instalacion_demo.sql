/*
Sistema de Asistencia Laboral — instalación de demostración para SQL Server.
Ejecutar este archivo completo en SSMS; no requiere modo SQLCMD.
Base NUEVA: asistencia_laboral_demo. No modifica asistencia_laboral.
Se detiene si la base de demostración ya existe; no borra ni reemplaza datos.
Acceso a la aplicación: admin / admin123 (contraseña almacenada con BCrypt).
Todos los empleados, DNI, correos y asistencias de este archivo son ficticios.
Se requiere permiso CREATE DATABASE y permiso para crear las tablas.
*/
SET NOCOUNT ON;
IF DB_ID(N'asistencia_laboral_demo') IS NOT NULL
    THROW 51000, N'La base asistencia_laboral_demo ya existe. No se modificó. Usa una base nueva para esta instalación.', 1;

EXEC(N'CREATE DATABASE [asistencia_laboral_demo]');
EXEC(N'USE [asistencia_laboral_demo];
SET XACT_ABORT ON;
BEGIN TRY
BEGIN TRANSACTION;
SET ANSI_NULLS ON


SET QUOTED_IDENTIFIER ON


/* =========================================================
   TABLA: AREAS
   ========================================================= */

CREATE TABLE [dbo].[areas]
(
    [version] BIGINT NOT NULL CONSTRAINT [DF_areas_version] DEFAULT (0),
    [id_area] BIGINT IDENTITY(1,1) NOT NULL,
    [activo] BIT NOT NULL,
    [descripcion] VARCHAR(250) NULL,
    [nombre] VARCHAR(100) NOT NULL,

    CONSTRAINT [PK_areas]
    PRIMARY KEY CLUSTERED ([id_area] ASC),

    CONSTRAINT [UQ_areas_nombre]
    UNIQUE ([nombre])
    )


/* =========================================================
   TABLA: HORARIOS
   ========================================================= */

CREATE TABLE [dbo].[horarios]
(
    [version] BIGINT NOT NULL CONSTRAINT [DF_horarios_version] DEFAULT (0),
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


/* =========================================================
   TABLA: USUARIOS
   ========================================================= */

CREATE TABLE [dbo].[usuarios]
(
    [version] BIGINT NOT NULL CONSTRAINT [DF_usuarios_version] DEFAULT (0),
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


/* =========================================================
   TABLA: EMPLEADOS
   ========================================================= */

CREATE TABLE [dbo].[empleados]
(
    [version] BIGINT NOT NULL CONSTRAINT [DF_empleados_version] DEFAULT (0),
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
    AND [dni] NOT LIKE ''%[^0-9]%''
    )
    )


/* =========================================================
   TABLA: ASISTENCIAS
   ========================================================= */

CREATE TABLE [dbo].[asistencias]
(
    [version] BIGINT NOT NULL CONSTRAINT [DF_asistencias_version] DEFAULT (0),
    [area_registrada] VARCHAR(100) NULL,
    [horario_registrado] VARCHAR(100) NULL,
    [entrada_programada] TIME(7) NULL,
    [tolerancia_programada] INT NULL,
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
     ''PRESENTE'',
     ''TARDANZA'',
     ''FALTA'',
     ''JUSTIFICADO''
)
    ),

    CONSTRAINT [CK_asistencias_horas]
    CHECK
(
    (
    [estado] IN (''FALTA'', ''JUSTIFICADO'')
    AND [hora_entrada] IS NULL
    AND [hora_salida] IS NULL
    )
    OR
(
    [estado] IN (''PRESENTE'', ''TARDANZA'')
    AND [hora_entrada] IS NOT NULL
    AND
(
    [hora_salida] IS NULL
     OR [hora_salida] > [hora_entrada]
                        )
    )
    )
    )


/* =========================================================
   TABLA: AUDITORIAS
   ========================================================= */

CREATE TABLE [dbo].[auditorias]
(
    [id_auditoria] BIGINT IDENTITY(1,1) NOT NULL,
    [accion] VARCHAR(80) NOT NULL,
    [detalle] VARCHAR(8000) NOT NULL,
    [fecha_hora] DATETIME2(7) NOT NULL,
    [nombre_usuario] VARCHAR(50) NOT NULL,

    CONSTRAINT [PK_auditorias]
    PRIMARY KEY CLUSTERED ([id_auditoria] ASC)
    )


/* =========================================================
   CLAVES FORANEAS
   ========================================================= */

ALTER TABLE [dbo].[empleados]
    WITH CHECK ADD CONSTRAINT [FK_empleados_areas]
    FOREIGN KEY ([id_area])
    REFERENCES [dbo].[areas] ([id_area])


ALTER TABLE [dbo].[empleados]
    CHECK CONSTRAINT [FK_empleados_areas]


ALTER TABLE [dbo].[empleados]
    WITH CHECK ADD CONSTRAINT [FK_empleados_horarios]
    FOREIGN KEY ([id_horario])
    REFERENCES [dbo].[horarios] ([id_horario])


ALTER TABLE [dbo].[empleados]
    CHECK CONSTRAINT [FK_empleados_horarios]


ALTER TABLE [dbo].[asistencias]
    WITH CHECK ADD CONSTRAINT [FK_asistencias_empleados]
    FOREIGN KEY ([id_empleado])
    REFERENCES [dbo].[empleados] ([id_empleado])


ALTER TABLE [dbo].[asistencias]
    CHECK CONSTRAINT [FK_asistencias_empleados]


/* =========================================================
   INDICES
   ========================================================= */

CREATE INDEX [IX_empleados_id_area]
    ON [dbo].[empleados] ([id_area])


CREATE INDEX [IX_empleados_id_horario]
    ON [dbo].[empleados] ([id_horario])


CREATE INDEX [IX_asistencias_fecha]
    ON [dbo].[asistencias] ([fecha])


CREATE INDEX [IX_asistencias_estado]
    ON [dbo].[asistencias] ([estado])


CREATE INDEX [IX_auditorias_fecha_hora]
    ON [dbo].[auditorias] ([fecha_hora])

DECLARE @hoy DATE = CONVERT(DATE, DATEADD(HOUR, -5, SYSUTCDATETIME()));

INSERT INTO dbo.usuarios (version, activo, contrasena, nombre_usuario, rol)
VALUES (0, 1, N''{bcrypt}$2a$10$Ml5ynKbHcEhBN4gTfvVgxuX2UMFzYEEr8LkRy3nu8hPrlbdhtMS9.'', N''admin'', N''ADMIN'');

INSERT INTO dbo.areas (version, activo, descripcion, nombre) VALUES
(0,1,N''Área ficticia para la demostración'',N''Administración''),
(0,1,N''Área ficticia para la demostración'',N''Operaciones''),
(0,1,N''Área ficticia para la demostración'',N''Soporte'');

INSERT INTO dbo.horarios (version, activo, hora_entrada, hora_salida, nombre, tolerancia_minutos) VALUES
(0,1,''08:00'',''17:00'',N''Diurno'',10),
(0,1,''13:00'',''21:00'',N''Tarde'',5);

INSERT INTO dbo.empleados
    (version,activo,apellidos,correo,dni,fecha_ingreso,nombres,telefono,id_area,id_horario)
SELECT 0,1,N''Demostración'',d.correo,d.dni,DATEADD(DAY,-90,@hoy),d.nombre,NULL,d.area,d.horario
FROM (VALUES
    (''00000001'',''empleado01@example.invalid'',N''Empleado 01'',1,1),
    (''00000002'',''empleado02@example.invalid'',N''Empleado 02'',1,1),
    (''00000003'',''empleado03@example.invalid'',N''Empleado 03'',2,1),
    (''00000004'',''empleado04@example.invalid'',N''Empleado 04'',2,1),
    (''00000005'',''empleado05@example.invalid'',N''Empleado 05'',2,2),
    (''00000006'',''empleado06@example.invalid'',N''Empleado 06'',3,2),
    (''00000007'',''empleado07@example.invalid'',N''Empleado 07'',3,2),
    (''00000008'',''empleado08@example.invalid'',N''Empleado 08'',3,2)
) d(dni,correo,nombre,area,horario);

-- Diez días de lunes a viernes de las dos semanas anteriores.
-- El día actual queda libre para probar la marcación.
;WITH Fechas AS (
    SELECT DATEADD(DAY,-d.desfase,@hoy) AS fecha,d.desfase
    FROM (VALUES (1),(2),(3),(4),(5),(6),(7),(8),(9),(10),(11),(12),(13),(14)) d(desfase)
    WHERE DATEDIFF(DAY,CONVERT(DATE,''19000101'',112),DATEADD(DAY,-d.desfase,@hoy)) % 7 BETWEEN 0 AND 4
), Ejemplos AS (
    SELECT e.id_empleado,f.fecha,a.nombre AS area,h.nombre AS horario,
           h.hora_entrada,h.hora_salida,h.tolerancia_minutos,
           CASE (e.id_empleado+f.desfase) % 10
               WHEN 0 THEN ''FALTA''
               WHEN 1 THEN ''JUSTIFICADO''
               WHEN 2 THEN ''TARDANZA''
               WHEN 3 THEN ''TARDANZA''
               ELSE ''PRESENTE''
           END AS estado
    FROM dbo.empleados e CROSS JOIN Fechas f
    JOIN dbo.areas a ON a.id_area=e.id_area
    JOIN dbo.horarios h ON h.id_horario=e.id_horario
)
INSERT INTO dbo.asistencias
    (version,area_registrada,horario_registrado,entrada_programada,tolerancia_programada,
     estado,fecha,hora_entrada,hora_salida,observacion,id_empleado)
SELECT 0,area,horario,hora_entrada,tolerancia_minutos,estado,fecha,
       CASE WHEN estado IN (''FALTA'',''JUSTIFICADO'') THEN NULL
            ELSE DATEADD(MINUTE,CASE WHEN estado=''TARDANZA'' THEN tolerancia_minutos+15 ELSE 0 END,hora_entrada) END,
       CASE WHEN estado IN (''FALTA'',''JUSTIFICADO'') THEN NULL ELSE hora_salida END,
       N''Registro ficticio de demostración'',id_empleado
FROM Ejemplos;

-- La auditoría comienza vacía; la aplicación registra las operaciones nuevas.
IF (SELECT COUNT(*) FROM dbo.usuarios)<>1 OR
   (SELECT COUNT(*) FROM dbo.empleados)<>8 OR
   (SELECT COUNT(*) FROM dbo.asistencias)<>80 OR
   EXISTS (SELECT 1 FROM dbo.asistencias WHERE fecha>=@hoy)
    THROW 51001, N''Los datos de demostración no cumplen las comprobaciones de instalación.'', 1;

COMMIT TRANSACTION;
END TRY
BEGIN CATCH
    IF XACT_STATE()<>0 ROLLBACK TRANSACTION;
    THROW;
END CATCH;
');
PRINT N'Demo instalada: 1 administrador, 3 áreas, 2 horarios, 8 empleados y 80 asistencias ficticias.';
