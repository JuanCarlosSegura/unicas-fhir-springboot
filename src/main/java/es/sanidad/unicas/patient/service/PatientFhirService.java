package es.sanidad.unicas.patient.service;

import es.sanidad.unicas.patient.dto.DiagnosisForm;
import es.sanidad.unicas.patient.dto.PatientCreateForm;
import es.sanidad.unicas.patient.dto.PatientUpdateForm;
import es.sanidad.unicas.patient.exception.FhirApiException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.databind.node.TextNode;
import java.util.function.Supplier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

@Service
public class PatientFhirService {

    private static final MediaType FHIR_JSON = MediaType.parseMediaType("application/fhir+json");
    private final RestClient unicasRestClient;
    private final ObjectMapper objectMapper;
    private final boolean writesEnabled;

    public PatientFhirService(
            RestClient unicasRestClient,
            ObjectMapper objectMapper,
            @Value("${unicas.fhir.writes-enabled:false}") boolean writesEnabled) {
        this.unicasRestClient = unicasRestClient;
        this.objectMapper = objectMapper;
        this.writesEnabled = writesEnabled;
    }

    public JsonNode search(String name, String identifier) {
        ResponseEntity<JsonNode> response = exchange(() -> unicasRestClient.get()
                .uri(uriBuilder -> {
                    var builder = uriBuilder.path("/Patient");
                    if (StringUtils.hasText(name)) {
                        builder.queryParam("name", name.trim());
                    }
                    if (StringUtils.hasText(identifier)) {
                        builder.queryParam("identifier", identifier.trim());
                    }
                    return builder.build();
                })
                .retrieve()
                .toEntity(JsonNode.class));
        if (response.getBody() == null) {
            throw new FhirApiException("La API UNICAS devolvió una respuesta vacía.");
        }
        return response.getBody();
    }

    public boolean isWritesEnabled() {
        return writesEnabled;
    }

    public JsonNode createPatient(PatientCreateForm form) {
        requireWritesEnabled();
        ObjectNode patient = objectMapper.createObjectNode().put("resourceType", "Patient");
        patient.putArray("name").add(createName(form.getGivenName(), form.getFamilyName()));
        if (StringUtils.hasText(form.getIdentifier())) {
            ObjectNode identifier = patient.putArray("identifier").addObject()
                    .put("value", form.getIdentifier().trim());
            if (StringUtils.hasText(form.getIdentifierSystem())) {
                identifier.put("system", form.getIdentifierSystem().trim());
            }
        }
        if (form.getBirthDate() != null) {
            patient.put("birthDate", form.getBirthDate().toString());
        }
        if (StringUtils.hasText(form.getGender())) {
            patient.put("gender", form.getGender());
        }

        ResponseEntity<JsonNode> response = exchange(() -> unicasRestClient.post()
                .uri("/Patient")
                .contentType(FHIR_JSON)
                .body(patient)
                .retrieve()
                .toEntity(JsonNode.class));
        return responseOrStatus(response, "la creación del paciente");
    }

    public JsonNode updatePatient(PatientUpdateForm form) {
        requireWritesEnabled();
        String id = form.getId().trim();
        ResponseEntity<JsonNode> readResponse = exchange(() -> unicasRestClient.get()
                .uri("/Patient/{id}", id)
                .retrieve()
                .toEntity(JsonNode.class));
        JsonNode current = readResponse.getBody();
        if (!(current instanceof ObjectNode existing)
                || !"Patient".equals(current.path("resourceType").asText())) {
            throw new FhirApiException("UNICAS no devolvió un recurso Patient válido para ese identificador.");
        }

        ObjectNode patient = existing.deepCopy();
        updateName(patient, form);
        if (form.getBirthDate() != null) {
            patient.put("birthDate", form.getBirthDate().toString());
        }
        if (StringUtils.hasText(form.getGender())) {
            patient.put("gender", form.getGender());
        }

        ResponseEntity<JsonNode> response = exchange(() -> unicasRestClient.put()
                .uri("/Patient/{id}", id)
                .contentType(FHIR_JSON)
                .body(patient)
                .retrieve()
                .toEntity(JsonNode.class));
        return responseOrStatus(response, "la actualización del paciente");
    }

