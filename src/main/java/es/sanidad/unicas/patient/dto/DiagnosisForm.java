package es.sanidad.unicas.patient.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;

public class DiagnosisForm {

    @NotBlank(message = "El identificador FHIR del paciente es obligatorio.")
    @Pattern(regexp = "^[A-Za-z0-9.-]{1,64}$", message = "El identificador FHIR no tiene un formato válido.")
    private String patientId;

    @NotBlank(message = "El sistema de codificación es obligatorio.")
    @Size(max = 300, message = "La URL del sistema no puede superar los 300 caracteres.")
    @Pattern(regexp = "^(https?://\\S+|urn:[A-Za-z0-9][A-Za-z0-9:.-]*)$",
            message = "Introduce una URI válida para el sistema de codificación.")
    private String codeSystem = "http://snomed.info/sct";

    @NotBlank(message = "El código del diagnóstico es obligatorio.")
    @Size(max = 64, message = "El código no puede superar los 64 caracteres.")
    private String code;

    @NotBlank(message = "La descripción del diagnóstico es obligatoria.")
    @Size(max = 200, message = "La descripción no puede superar los 200 caracteres.")
    private String display;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate onsetDate;

    public String getPatientId() {
        return patientId;
    }

    public void setPatientId(String patientId) {
        this.patientId = patientId;
    }

    public String getCodeSystem() {
        return codeSystem;
    }

    public void setCodeSystem(String codeSystem) {
        this.codeSystem = codeSystem;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getDisplay() {
        return display;
    }

    public void setDisplay(String display) {
        this.display = display;
    }

    public LocalDate getOnsetDate() {
        return onsetDate;
    }

    public void setOnsetDate(LocalDate onsetDate) {
        this.onsetDate = onsetDate;
    }
}
