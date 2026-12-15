package es.sanidad.unicas.patient;

public record ActivityLogEntry(
        String timestamp, String severity, String severityClass, String action, String message) {
}
