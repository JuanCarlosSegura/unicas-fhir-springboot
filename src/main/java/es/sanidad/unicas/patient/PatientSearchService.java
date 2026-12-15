package es.sanidad.unicas.patient;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

@Service
public class PatientSearchService {

    private final RestClient unicasRestClient;

    public PatientSearchService(RestClient unicasRestClient) {
        this.unicasRestClient = unicasRestClient;
    }

    public JsonNode search(String name, String identifier) {
        try {
            JsonNode result = unicasRestClient.get()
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
                    .body(JsonNode.class);
            if (result == null) {
                throw new FhirApiException("La API UNICAS devolvió una respuesta vacía.");
            }
            return result;
        } catch (RestClientResponseException exception) {
            throw new FhirApiException("La API UNICAS respondió con el estado HTTP "
                    + exception.getStatusCode().value() + ".");
        } catch (ResourceAccessException exception) {
            throw new FhirApiException("No se pudo conectar con UNICAS. Comprueba la URL y la conectividad.");
        }
    }
}
