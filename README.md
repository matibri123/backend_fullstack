# ModaExpress Backend API

API REST desarrollada con **Spring Boot 4.1.3**, **Java 17**, **Spring Data JPA**, **MySQL**, **Spring Security + JWT** y **Swagger / OpenAPI 3** para la tienda online **ModaExpress** (Evaluación Parcial 3 - DSY1104).

## Requisitos previos

- Java JDK 17 o superior
- MySQL 8.x (Laragon) corriendo en `localhost:3306`
- Maven Wrapper incluido (`./mvnw` o `mvnw.cmd`)

## Configuración de la base de datos (Laragon)

Ejecuta en HeidiSQL o en la consola MySQL:

```sql
DROP DATABASE IF EXISTS modaexpress;
CREATE DATABASE modaexpress CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;