    public JsonNode addDiagnosis(DiagnosisForm form) {
        requireWritesEnabled();
        ObjectNode condition = objectMapper.createObjectNode().put("resourceType", "Condition");
        condition.putObject("subject").put("reference", "Patient/" + form.getPatientId().trim());
        ObjectNode code = condition.putObject("code").put("text", form.getDisplay().trim());
        code.putArray("coding").addObject()
                .put("system", form.getCodeSystem().trim())
                .put("code", form.getCode().trim())
                .put("display", form.getDisplay().trim());
        if (form.getOnsetDate() != null) {
            condition.put("onsetDateTime", form.getOnsetDate().toString());
        }

        ResponseEntity<JsonNode> response = exchange(() -> unicasRestClient.post()
                .uri("/Condition")
                .contentType(FHIR_JSON)
                .body(condition)
                .retrieve()
                .toEntity(JsonNode.class));
        return responseOrStatus(response, "la creación del diagnóstico");
    }

    private ObjectNode createName(String givenName, String familyName) {
        ObjectNode name = objectMapper.createObjectNode()
                .put("use", "official")
                .put("family", familyName.trim())
                .put("text", givenName.trim() + " " + familyName.trim());
        name.putArray("given").add(givenName.trim());
        return name;
    }

    private void updateName(ObjectNode patient, PatientUpdateForm form) {
        ArrayNode names = patient.withArray("name");
        ObjectNode name = null;
        for (JsonNode candidate : names) {
            if (candidate instanceof ObjectNode candidateName
                    && "official".equals(candidate.path("use").asText())) {
                name = candidateName;
                break;
            }
        }
        if (name == null) {
            for (JsonNode candidate : names) {
                if (candidate instanceof ObjectNode candidateName) {
                    name = candidateName;
                    break;
                }
            }
        }
        if (name == null) {
            name = names.addObject().put("use", "official");
        }

        if (StringUtils.hasText(form.getGivenName())) {
            ArrayNode givenNames = name.withArray("given");
            if (givenNames.isEmpty()) {
                givenNames.add(form.getGivenName().trim());
            } else {
                givenNames.set(0, TextNode.valueOf(form.getGivenName().trim()));
            }
        }
        if (StringUtils.hasText(form.getFamilyName())) {
            name.put("family", form.getFamilyName().trim());
        }
        String given = name.path("given").isArray() && !name.path("given").isEmpty()
                ? name.path("given").get(0).asText() : "";
        String family = name.path("family").asText("");
        String display = (given + " " + family).trim();
        if (!display.isEmpty()) {
            name.put("text", display);
        }
    }

    private JsonNode responseOrStatus(ResponseEntity<JsonNode> response, String action) {
        if (response.getBody() != null) {
            return response.getBody();
        }
        return objectMapper.createObjectNode()
                .put("status", response.getStatusCode().value())
                .put("message", "UNICAS confirmó " + action + " sin contenido de respuesta.");
    }

    private ResponseEntity<JsonNode> exchange(Supplier<ResponseEntity<JsonNode>> request) {
        try {
            return request.get();
        } catch (RestClientResponseException exception) {
            throw new FhirApiException("La API UNICAS respondió con el estado HTTP "
                    + exception.getStatusCode().value() + ".");
        } catch (ResourceAccessException exception) {
            throw new FhirApiException("No se pudo conectar con UNICAS. Comprueba la URL y la conectividad.");
        }
    }

    private void requireWritesEnabled() {
        if (!writesEnabled) {
            throw new FhirApiException(
                    "Las operaciones de escritura están desactivadas. Configura UNICAS_WRITES_ENABLED=true "
                            + "solo cuando el entorno esté protegido y autorizado.");
        }
    }
}
