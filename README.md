# Sistema de Asistencia Laboral

Sistema web desarrollado con Spring Boot para gestionar empleados, áreas, horarios y asistencias laborales.

## Capturas del sistema

Pantallas reales de una demostración con empleados, DNI, correos y asistencias ficticios.

### Panel de administración

![Panel general con indicadores y empleados pendientes de marcación](docs/capturas/03-panel.jpg)

| Marcación por DNI | Gestión de empleados |
| --- | --- |
| ![Marcación pública con botones separados para entrada y salida](docs/capturas/01-marcacion.jpg) | ![Listado de empleados ficticios, áreas y horarios](docs/capturas/04-empleados.jpg) |
| Registro de entrada y salida sin iniciar sesión. | Administración de los datos y la asignación laboral. |

| Historial de asistencias | Reporte mensual |
| --- | --- |
| ![Historial de asistencias con filtros y resumen por estado](docs/capturas/05-asistencias.jpg) | ![Reporte mensual y exportación CSV](docs/capturas/06-reportes.jpg) |
| Consulta paginada y totales del conjunto filtrado. | Resumen de presentes, tardanzas, faltas y justificaciones. |

<details>
<summary><strong>Ver más: acceso, áreas, horarios, administradores y auditoría</strong></summary>

### Acceso administrativo

![Inicio de sesión del administrador](docs/capturas/02-acceso.jpg)

### Áreas de trabajo

![Áreas ficticias de la organización](docs/capturas/07-areas.jpg)

### Horarios laborales

![Horarios de entrada, salida y tolerancia](docs/capturas/08-horarios.jpg)

### Administradores

![Gestión del administrador de demostración](docs/capturas/09-administradores.jpg)

### Auditoría

![Consulta y filtros del historial de acciones](docs/capturas/10-auditoria.jpg)

</details>

## Funcionalidades

- Inicio de sesión para administradores.
- Gestión de usuarios.
- Gestión de empleados.
- Gestión de áreas.
- Gestión de horarios laborales.
- Registro manual de asistencias con control de versión obligatorio al editar.
- Historial paginado de 20 registros con filtros y totales del conjunto seleccionado.
- Marcación pública mediante DNI con botones separados de entrada y salida; repetir una entrada no registra una salida.
- Clasificación automática de presente o tardanza.
- Registro de faltas y justificaciones.
- Dashboard con indicadores.
- Reporte mensual de asistencias.
- Exportación de reportes en CSV.
- Auditoría de acciones realizadas.
- Páginas de error personalizadas.

## Tecnologías utilizadas

- Java 21
- Spring Boot 4
- Spring Security
- Spring Data JPA
- Thymeleaf
- Maven
- SQL Server
- HTML, CSS y JavaScript

## Organización del código

La marcación usa `MarcacionController` para recibir las solicitudes y mostrar los resultados.
`MarcacionService` concentra sus validaciones, registro de entrada o salida y auditoría en una sola transacción.
`ResultadoMarcacion` comunica el resultado sin depender de HTTP. Los repositorios realizan el acceso a datos.
Las pruebas cubren el servicio directamente y el flujo completo mediante los controladores.

## Requisitos

Antes de ejecutar el sistema se necesita:

- Java 21 o superior.
- SQL Server activo.
- Base de datos `asistencia_laboral`.
- Usuario SQL Server con permisos sobre la base de datos.
- Puerto `8081` disponible.

Por seguridad, la aplicación escucha por defecto solo en `127.0.0.1`. Para permitir el acceso desde otros equipos
de la red define `SERVER_ADDRESS=0.0.0.0` antes de ejecutarla.

**Limitación conocida:** los horarios no admiten turnos que crucen la medianoche (la hora de salida debe ser posterior a la de entrada).

## Base de datos limpia (estructura sin datos)

Para una instalación nueva, ejecuta **`database/asistencia_laboral.sql`** en SQL Server Management Studio (SSMS).
Crea la base `asistencia_laboral` con todas las tablas y restricciones, sin ningún dato.
Al iniciar la aplicación por primera vez se crea el administrador con las variables de entorno
`ADMIN_USER` y `ADMIN_PASSWORD` (ver *Variables de entorno*).

## Base de datos de demostración

