package com.primeschool.matricula.scheduler;

import com.primeschool.matricula.service.AlertaService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AlertaSchedulerTest {

    @Mock
    private AlertaService alertaService;

    @Test
    void ejecutaLaReevaluacionDeAlertas() {
        when(alertaService.reevaluarAlertas()).thenReturn(5);
        AlertaScheduler scheduler = new AlertaScheduler(alertaService);

        scheduler.revisarAlertas();

        verify(alertaService).reevaluarAlertas();
    }

    @Test
    void noPropagaErroresDeLaReevaluacion() {
        when(alertaService.reevaluarAlertas()).thenThrow(new RuntimeException("fallo simulado"));
        AlertaScheduler scheduler = new AlertaScheduler(alertaService);

        assertThatCode(scheduler::revisarAlertas).doesNotThrowAnyException();
        verify(alertaService).reevaluarAlertas();
    }
}
