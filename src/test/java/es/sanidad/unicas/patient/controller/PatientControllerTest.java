package es.sanidad.unicas.patient.controller;

import es.sanidad.unicas.patient.activity.ActivityLogEntry;
import es.sanidad.unicas.patient.activity.ActivityLogService;
import es.sanidad.unicas.patient.dto.DiagnosisForm;
import es.sanidad.unicas.patient.dto.PatientCreateForm;
import es.sanidad.unicas.patient.dto.PatientUpdateForm;
import es.sanidad.unicas.patient.exception.FhirApiException;
import es.sanidad.unicas.patient.service.PatientFhirService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

class PatientControllerTest {

    private StubPatientFhirService patientFhirService;
    private ActivityLogService activityLogService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        patientFhirService = new StubPatientFhirService();
        activityLogService = new ActivityLogService();
        mockMvc = MockMvcBuilders.standaloneSetup(
                new PatientController(patientFhirService, activityLogService, new ObjectMapper())).build();
    }

    @Test
    void rejectsSearchWithoutCriteria() throws Exception {
        mockMvc.perform(post("/patients/search"))
                .andExpect(status().isOk())
                .andExpect(view().name("index"))
                .andExpect(model().attributeHasErrors("searchForm"));

        assertThat(patientFhirService.called).isFalse();
    }

    @Test
    void searchesByIdentifierAndShowsFhirResponse() throws Exception {
        patientFhirService.response = JsonNodeFactory.instance.objectNode().put("resourceType", "Bundle");

        mockMvc.perform(post("/patients/search").param("identifier", "12345"))
                .andExpect(status().isOk())
                .andExpect(view().name("index"))
                .andExpect(model().attribute("result",
                        org.hamcrest.Matchers.containsString("\"resourceType\" : \"Bundle\"")));

        assertThat(patientFhirService.called).isTrue();
        assertThat(patientFhirService.searchedIdentifier).isEqualTo("12345");
        assertThat(activityLogService.getRecentEntries())
                .anySatisfy(entry -> assertThat(entry.action()).isEqualTo("Búsqueda de pacientes"));
    }

    @Test
    void createsPatientFromForm() throws Exception {
        patientFhirService.response = JsonNodeFactory.instance.objectNode().put("resourceType", "Patient");

        mockMvc.perform(post("/patients/create")
                        .param("givenName", "Ana")
                        .param("familyName", "Pérez"))
                .andExpect(status().isOk())
                .andExpect(view().name("index"))
                .andExpect(model().attributeExists("result"));

        assertThat(patientFhirService.createdPatient.getGivenName()).isEqualTo("Ana");
        assertThat(patientFhirService.createdPatient.getFamilyName()).isEqualTo("Pérez");
    }

    @Test
    void addsDiagnosisFromForm() throws Exception {
        patientFhirService.response = JsonNodeFactory.instance.objectNode().put("resourceType", "Condition");

        mockMvc.perform(post("/patients/diagnoses")
                        .param("patientId", "patient-123")
                        .param("codeSystem", "http://snomed.info/sct")
                        .param("code", "44054006")
                        .param("display", "Diabetes mellitus type 2"))
                .andExpect(status().isOk())
                .andExpect(view().name("index"))
                .andExpect(model().attributeExists("result"));

        assertThat(patientFhirService.addedDiagnosis.getPatientId()).isEqualTo("patient-123");
        assertThat(patientFhirService.addedDiagnosis.getCode()).isEqualTo("44054006");
    }

    @Test
    void updatesPatientFromForm() throws Exception {
        patientFhirService.response = JsonNodeFactory.instance.objectNode().put("resourceType", "Patient");

        mockMvc.perform(post("/patients/update")
                        .param("id", "patient-123")
                        .param("givenName", "Lucía"))
                .andExpect(status().isOk())
                .andExpect(view().name("index"))
                .andExpect(model().attributeExists("result"));

        assertThat(patientFhirService.updatedPatient.getId()).isEqualTo("patient-123");
        assertThat(patientFhirService.updatedPatient.getGivenName()).isEqualTo("Lucía");
    }

    @Test
    void showsActivityTabAndRecordsValidationErrors() throws Exception {
        mockMvc.perform(post("/patients/search"))
                .andExpect(status().isOk())
                .andExpect(view().name("index"))
                .andExpect(model().attribute("activeTab", "patients"))
                .andExpect(model().attributeExists("activityLogs"))
                .andExpect(model().attribute("activityLogCount", 1));

        assertThat(activityLogService.getRecentEntries().get(0).severity()).isEqualTo("Aviso");
        assertThat(activityLogService.getRecentEntries().get(0).message())
                .isEqualTo("Solicitud rechazada por validación.");
    }

    @Test
    void opensActivityTab() throws Exception {
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/logs"))
                .andExpect(status().isOk())
                .andExpect(view().name("index"))
                .andExpect(model().attribute("activeTab", "activity"));
    }

    @Test
    void recordsFhirApiErrorsWithoutLoggingSearchCriteria() throws Exception {
        patientFhirService.failure = new FhirApiException("La API UNICAS respondió con el estado HTTP 503.");

        mockMvc.perform(post("/patients/search").param("name", "Nombre privado"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("error",
                        "La API UNICAS respondió con el estado HTTP 503."));

        ActivityLogEntry entry = activityLogService.getRecentEntries().get(0);
        assertThat(entry.severity()).isEqualTo("Error");
        assertThat(entry.message()).contains("503").doesNotContain("Nombre privado");
    }

    private static class StubPatientFhirService extends PatientFhirService {
        private boolean called;
        private String searchedIdentifier;
        private JsonNode response;
        private FhirApiException failure;
        private PatientCreateForm createdPatient;
        private PatientUpdateForm updatedPatient;
        private DiagnosisForm addedDiagnosis;

        private StubPatientFhirService() {
            super(null, new ObjectMapper(), true);
        }

        @Override
        public JsonNode search(String name, String identifier) {
            called = true;
            if (failure != null) {
                throw failure;
            }
            searchedIdentifier = identifier;
            return response;
        }

        @Override
        public JsonNode createPatient(PatientCreateForm form) {
            createdPatient = form;
            return response;
        }

        @Override
        public JsonNode updatePatient(PatientUpdateForm form) {
            updatedPatient = form;
            return response;
        }

        @Override
        public JsonNode addDiagnosis(DiagnosisForm form) {
            addedDiagnosis = form;
            return response;
        }
    }
}
