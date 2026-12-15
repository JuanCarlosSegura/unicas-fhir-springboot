package es.sanidad.unicas.patient;

public class FhirApiException extends RuntimeException {

    public FhirApiException(String message) {
        super(message);
    }
}
