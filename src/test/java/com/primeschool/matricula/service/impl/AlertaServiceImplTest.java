package com.primeschool.matricula.service.impl;

import com.primeschool.matricula.model.entity.AlertaTemprana;
import com.primeschool.matricula.model.entity.Matricula;
import com.primeschool.matricula.model.entity.PeriodoAcademico;
import com.primeschool.matricula.model.enums.EstadoAsistencia;
import com.primeschool.matricula.model.enums.EstadoMatricula;
import com.primeschool.matricula.model.enums.TipoRiesgo;
import com.primeschool.matricula.repository.AlertaTempranaRepository;
import com.primeschool.matricula.repository.AsistenciaRepository;
import com.primeschool.matricula.repository.MatriculaRepository;
import com.primeschool.matricula.repository.NotaRepository;
import com.primeschool.matricula.repository.PeriodoAcademicoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AlertaServiceImplTest {

    @Mock
    private AlertaTempranaRepository alertaRepository;
    @Mock
    private NotaRepository notaRepository;
    @Mock
    private AsistenciaRepository asistenciaRepository;
    @Mock
    private MatriculaRepository matriculaRepository;
    @Mock
    private PeriodoAcademicoRepository periodoRepository;

    private AlertaServiceImpl service;
    private Matricula matricula;
    private PeriodoAcademico periodo;

    @BeforeEach
    void setUp() {
        service = new AlertaServiceImpl(alertaRepository, notaRepository, asistenciaRepository,
                matriculaRepository, periodoRepository, new BigDecimal("11"), 3);

        matricula = new Matricula();
        matricula.setIdMatricula(10);
        matricula.setEstado(EstadoMatricula.CONFIRMADA);

        periodo = new PeriodoAcademico();
        periodo.setIdPeriodo(2);
        periodo.setNombrePeriodo("Bimestre 1");
        periodo.setFechaInicio(LocalDate.of(2026, 3, 1));
        periodo.setFechaFin(LocalDate.of(2026, 5, 31));
    }

    @Test
    void generaAlertaCuandoElPromedioEsBajo() {
        when(notaRepository.promedio(10, 2)).thenReturn(8.0);
        when(alertaRepository.existsByMatricula_IdMatriculaAndTipoRiesgoAndAtendidaFalse(
                10, TipoRiesgo.REPROBACION)).thenReturn(false);
        when(matriculaRepository.findById(10)).thenReturn(Optional.of(matricula));
        when(alertaRepository.save(any(AlertaTemprana.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        service.evaluarRiesgoAcademico(10, 2);

        ArgumentCaptor<AlertaTemprana> captor = ArgumentCaptor.forClass(AlertaTemprana.class);
        verify(alertaRepository).save(captor.capture());
        assertThat(captor.getValue().getTipoRiesgo()).isEqualTo(TipoRiesgo.REPROBACION);
        assertThat(captor.getValue().getMatricula()).isSameAs(matricula);
    }

    @Test
    void noGeneraAlertaSiElPromedioAlcanzaElUmbral() {
        when(notaRepository.promedio(10, 2)).thenReturn(15.0);

        service.evaluarRiesgoAcademico(10, 2);

        verify(alertaRepository, never()).save(any(AlertaTemprana.class));
    }

    @Test
    void noDuplicaAlertaDeReprobacionActiva() {
        when(notaRepository.promedio(10, 2)).thenReturn(8.0);
        when(alertaRepository.existsByMatricula_IdMatriculaAndTipoRiesgoAndAtendidaFalse(
                10, TipoRiesgo.REPROBACION)).thenReturn(true);

        service.evaluarRiesgoAcademico(10, 2);

        verify(alertaRepository, never()).save(any(AlertaTemprana.class));
    }

    @Test
    void generaAlertaCuandoLasFaltasAlcanzanElUmbral() {
        when(asistenciaRepository.countByMatricula_IdMatriculaAndEstado(
                10, EstadoAsistencia.FALTA)).thenReturn(3L);
        when(alertaRepository.existsByMatricula_IdMatriculaAndTipoRiesgoAndAtendidaFalse(
                10, TipoRiesgo.INASISTENCIA)).thenReturn(false);
        when(matriculaRepository.findById(10)).thenReturn(Optional.of(matricula));
        when(alertaRepository.save(any(AlertaTemprana.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        service.evaluarInasistencia(10);

        ArgumentCaptor<AlertaTemprana> captor = ArgumentCaptor.forClass(AlertaTemprana.class);
        verify(alertaRepository).save(captor.capture());
        assertThat(captor.getValue().getTipoRiesgo()).isEqualTo(TipoRiesgo.INASISTENCIA);
    }

    @Test
    void noGeneraAlertaSiLasFaltasNoAlcanzanElUmbral() {
        when(asistenciaRepository.countByMatricula_IdMatriculaAndEstado(
                10, EstadoAsistencia.FALTA)).thenReturn(2L);

        service.evaluarInasistencia(10);

        verify(alertaRepository, never()).save(any(AlertaTemprana.class));
    }

    @Test
    void reevaluarAlertasRecorreMatriculasYPeriodos() {
        when(matriculaRepository.findByEstadoIn(anyCollection())).thenReturn(List.of(matricula));
        when(periodoRepository.findAllByOrderByFechaInicioAsc()).thenReturn(List.of(periodo));
        when(asistenciaRepository.countByMatricula_IdMatriculaAndEstado(
                10, EstadoAsistencia.FALTA)).thenReturn(0L);
        when(notaRepository.promedio(10, 2)).thenReturn(15.0);
        when(alertaRepository.countByAtendidaFalse()).thenReturn(0L);

        int evaluadas = service.reevaluarAlertas();

        assertThat(evaluadas).isEqualTo(1);
        verify(asistenciaRepository).countByMatricula_IdMatriculaAndEstado(10, EstadoAsistencia.FALTA);
        verify(notaRepository).promedio(10, 2);
    }

    @Test
    void reevaluarAlertasSinMatriculasActivasNoConsultaPeriodos() {
        when(matriculaRepository.findByEstadoIn(anyCollection())).thenReturn(List.of());

        int evaluadas = service.reevaluarAlertas();

        assertThat(evaluadas).isZero();
        verify(periodoRepository, never()).findAllByOrderByFechaInicioAsc();
    }
}
