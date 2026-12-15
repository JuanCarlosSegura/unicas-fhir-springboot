package es.sanidad.unicas.patient.exception;

public class FhirApiException extends RuntimeException {

    public FhirApiException(String message) {
        super(message);
    }
}
