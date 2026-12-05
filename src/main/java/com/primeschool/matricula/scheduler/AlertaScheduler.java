package com.primeschool.matricula.scheduler;

import com.primeschool.matricula.service.AlertaService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Ejecuta la revisión automática de alertas tempranas.
 *
 * <p>La tarea se ejecuta diariamente a las 02:00 por defecto y puede
 * deshabilitarse con {@code app.alertas.scheduler.enabled=false}.</p>
 */
@Component
@ConditionalOnProperty(name = "app.alertas.scheduler.enabled", havingValue = "true", matchIfMissing = true)
public class AlertaScheduler {

    private static final Logger log = LoggerFactory.getLogger(AlertaScheduler.class);

    private final AlertaService alertaService;

    /**
     * Crea el programador con el servicio de alertas.
     *
     * @param alertaService servicio de alertas
     */
    public AlertaScheduler(AlertaService alertaService) {
        this.alertaService = alertaService;
    }

    /**
     * Reevalúa las alertas de las matrículas activas.
     */
    @Scheduled(cron = "${app.alertas.scheduler.cron:0 0 2 * * *}")
    public void revisarAlertas() {
        log.info("Iniciando revisión automática de alertas tempranas");
        try {
            int evaluadas = alertaService.reevaluarAlertas();
            log.info("Revisión automática finalizada: {} matrículas evaluadas", evaluadas);
        } catch (RuntimeException ex) {
            log.error("Error durante la revisión automática de alertas", ex);
        }
    }
}
