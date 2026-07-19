# Sistema de Asistencia Laboral

Sistema web desarrollado con Spring Boot para gestionar empleados, áreas, horarios y asistencias laborales.

## Funcionalidades

- Inicio de sesión para administradores.
- Gestión de usuarios.
- Gestión de empleados.
- Gestión de áreas.
- Gestión de horarios laborales.
- Registro manual de asistencias.
- Marcación pública de entrada y salida mediante DNI.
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

## Requisitos

Antes de ejecutar el sistema se necesita:

- Java 21 o superior.
- SQL Server activo.
- Base de datos `asistencia_laboral`.
- Usuario SQL Server con permisos sobre la base de datos.
- Puerto `8081` disponible.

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