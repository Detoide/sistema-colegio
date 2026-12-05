package com.primeschool.matricula.service.impl;

import com.primeschool.matricula.dto.MatriculaRequest;
import com.primeschool.matricula.exception.ReglaNegocioException;
import com.primeschool.matricula.model.entity.Estudiante;
import com.primeschool.matricula.model.entity.Matricula;
import com.primeschool.matricula.model.entity.PeriodoAcademico;
import com.primeschool.matricula.model.entity.Seccion;
import com.primeschool.matricula.model.entity.Usuario;
import com.primeschool.matricula.model.enums.EstadoMatricula;
import com.primeschool.matricula.repository.EstudianteRepository;
import com.primeschool.matricula.repository.MatriculaRepository;
import com.primeschool.matricula.repository.PeriodoAcademicoRepository;
import com.primeschool.matricula.repository.SeccionRepository;
import com.primeschool.matricula.service.PeriodoService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MatriculaServiceImplTest {

    @Mock
    private MatriculaRepository matriculaRepository;
    @Mock
    private EstudianteRepository estudianteRepository;
    @Mock
    private SeccionRepository seccionRepository;
    @Mock
    private PeriodoAcademicoRepository periodoRepository;
    @Mock
    private PeriodoService periodoService;

    @InjectMocks
    private MatriculaServiceImpl service;

    private Estudiante estudiante;
    private PeriodoAcademico periodo;
    private Seccion seccion;
    private MatriculaRequest request;

    @BeforeEach
    void setUp() {
        estudiante = new Estudiante();
        estudiante.setIdEstudiante(1);
        estudiante.setCodigo("EST001");
        estudiante.setNombres("Ana");
        estudiante.setApellidos("Perez");
        estudiante.setFechaNacimiento(LocalDate.of(2010, 1, 1));

        periodo = new PeriodoAcademico();
        periodo.setIdPeriodo(2);
        periodo.setNombrePeriodo("Año Escolar 2026");
        periodo.setFechaInicio(LocalDate.of(2026, 3, 1));
        periodo.setFechaFin(LocalDate.of(2026, 12, 20));

        Usuario tutor = new Usuario();
        tutor.setIdUsuario(5);
        tutor.setNombres("Luis");
        tutor.setApellidos("Docente");

        seccion = new Seccion();
        seccion.setIdSeccion(3);
        seccion.setTutor(tutor);
        seccion.setNombreSeccion("A");
        seccion.setVacantesTotales(2);
        seccion.setVacantesDisponibles(2);

        request = new MatriculaRequest();
        request.setEstudianteId(1);
        request.setPeriodoId(2);
        request.setSeccionId(3);
    }

    @Test
    void registraMatriculaCuandoHayVacante() {
        when(estudianteRepository.findById(1)).thenReturn(Optional.of(estudiante));
        when(periodoRepository.findById(2)).thenReturn(Optional.of(periodo));
        when(periodoService.esAnual(periodo)).thenReturn(true);
        when(seccionRepository.findByIdForUpdate(3)).thenReturn(Optional.of(seccion));
        when(matriculaRepository.findByEstudiante_IdEstudianteAndPeriodo_IdPeriodo(1, 2))
                .thenReturn(Optional.empty());
        when(matriculaRepository.countBySeccion_IdSeccionAndEstadoIn(eq(3), anyCollection()))
                .thenReturn(0L);
        when(matriculaRepository.save(any(Matricula.class))).thenAnswer(invocation -> {
            Matricula guardada = invocation.getArgument(0);
            guardada.setIdMatricula(10);
            return guardada;
        });
        when(seccionRepository.save(any(Seccion.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Matricula resultado = service.registrar(request);

        assertThat(resultado.getIdMatricula()).isEqualTo(10);
        assertThat(resultado.getEstado()).isEqualTo(EstadoMatricula.PENDIENTE);
        assertThat(resultado.getFechaMatricula()).isEqualTo(LocalDate.now());
        assertThat(seccion.getVacantesDisponibles()).isEqualTo(1);
        verify(matriculaRepository).save(any(Matricula.class));
        verify(seccionRepository).save(seccion);
    }

    @Test
    void rechazaMatriculaCuandoNoHayVacantes() {
        when(estudianteRepository.findById(1)).thenReturn(Optional.of(estudiante));
        when(periodoRepository.findById(2)).thenReturn(Optional.of(periodo));
        when(periodoService.esAnual(periodo)).thenReturn(true);
        when(seccionRepository.findByIdForUpdate(3)).thenReturn(Optional.of(seccion));
        when(matriculaRepository.findByEstudiante_IdEstudianteAndPeriodo_IdPeriodo(1, 2))
                .thenReturn(Optional.empty());
        when(matriculaRepository.countBySeccion_IdSeccionAndEstadoIn(eq(3), anyCollection()))
                .thenReturn(2L);

        assertThatThrownBy(() -> service.registrar(request))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("vacantes");
        verify(matriculaRepository, never()).save(any(Matricula.class));
    }

    @Test
    void rechazaMatriculaDuplicadaVigente() {
        Matricula existente = new Matricula();
        existente.setIdMatricula(9);
        existente.setEstado(EstadoMatricula.CONFIRMADA);

        when(estudianteRepository.findById(1)).thenReturn(Optional.of(estudiante));
        when(periodoRepository.findById(2)).thenReturn(Optional.of(periodo));
        when(periodoService.esAnual(periodo)).thenReturn(true);
        when(seccionRepository.findByIdForUpdate(3)).thenReturn(Optional.of(seccion));
        when(matriculaRepository.findByEstudiante_IdEstudianteAndPeriodo_IdPeriodo(1, 2))
                .thenReturn(Optional.of(existente));

        assertThatThrownBy(() -> service.registrar(request))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("vigente");
        verify(matriculaRepository, never()).save(any(Matricula.class));
    }

    @Test
    void rechazaPeriodoNoAnual() {
        when(estudianteRepository.findById(1)).thenReturn(Optional.of(estudiante));
        when(periodoRepository.findById(2)).thenReturn(Optional.of(periodo));
        when(periodoService.esAnual(periodo)).thenReturn(false);

        assertThatThrownBy(() -> service.registrar(request))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("anual");
        verify(seccionRepository, never()).findByIdForUpdate(any());
    }

    @Test
    void anulaMatriculaYLiberaVacante() {
        Matricula matricula = new Matricula();
        matricula.setIdMatricula(10);
        matricula.setEstado(EstadoMatricula.CONFIRMADA);
        matricula.setSeccion(seccion);

        when(matriculaRepository.findById(10)).thenReturn(Optional.of(matricula));
        when(seccionRepository.findByIdForUpdate(3)).thenReturn(Optional.of(seccion));
        when(matriculaRepository.countBySeccion_IdSeccionAndEstadoIn(eq(3), anyCollection()))
                .thenReturn(1L);
        when(matriculaRepository.save(any(Matricula.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(seccionRepository.save(any(Seccion.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.anular(10);

        assertThat(matricula.getEstado()).isEqualTo(EstadoMatricula.ANULADA);
        assertThat(seccion.getVacantesDisponibles()).isEqualTo(1);
        verify(matriculaRepository).save(matricula);
        verify(seccionRepository).save(seccion);
    }

    @Test
    void confirmaMatriculaPendiente() {
        Matricula matricula = new Matricula();
        matricula.setIdMatricula(10);
        matricula.setEstado(EstadoMatricula.PENDIENTE);

        when(matriculaRepository.findById(10)).thenReturn(Optional.of(matricula));
        when(matriculaRepository.save(any(Matricula.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.confirmar(10);

        assertThat(matricula.getEstado()).isEqualTo(EstadoMatricula.CONFIRMADA);
        verify(matriculaRepository).save(matricula);
    }

    @Test
    void rechazaConfirmarMatriculaNoPendiente() {
        Matricula matricula = new Matricula();
        matricula.setIdMatricula(10);
        matricula.setEstado(EstadoMatricula.ANULADA);

        when(matriculaRepository.findById(10)).thenReturn(Optional.of(matricula));

        assertThatThrownBy(() -> service.confirmar(10))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("pendiente");
        verify(matriculaRepository, never()).save(any(Matricula.class));
    }
}
