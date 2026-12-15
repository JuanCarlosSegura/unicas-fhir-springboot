package es.sanidad.unicas.patient;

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

    private StubPatientSearchService patientSearchService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        patientSearchService = new StubPatientSearchService();
        mockMvc = MockMvcBuilders.standaloneSetup(
                new PatientController(patientSearchService, new ObjectMapper())).build();
    }

    @Test
    void rejectsSearchWithoutCriteria() throws Exception {
        mockMvc.perform(post("/patients/search"))
                .andExpect(status().isOk())
                .andExpect(view().name("index"))
                .andExpect(model().attributeHasErrors("searchForm"));

        assertThat(patientSearchService.called).isFalse();
    }

    @Test
    void searchesByIdentifierAndShowsFhirResponse() throws Exception {
        patientSearchService.response = JsonNodeFactory.instance.objectNode().put("resourceType", "Bundle");

        mockMvc.perform(post("/patients/search").param("identifier", "12345"))
                .andExpect(status().isOk())
                .andExpect(view().name("index"))
                .andExpect(model().attribute("result",
                        org.hamcrest.Matchers.containsString("\"resourceType\" : \"Bundle\"")));

        assertThat(patientSearchService.called).isTrue();
        assertThat(patientSearchService.searchedIdentifier).isEqualTo("12345");
    }

    private static class StubPatientSearchService extends PatientSearchService {
        private boolean called;
        private String searchedIdentifier;
        private JsonNode response;

        private StubPatientSearchService() {
            super(null);
        }

        @Override
        public JsonNode search(String name, String identifier) {
            called = true;
            searchedIdentifier = identifier;
            return response;
        }
    }
}
