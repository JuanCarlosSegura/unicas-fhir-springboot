package es.sanidad.unicas.patient.activity;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class ActivityLogService {

    private static final int MAX_ENTRIES = 200;
    private static final DateTimeFormatter TIMESTAMP_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final Logger LOGGER = LoggerFactory.getLogger(ActivityLogService.class);

    private final Deque<ActivityLogEntry> entries = new ArrayDeque<>();

    public synchronized void record(Severity severity, String action, String message) {
        ActivityLogEntry entry = new ActivityLogEntry(
                LocalDateTime.now().format(TIMESTAMP_FORMAT),
                severity.label,
                severity.cssClass,
                action,
                message);
        entries.addFirst(entry);
        if (entries.size() > MAX_ENTRIES) {
            entries.removeLast();
        }

        switch (severity) {
            case INFO -> LOGGER.info("{}: {}", action, message);
            case WARNING -> LOGGER.warn("{}: {}", action, message);
            case ERROR -> LOGGER.error("{}: {}", action, message);
        }
    }

    public synchronized List<ActivityLogEntry> getRecentEntries() {
        return List.copyOf(entries);
    }

    public enum Severity {
        INFO("Información", "info"),
        WARNING("Aviso", "warning"),
        ERROR("Error", "error");

        private final String label;
        private final String cssClass;

        Severity(String label, String cssClass) {
            this.label = label;
            this.cssClass = cssClass;
        }
    }
}
