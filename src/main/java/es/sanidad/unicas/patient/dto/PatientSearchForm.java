package es.sanidad.unicas.patient.dto;

import jakarta.validation.constraints.Size;

public class PatientSearchForm {

    @Size(max = 100, message = "El nombre no puede superar los 100 caracteres.")
    private String name;

    @Size(max = 100, message = "El identificador no puede superar los 100 caracteres.")
    private String identifier;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getIdentifier() {
        return identifier;
    }

    public void setIdentifier(String identifier) {
        this.identifier = identifier;
    }
}
