# ModaExpress - Devoluciones y Reembolsos

## Descripcion
Microservicio backend independiente para gestionar devoluciones,
reembolsos, cambios de productos, inspecciones, reposiciones
e historial de operaciones.

## Tecnologias
- Java 17
- Spring Boot 4.1.3
- Spring Security y JWT HS256
- Spring Data JPA
- Hibernate
- MySQL
- Maven
- Swagger
- JUnit, Mockito y H2

## Configuracion
Puerto: 8086
Base de datos: modaexpress_devoluciones
API REST: /api/v1/devoluciones

## Base de datos
CREATE DATABASE IF NOT EXISTS modaexpress_devoluciones
CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

## Variables de entorno
- JWT_DEVOLUCIONES_SECRET: clave Base64 de al menos 32 bytes.
- DB_USERNAME: usuario MySQL.
- DB_PASSWORD: contrasena MySQL.
- SWAGGER_ENABLED: habilita Swagger.

## Generar clave JWT local
$bytes = New-Object byte[] 32
$rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
$rng.GetBytes($bytes)
$env:JWT_DEVOLUCIONES_SECRET = [Convert]::ToBase64String($bytes)
$rng.Dispose()

## Ejecucion
Configurar MySQL y las variables de entorno.
Ejecutar:

.\mvnw.cmd spring-boot:run

## Documentacion API
http://localhost:8086/swagger-ui.html

## Estado del servidor
http://localhost:8086/actuator/health

## Seguridad
- Autenticacion JWT.
- Control de acceso por roles.
- Validacion de propiedad de devoluciones.
- Control de estados y concurrencia.
- Claves de idempotencia.
- Validacion de entradas.
- Manejo centralizado de excepciones.

## Contrato JWT local
- iss: modaexpress-devoluciones
- aud: microservicio-devoluciones
- tipo: access
- sub: correo del usuario
- rol: ROLE_ADMIN o ROLE_CLIENTE

## Pruebas
33 pruebas aprobadas en ejecuciones separadas:
- 20 pruebas unitarias.
- 12 pruebas de integracion HTTP y seguridad.
- 1 prueba de flujo completo de devolucion y reembolso.

Configurar JWT_DEVOLUCIONES_SECRET y ejecutar:

.\mvnw.cmd clean test

Las pruebas utilizan H2 y servicios externos simulados.

## Estado del proyecto
- 70 archivos Java de produccion.
- 17 endpoints REST.
- 6 tablas definidas.
- Backend independiente.

La integracion real con Pedidos, Pagos, Inventario y Cambios
queda pendiente para la etapa grupal.
Los contratos externos son provisionales y requieren
confirmacion real e idempotencia.

No incluye frontend, API Gateway ni despliegue AWS.

## Proyecto academico
ModaExpress - Fullstack II - Duoc UC
