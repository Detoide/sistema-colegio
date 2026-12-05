package com.primeschool.matricula.service.impl;

import com.primeschool.matricula.exception.RecursoNoEncontradoException;
import com.primeschool.matricula.exception.ReglaNegocioException;
import com.primeschool.matricula.model.entity.AlertaTemprana;
import com.primeschool.matricula.model.entity.Matricula;
import com.primeschool.matricula.model.entity.PeriodoAcademico;
import com.primeschool.matricula.model.entity.Usuario;
import com.primeschool.matricula.model.enums.EstadoAsistencia;
import com.primeschool.matricula.model.enums.EstadoMatricula;
import com.primeschool.matricula.model.enums.TipoRiesgo;
import com.primeschool.matricula.repository.AlertaTempranaRepository;
import com.primeschool.matricula.repository.AsistenciaRepository;
import com.primeschool.matricula.repository.MatriculaRepository;
import com.primeschool.matricula.repository.NotaRepository;
import com.primeschool.matricula.repository.PeriodoAcademicoRepository;
import com.primeschool.matricula.service.AlertaService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * Implementación del servicio de alertas tempranas.
 *
 * <p>Evalúa promedios y faltas acumuladas para generar alertas de riesgo
 * académico o de inasistencia.</p>
 */
@Service
public class AlertaServiceImpl implements AlertaService {

    private static final Logger log = LoggerFactory.getLogger(AlertaServiceImpl.class);

    private final AlertaTempranaRepository alertaRepository;
    private final NotaRepository notaRepository;
    private final AsistenciaRepository asistenciaRepository;
    private final MatriculaRepository matriculaRepository;
    private final PeriodoAcademicoRepository periodoRepository;
    private final BigDecimal umbralNota;
    private final int faltasParaAlerta;

