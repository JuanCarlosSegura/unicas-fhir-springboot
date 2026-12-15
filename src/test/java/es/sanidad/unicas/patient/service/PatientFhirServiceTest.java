package es.sanidad.unicas.patient.service;

import es.sanidad.unicas.patient.dto.DiagnosisForm;
import es.sanidad.unicas.patient.dto.PatientCreateForm;
import es.sanidad.unicas.patient.dto.PatientUpdateForm;
import es.sanidad.unicas.patient.exception.FhirApiException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class PatientFhirServiceTest {

    @Test
    void createsPatientResource() {
        RestClient.Builder builder = RestClient.builder().baseUrl("https://unicas.test");
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo("https://unicas.test/Patient"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().contentTypeCompatibleWith(MediaType.parseMediaType("application/fhir+json")))
                .andExpect(jsonPath("$.resourceType").value("Patient"))
                .andExpect(jsonPath("$.name[0].given[0]").value("Ana"))
                .andExpect(jsonPath("$.name[0].family").value("Pérez"))
                .andExpect(jsonPath("$.identifier[0].value").value("ID-42"))
                .andRespond(withSuccess("{\"resourceType\":\"Patient\",\"id\":\"new-1\"}",
                        MediaType.parseMediaType("application/fhir+json")));

        PatientCreateForm form = new PatientCreateForm();
        form.setGivenName(" Ana ");
        form.setFamilyName("Pérez");
        form.setIdentifier("ID-42");
        PatientFhirService service = new PatientFhirService(builder.build(), new ObjectMapper(), true);

        assertThat(service.createPatient(form).path("id").asText()).isEqualTo("new-1");
        server.verify();
    }

    @Test
    void updatesExistingPatientWithoutDroppingOtherFields() {
        RestClient.Builder builder = RestClient.builder().baseUrl("https://unicas.test");
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo("https://unicas.test/Patient/patient-1"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("""
                        {
                          "resourceType": "Patient",
                          "id": "patient-1",
                          "active": true,
                          "identifier": [{"value": "ID-42"}],
                          "name": [{"use": "official", "given": ["Ana"], "family": "Pérez"}]
                        }
                        """, MediaType.parseMediaType("application/fhir+json")));
        server.expect(requestTo("https://unicas.test/Patient/patient-1"))
                .andExpect(method(HttpMethod.PUT))
                .andExpect(jsonPath("$.identifier[0].value").value("ID-42"))
                .andExpect(jsonPath("$.active").value(true))
                .andExpect(jsonPath("$.name[0].given[0]").value("Ana"))
                .andExpect(jsonPath("$.name[0].family").value("López"))
                .andRespond(withSuccess("{\"resourceType\":\"Patient\",\"id\":\"patient-1\"}",
                        MediaType.parseMediaType("application/fhir+json")));

        PatientUpdateForm form = new PatientUpdateForm();
        form.setId("patient-1");
        form.setFamilyName("López");
        PatientFhirService service = new PatientFhirService(builder.build(), new ObjectMapper(), true);

        assertThat(service.updatePatient(form).path("id").asText()).isEqualTo("patient-1");
        server.verify();
    }

    @Test
    void createsConditionLinkedToPatient() {
        RestClient.Builder builder = RestClient.builder().baseUrl("https://unicas.test");
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo("https://unicas.test/Condition"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(jsonPath("$.resourceType").value("Condition"))
                .andExpect(jsonPath("$.subject.reference").value("Patient/patient-1"))
                .andExpect(jsonPath("$.code.coding[0].system").value("http://snomed.info/sct"))
                .andExpect(jsonPath("$.code.coding[0].code").value("44054006"))
                .andRespond(withSuccess("{\"resourceType\":\"Condition\",\"id\":\"condition-1\"}",
                        MediaType.parseMediaType("application/fhir+json")));

        DiagnosisForm form = new DiagnosisForm();
        form.setPatientId("patient-1");
        form.setCode("44054006");
        form.setDisplay("Diabetes mellitus type 2");
        PatientFhirService service = new PatientFhirService(builder.build(), new ObjectMapper(), true);

        assertThat(service.addDiagnosis(form).path("id").asText()).isEqualTo("condition-1");
        server.verify();
    }

    @Test
    void refusesWritesUntilExplicitlyEnabled() {
        PatientFhirService service = new PatientFhirService(null, new ObjectMapper(), false);

        assertThatThrownBy(() -> service.createPatient(new PatientCreateForm()))
                .isInstanceOf(FhirApiException.class)
                .hasMessageContaining("UNICAS_WRITES_ENABLED=true");
    }
}
