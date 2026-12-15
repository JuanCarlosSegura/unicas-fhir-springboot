package es.sanidad.unicas.patient;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(PatientController.class)
@Import(ObjectMapper.class)
class PatientControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private PatientSearchService patientSearchService;

    @Test
    void rejectsSearchWithoutCriteria() throws Exception {
        mockMvc.perform(post("/patients/search"))
                .andExpect(status().isOk())
                .andExpect(view().name("index"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString(
                        "Introduce un nombre o un identificador")));

        verifyNoInteractions(patientSearchService);
    }

    @Test
    void searchesByIdentifierAndShowsFhirResponse() throws Exception {
        when(patientSearchService.search(null, "12345"))
                .thenReturn(JsonNodeFactory.instance.objectNode().put("resourceType", "Bundle"));

        mockMvc.perform(post("/patients/search").param("identifier", "12345"))
                .andExpect(status().isOk())
                .andExpect(view().name("index"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("\"resourceType\" : \"Bundle\"")));

        verify(patientSearchService).search(null, "12345");
    }
}
