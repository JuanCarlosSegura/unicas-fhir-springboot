package es.sanidad.unicas.patient;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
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

    private final PatientFhirService patientFhirService;
    private final ObjectMapper objectMapper;

    public PatientController(PatientFhirService patientFhirService, ObjectMapper objectMapper) {
        this.patientFhirService = patientFhirService;
        this.objectMapper = objectMapper;
    }

    @GetMapping("/")
    public String index(Model model) {
        addEmptyForms(model);
        return "index";
    }

    @PostMapping("/patients/search")
    public String search(
            @Valid @ModelAttribute("searchForm") PatientSearchForm form,
            BindingResult bindingResult,
            Model model) {
        addEmptyForms(model);
        if (!StringUtils.hasText(form.getName()) && !StringUtils.hasText(form.getIdentifier())) {
            bindingResult.reject("search.required", "Introduce un nombre o un identificador para buscar.");
        }
        if (bindingResult.hasErrors()) {
            return "index";
        }

        try {
            setResult(model, patientFhirService.search(form.getName(), form.getIdentifier()));
        } catch (FhirApiException exception) {
            model.addAttribute("error", exception.getMessage());
        }
        return "index";
    }

    @PostMapping("/patients/create")
    public String create(
            @Valid @ModelAttribute("createForm") PatientCreateForm form,
            BindingResult bindingResult,
            Model model) {
        addEmptyForms(model);
        if (bindingResult.hasErrors()) {
            return "index";
        }

        try {
            setResult(model, patientFhirService.createPatient(form));
            model.addAttribute("success", "La creación del paciente se completó en UNICAS.");
        } catch (FhirApiException exception) {
            model.addAttribute("error", exception.getMessage());
        }
        return "index";
    }

    @PostMapping("/patients/update")
    public String update(
            @Valid @ModelAttribute("updateForm") PatientUpdateForm form,
            BindingResult bindingResult,
            Model model) {
        addEmptyForms(model);
        if (!StringUtils.hasText(form.getGivenName())
                && !StringUtils.hasText(form.getFamilyName())
                && form.getBirthDate() == null
                && !StringUtils.hasText(form.getGender())) {
            bindingResult.reject("update.required", "Indica al menos un campo que quieras modificar.");
        }
        if (bindingResult.hasErrors()) {
            return "index";
        }

        try {
            setResult(model, patientFhirService.updatePatient(form));
            model.addAttribute("success", "La actualización del paciente se completó en UNICAS.");
        } catch (FhirApiException exception) {
            model.addAttribute("error", exception.getMessage());
        }
        return "index";
    }

    @PostMapping("/patients/diagnoses")
    public String addDiagnosis(
            @Valid @ModelAttribute("diagnosisForm") DiagnosisForm form,
            BindingResult bindingResult,
            Model model) {
        addEmptyForms(model);
        if (bindingResult.hasErrors()) {
            return "index";
        }

        try {
            setResult(model, patientFhirService.addDiagnosis(form));
            model.addAttribute("success", "La creación del diagnóstico se completó en UNICAS.");
        } catch (FhirApiException exception) {
            model.addAttribute("error", exception.getMessage());
        }
        return "index";
    }

    private void addEmptyForms(Model model) {
        model.addAttribute("writesEnabled", patientFhirService.isWritesEnabled());
        if (!model.containsAttribute("searchForm")) {
            model.addAttribute("searchForm", new PatientSearchForm());
        }
        if (!model.containsAttribute("createForm")) {
            model.addAttribute("createForm", new PatientCreateForm());
        }
        if (!model.containsAttribute("updateForm")) {
            model.addAttribute("updateForm", new PatientUpdateForm());
        }
        if (!model.containsAttribute("diagnosisForm")) {
            model.addAttribute("diagnosisForm", new DiagnosisForm());
        }
    }

    private void setResult(Model model, JsonNode result) {
        try {
            model.addAttribute("result", objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(result));
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("No se pudo preparar la respuesta FHIR para mostrarla.", exception);
        }
    }
}
