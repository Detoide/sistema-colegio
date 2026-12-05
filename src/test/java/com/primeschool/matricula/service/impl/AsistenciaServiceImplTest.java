package com.primeschool.matricula.service.impl;

import com.primeschool.matricula.dto.AsistenciaForm;
import com.primeschool.matricula.exception.ReglaNegocioException;
import com.primeschool.matricula.model.entity.Asistencia;
import com.primeschool.matricula.model.entity.Estudiante;
import com.primeschool.matricula.model.entity.Matricula;
import com.primeschool.matricula.model.entity.PeriodoAcademico;
import com.primeschool.matricula.model.entity.Rol;
import com.primeschool.matricula.model.entity.Seccion;
import com.primeschool.matricula.model.entity.Usuario;
import com.primeschool.matricula.model.enums.EstadoAsistencia;
import com.primeschool.matricula.model.enums.EstadoMatricula;
import com.primeschool.matricula.repository.AsistenciaRepository;
import com.primeschool.matricula.repository.MatriculaRepository;
import com.primeschool.matricula.repository.SeccionRepository;
import com.primeschool.matricula.service.AlertaService;
import com.primeschool.matricula.service.PeriodoService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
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
class AsistenciaServiceImplTest {

    @Mock
    private AsistenciaRepository asistenciaRepository;
    @Mock
    private MatriculaRepository matriculaRepository;
    @Mock
    private SeccionRepository seccionRepository;
    @Mock
    private PeriodoService periodoService;
    @Mock
    private AlertaService alertaService;

    @InjectMocks
    private AsistenciaServiceImpl service;

    private Usuario docente;
    private Seccion seccion;
    private PeriodoAcademico periodo;
    private Matricula matricula;
    private LocalDate fecha;

    @BeforeEach
    void setUp() {
        Rol rol = new Rol();
        rol.setNombreRol("DOCENTE");

        docente = new Usuario();
        docente.setIdUsuario(5);
        docente.setRol(rol);

        seccion = new Seccion();
        seccion.setIdSeccion(1);
        seccion.setTutor(docente);
        seccion.setNombreSeccion("A");

        periodo = new PeriodoAcademico();
        periodo.setIdPeriodo(2);
        periodo.setNombrePeriodo("Año Escolar 2026");
        periodo.setFechaInicio(LocalDate.of(2026, 3, 1));
        periodo.setFechaFin(LocalDate.of(2026, 12, 20));

        Estudiante estudiante = new Estudiante();
        estudiante.setIdEstudiante(1);
        estudiante.setCodigo("EST001");
        estudiante.setNombres("Ana");
        estudiante.setApellidos("Perez");

        matricula = new Matricula();
        matricula.setIdMatricula(10);
        matricula.setEstudiante(estudiante);
        matricula.setSeccion(seccion);
        matricula.setPeriodo(periodo);
        matricula.setEstado(EstadoMatricula.CONFIRMADA);

        fecha = LocalDate.of(2026, 5, 10);
    }

    private AsistenciaForm form(String estado) {
        AsistenciaForm form = new AsistenciaForm();
        form.setSeccionId(1);
        form.setFecha(fecha);
        Map<Integer, String> estados = new LinkedHashMap<>();
        estados.put(10, estado);
        form.setEstados(estados);
        return form;
    }

    private void stubDatosBase() {
        when(seccionRepository.findById(1)).thenReturn(Optional.of(seccion));
        when(periodoService.periodoAnualQueContiene(fecha)).thenReturn(periodo);
        when(matriculaRepository
                .findBySeccion_IdSeccionAndPeriodo_IdPeriodoAndEstadoInOrderByEstudiante_ApellidosAsc(
                        eq(1), eq(2), anyCollection()))
                .thenReturn(List.of(matricula));
    }

    @Test
    void guardaAsistenciaValidaYEvaluarInasistencia() {
        stubDatosBase();
        when(asistenciaRepository.findByMatricula_IdMatriculaAndFecha(10, fecha))
                .thenReturn(Optional.empty());
        when(asistenciaRepository.save(any(Asistencia.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        service.guardar(form("FALTA"), docente);

        verify(asistenciaRepository).save(any(Asistencia.class));
        verify(alertaService).evaluarInasistencia(10);
    }

    @Test
    void rechazaEstadoDeAsistenciaInvalido() {
        stubDatosBase();

        assertThatThrownBy(() -> service.guardar(form("DESCONOCIDO"), docente))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("inválido");
        verify(asistenciaRepository, never()).save(any(Asistencia.class));
    }

    @Test
    void rechazaRegistroSiUsuarioNoEsDocente() {
        Rol rol = new Rol();
        rol.setNombreRol("DIRECTIVO");
        Usuario directivo = new Usuario();
        directivo.setIdUsuario(7);
        directivo.setRol(rol);

        assertThatThrownBy(() -> service.guardar(form("ASISTIO"), directivo))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("docente");
        verify(asistenciaRepository, never()).save(any(Asistencia.class));
    }

    @Test
    void resumenCuentaEstadosDeAsistencia() {
        Asistencia falta = new Asistencia();
        falta.setEstado(EstadoAsistencia.FALTA);
        Asistencia falta2 = new Asistencia();
        falta2.setEstado(EstadoAsistencia.FALTA);
        Asistencia asistio = new Asistencia();
        asistio.setEstado(EstadoAsistencia.ASISTIO);

        when(asistenciaRepository.findByMatricula_IdMatriculaAndFechaBetween(
                10, fecha.minusDays(7), fecha))
                .thenReturn(List.of(falta, falta2, asistio));

        Map<EstadoAsistencia, Long> resumen = service.resumen(10, fecha.minusDays(7), fecha);

        assertThat(resumen.get(EstadoAsistencia.FALTA)).isEqualTo(2);
        assertThat(resumen.get(EstadoAsistencia.ASISTIO)).isEqualTo(1);
        assertThat(resumen.get(EstadoAsistencia.TARDANZA)).isZero();
    }
}
