# unicas-fhir-springboot

Aplicación web Java con Spring Boot para consultar pacientes en un servidor FHIR de UNICAS. Un formulario permite buscar por nombre y/o identificador; el backend envía una búsqueda `GET /Patient` y muestra el Bundle FHIR recibido. La aplicación no persiste los datos.

## Requisitos

- Java 21
- Maven 3.9 o posterior
- Acceso de red al endpoint FHIR habilitado para tu organización

## Ejecutar

Configura la URL base FHIR y, si el administrador de UNICAS lo requiere, un token Bearer. No guardes credenciales en el código ni en el repositorio.

```bash
export UNICAS_BASE_URL="https://unicas-fhir.sanidad.gob.es"
export UNICAS_BEARER_TOKEN="<token-facilitado-por-tu-administrador>" # opcional
mvn spring-boot:run
```

Abre <http://localhost:8080>. `UNICAS_BASE_URL` debe ser la URL base FHIR autorizada para tu entorno; la aplicación añade `/Patient`. La dirección publicada en este repositorio no pudo verificarse desde el entorno de desarrollo, por lo que puede ser necesario configurar la URL exacta del servidor y su autenticación según la documentación de UNICAS.

También se puede crear un JAR ejecutable con `mvn clean package` y ejecutarlo mediante `java -jar target/unicas-fhir-springboot-0.0.1-SNAPSHOT.jar`.

## Privacidad y seguridad

Las búsquedas contienen datos de salud. Utiliza únicamente datos y credenciales autorizados, despliega la aplicación en una red protegida y configura TLS/autenticación de acceso antes de cualquier uso real. El token se lee desde `UNICAS_BEARER_TOKEN`; no se registra intencionadamente en logs ni se devuelve al navegador. No se almacenan resultados. Esta plantilla no sustituye los controles de acceso, auditoría y protección de datos exigidos por el entorno.
