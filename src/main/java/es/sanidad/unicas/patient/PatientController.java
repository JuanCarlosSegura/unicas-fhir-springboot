package es.sanidad.unicas.patient;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

@Controller
public class PatientController {

    private final PatientSearchService patientSearchService;
    private final ObjectMapper objectMapper;

    public PatientController(PatientSearchService patientSearchService, ObjectMapper objectMapper) {
        this.patientSearchService = patientSearchService;
        this.objectMapper = objectMapper;
    }

    @GetMapping("/")
    public String index(Model model) {
        model.addAttribute("searchForm", new PatientSearchForm());
        return "index";
    }

    @PostMapping("/patients/search")
    public String search(
            @Valid @ModelAttribute("searchForm") PatientSearchForm form,
            BindingResult bindingResult,
            Model model) {
        if (!StringUtils.hasText(form.getName()) && !StringUtils.hasText(form.getIdentifier())) {
            bindingResult.reject("search.required", "Introduce un nombre o un identificador para buscar.");
        }
        if (bindingResult.hasErrors()) {
            return "index";
        }

        try {
            var result = patientSearchService.search(form.getName(), form.getIdentifier());
            model.addAttribute("result", objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(result));
        } catch (FhirApiException exception) {
            model.addAttribute("error", exception.getMessage());
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("No se pudo preparar la respuesta FHIR para mostrarla.", exception);
        }
        return "index";
    }
}