Ejecuta **`database/instalacion_demo.sql`** completo en SQL Server Management Studio (SSMS),
con una cuenta que pueda crear bases de datos. El script crea **`asistencia_laboral_demo`**
y se detiene si ya existe. No borra ni modifica la base `asistencia_laboral`.

Incluye un administrador (`admin` / `admin123`, con contraseña BCrypt), tres áreas,
dos horarios y ocho empleados ficticios con DNI `00000001` a `00000008` y correos `example.invalid`.
Genera 80 asistencias en los días de lunes a viernes de las dos semanas anteriores,
con presentes, tardanzas, faltas y justificaciones. El día de instalación queda libre
para probar la marcación. La auditoría comienza vacía.

Para conectar la aplicación a esa base, usa un usuario de SQL Server con acceso a ella y ejecuta:

```powershell
$env:DB_NAME = "asistencia_laboral_demo"
.\mvnw.cmd spring-boot:run
```

`admin` es el usuario de la **aplicación web**; no es el usuario de conexión a SQL Server.
No hace falta configurar `ADMIN_USER` ni `ADMIN_PASSWORD` para esta demo.

> **Aviso:** `admin` / `admin123` es una cuenta pública solo para la demostración.
> No la uses en un entorno real: instala la base limpia y define tu propio administrador.

Si reutilizas el login SQL Server `asistencia_app`, un administrador puede darle acceso
únicamente a la base demo con estas instrucciones, después de instalarla:

```sql
USE [asistencia_laboral_demo];
IF USER_ID(N'asistencia_app') IS NULL
    CREATE USER [asistencia_app] FOR LOGIN [asistencia_app];
ALTER ROLE db_datareader ADD MEMBER [asistencia_app];
ALTER ROLE db_datawriter ADD MEMBER [asistencia_app];
```

Los datos de demostración permiten compartir el proyecto sin incluir empleados o auditorías reales.

## Variables de entorno

El sistema utiliza variables de entorno para proteger las credenciales.

En PowerShell:

```powershell
$env:DB_USER = "asistencia_app"

$claveBD = Read-Host "Contraseña de SQL Server" -AsSecureString
$env:DB_PASSWORD = [System.Net.NetworkCredential]::new("", $claveBD).Password

$env:ADMIN_USER = "admin"

$claveAdmin = Read-Host "Contraseña inicial del administrador" -AsSecureString
$env:ADMIN_PASSWORD = [System.Net.NetworkCredential]::new("", $claveAdmin).Password
```

Después de crear un administrador activo, `ADMIN_USER` y `ADMIN_PASSWORD` son opcionales.
Las contraseñas admiten un mínimo de 8 caracteres y un máximo de 72 bytes UTF-8.
La zona horaria de negocio se configura mediante `app.time-zone` y usa `America/Lima` por defecto.

## Actualizar una instalación existente

1. Detén la aplicación antes de actualizar el esquema.
2. Abre en SSMS `database/migraciones/2026-11-18_integridad_asistencias.sql` y ejecútalo.
3. El script selecciona `asistencia_laboral`. Si usas otra base, ajusta su instrucción `USE`.
4. Arranca la aplicación con Java 21.

La migración añade versiones de registro, amplía el detalle de auditoría y conserva la asignación de cada asistencia.
Los registros anteriores se inicializan con el área y horario disponibles al migrar. Las asignaciones antiguas que nunca se almacenaron requieren revisión manual si fueron diferentes.
Las sesiones abiertas antes de la actualización deben iniciar sesión nuevamente.

## Ejecutar

```powershell
$env:JAVA_HOME = 'C:\Program Files\Java\jdk-21.0.12.1'
.\mvnw.cmd spring-boot:run
```

Abre http://localhost:8081 para la marcación por DNI de trabajadores. Los administradores pueden ingresar mediante el enlace de acceso administrativo o directamente en http://localhost:8081/panel.

Para guardar las credenciales de la conexión en una configuración local, puedes crear
`src/main/resources/application-local.properties`, excluido de Git, con `spring.datasource.username`
y `spring.datasource.password`. Activa ese perfil al ejecutar con
`.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=local"`.

## Pruebas

```powershell
.\mvnw.cmd test
```

Las 47 pruebas usan una base H2 temporal y sus propias cuentas de prueba. Cubren validaciones, sesiones, concurrencia, marcaciones repetidas, versiones de edición, paginación y reversión de la marcación cuando falla la auditoría. No requieren las credenciales de SQL Server.
