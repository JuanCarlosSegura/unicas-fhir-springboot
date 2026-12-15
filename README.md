# unicas-fhir-springboot

Aplicación web Java con Spring Boot para consultar y gestionar recursos FHIR en UNICAS. Incluye búsqueda de pacientes, creación y modificación de recursos `Patient`, y creación de diagnósticos como recursos `Condition` vinculados a un paciente. No persiste los recursos FHIR ni los datos de pacientes.

## Requisitos

- Java 21
- Maven 3.9 o posterior
- Acceso de red al endpoint FHIR habilitado para tu organización

## Ejecutar

Configura la URL base FHIR y, si el administrador de UNICAS lo requiere, un token Bearer. No guardes credenciales en el código ni en el repositorio.

```bash
export UNICAS_BASE_URL="https://unicas-fhir.sanidad.gob.es"
export UNICAS_BEARER_TOKEN="<token-facilitado-por-tu-administrador>" # opcional
export UNICAS_WRITES_ENABLED="true" # opcional; habilita POST/PUT
mvn spring-boot:run
```

Abre <http://localhost:8080>. `UNICAS_BASE_URL` debe ser la URL base FHIR autorizada para tu entorno; la aplicación añade `/Patient` o `/Condition`. La dirección publicada en este repositorio no pudo verificarse desde el entorno de desarrollo, por lo que puede ser necesario configurar la URL exacta del servidor y su autenticación según la documentación de UNICAS.

## Operaciones disponibles

- **Buscar pacientes:** `GET /Patient` filtrando por nombre y/o identificador.
- **Crear paciente:** `POST /Patient` con nombre, apellidos y datos opcionales.
- **Modificar paciente:** obtiene `GET /Patient/{id}`, cambia solo los campos introducidos en el formulario y envía el recurso completo mediante `PUT /Patient/{id}`. Se conservan los demás campos FHIR existentes.
- **Añadir diagnóstico:** `POST /Condition`, vinculado al paciente con `Condition.subject`. El sistema de codificación inicial es SNOMED CT (`http://snomed.info/sct`) y se puede cambiar en el formulario.

## Estructura del código

El código de pacientes está organizado por responsabilidad dentro de `patient`: `controller` gestiona las rutas web, `dto` contiene los formularios, `service` coordina las operaciones FHIR, `activity` mantiene el registro de actividad y `exception` define errores de integración. La configuración transversal del cliente FHIR permanece en `config`.

Las escrituras están **desactivadas por defecto**. Para activarlas define `UNICAS_WRITES_ENABLED=true`; la cuenta/token FHIR debe tener permisos de lectura, creación y actualización apropiados. La actualización requiere lectura de `Patient/{id}` además de escritura. UNICAS puede exigir perfiles, campos o sistemas de codificación adicionales: confirma sus requisitos antes de utilizar estas operaciones con datos reales.

## Actividad y logs

La pestaña **Actividad y errores** (también disponible en `/logs`) muestra las últimas 200 operaciones, validaciones y errores. El panel no guarda datos de pacientes ni credenciales y su historial en memoria se reinicia al reiniciar la aplicación. Spring Boot escribe los logs técnicos y de actividad en `logs/unicas-fhir.log`, con rotación diaria por tamaño (10 MB por archivo, hasta 7 días y 70 MB en total); la salida también aparece en la consola.

También se puede crear un JAR ejecutable con `mvn clean package` y ejecutarlo mediante `java -jar target/unicas-fhir-springboot-0.0.1-SNAPSHOT.jar`.

## Privacidad y seguridad

Las búsquedas y escrituras contienen datos de salud. Utiliza únicamente datos y credenciales autorizados, despliega la aplicación en una red protegida con autenticación y TLS, y habilita las escrituras solo tras revisar permisos y requisitos clínicos. El token se lee desde `UNICAS_BEARER_TOKEN`; no se registra intencionadamente en logs ni se devuelve al navegador. No se almacenan resultados. Esta plantilla no sustituye los controles de acceso, auditoría y protección de datos exigidos por el entorno.
