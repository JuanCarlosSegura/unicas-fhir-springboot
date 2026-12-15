package es.sanidad.unicas.patient.activity;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ActivityLogServiceTest {

    @Test
    void keepsOnlyTheMostRecentTwoHundredEvents() {
        ActivityLogService service = new ActivityLogService();
        for (int i = 0; i < 201; i++) {
            service.record(ActivityLogService.Severity.INFO, "Búsqueda", "Evento " + i);
        }

        assertThat(service.getRecentEntries()).hasSize(200);
        assertThat(service.getRecentEntries().get(0).message()).isEqualTo("Evento 200");
        assertThat(service.getRecentEntries().get(199).message()).isEqualTo("Evento 1");
    }
}