    /**
     * Crea el servicio con sus repositorios y los umbrales de alerta.
     *
     * @param alertaRepository repositorio de alertas
     * @param notaRepository repositorio de notas
     * @param asistenciaRepository repositorio de asistencias
     * @param matriculaRepository repositorio de matrículas
     * @param periodoRepository repositorio de periodos académicos
     * @param umbralNota nota mínima para considerar riesgo de reprobación
     * @param faltasParaAlerta cantidad de faltas que genera una alerta
     */
    public AlertaServiceImpl(AlertaTempranaRepository alertaRepository,
                             NotaRepository notaRepository,
                             AsistenciaRepository asistenciaRepository,
                             MatriculaRepository matriculaRepository,
                             PeriodoAcademicoRepository periodoRepository,
                             @Value("${app.alertas.umbral-nota:11}") BigDecimal umbralNota,
                             @Value("${app.alertas.faltas-para-alerta:3}") int faltasParaAlerta) {
        this.alertaRepository = alertaRepository;
        this.notaRepository = notaRepository;
        this.asistenciaRepository = asistenciaRepository;
        this.matriculaRepository = matriculaRepository;
        this.periodoRepository = periodoRepository;
        this.umbralNota = umbralNota;
        this.faltasParaAlerta = faltasParaAlerta;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<AlertaTemprana> listarVisibles(Usuario usuario) {
        String rol = usuario.getRol().getNombreRol().toUpperCase();
        return switch (rol) {
            case "ADMINISTRADOR", "DIRECTIVO" -> alertaRepository.findByAtendidaFalseOrderByFechaGeneradaDesc();
            case "DOCENTE" -> alertaRepository
                    .findByMatricula_Seccion_Tutor_IdUsuarioAndAtendidaFalseOrderByFechaGeneradaDesc(
                            usuario.getIdUsuario());
            case "APODERADO" -> alertaRepository
                    .findByMatricula_Estudiante_Apoderado_Usuario_IdUsuarioOrderByFechaGeneradaDesc(
                            usuario.getIdUsuario());
            default -> List.of();
        };
    }

    /**
     * {@inheritDoc}
     *
     * @throws RecursoNoEncontradoException si la alerta no existe
     * @throws ReglaNegocioException si el usuario no puede atender la alerta
     */
    @Override
    @Transactional
    public void atender(Integer idAlerta, Usuario usuario) {
        AlertaTemprana alerta = alertaRepository.findById(idAlerta)
                .orElseThrow(() -> new RecursoNoEncontradoException("Alerta no encontrada"));
        String rol = usuario.getRol().getNombreRol().toUpperCase();
        boolean autorizado = switch (rol) {
            case "ADMINISTRADOR", "DIRECTIVO" -> true;
            case "DOCENTE" -> alerta.getMatricula().getSeccion().getTutor() != null
                    && alerta.getMatricula().getSeccion().getTutor().getIdUsuario()
                    .equals(usuario.getIdUsuario());
            default -> false;
        };
        if (!autorizado) {
            throw new ReglaNegocioException("No puede atender esta alerta");
        }
        alerta.setAtendida(true);
        alertaRepository.save(alerta);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional
    public void evaluarRiesgoAcademico(Integer idMatricula, Integer idPeriodo) {
        if (idMatricula == null || idPeriodo == null) {
            return;
        }
        Double promedio = notaRepository.promedio(idMatricula, idPeriodo);
        if (promedio == null) {
            return;
        }
        BigDecimal valor = BigDecimal.valueOf(promedio).setScale(2, RoundingMode.HALF_UP);
        if (valor.compareTo(umbralNota) >= 0) {
            return;
        }
        if (alertaRepository.existsByMatricula_IdMatriculaAndTipoRiesgoAndAtendidaFalse(
                idMatricula, TipoRiesgo.REPROBACION)) {
            return;
        }
        Matricula matricula = matriculaRepository.findById(idMatricula).orElse(null);
        if (matricula == null) {
            return;
        }
        AlertaTemprana alerta = new AlertaTemprana();
        alerta.setMatricula(matricula);
        alerta.setTipoRiesgo(TipoRiesgo.REPROBACION);
        alerta.setDescripcion("Promedio " + valor + " por debajo del umbral " + umbralNota);
        alerta.setAtendida(false);
        alertaRepository.save(alerta);
        log.info("Alerta de reprobación generada: matrícula={}, periodo={}, promedio={}",
                idMatricula, idPeriodo, valor);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional
    public void evaluarInasistencia(Integer idMatricula) {
        if (idMatricula == null) {
            return;
        }
        long faltas = asistenciaRepository.countByMatricula_IdMatriculaAndEstado(
                idMatricula, EstadoAsistencia.FALTA);
        if (faltas < faltasParaAlerta) {
            return;
        }
        if (alertaRepository.existsByMatricula_IdMatriculaAndTipoRiesgoAndAtendidaFalse(
                idMatricula, TipoRiesgo.INASISTENCIA)) {
            return;
        }
        Matricula matricula = matriculaRepository.findById(idMatricula).orElse(null);
        if (matricula == null) {
            return;
        }
        AlertaTemprana alerta = new AlertaTemprana();
        alerta.setMatricula(matricula);
        alerta.setTipoRiesgo(TipoRiesgo.INASISTENCIA);
        alerta.setDescripcion("El estudiante acumula " + faltas + " faltas");
        alerta.setAtendida(false);
        alertaRepository.save(alerta);
        log.info("Alerta de inasistencia generada: matrícula={}, faltas={}", idMatricula, faltas);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public long contarActivas() {
        return alertaRepository.countByAtendidaFalse();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional
    public int reevaluarAlertas() {
        List<Matricula> activas = matriculaRepository.findByEstadoIn(
                List.of(EstadoMatricula.PENDIENTE, EstadoMatricula.CONFIRMADA));
        if (activas.isEmpty()) {
            log.info("Revisión de alertas: no hay matrículas activas");
            return 0;
        }
        List<PeriodoAcademico> periodos = periodoRepository.findAllByOrderByFechaInicioAsc();
        for (Matricula matricula : activas) {
            evaluarInasistencia(matricula.getIdMatricula());
            for (PeriodoAcademico periodo : periodos) {
                evaluarRiesgoAcademico(matricula.getIdMatricula(), periodo.getIdPeriodo());
            }
        }
        log.info("Revisión de alertas completada: matrículas={}, periodos={}, alertasActivas={}",
                activas.size(), periodos.size(), contarActivas());
        return activas.size();
    }
}
