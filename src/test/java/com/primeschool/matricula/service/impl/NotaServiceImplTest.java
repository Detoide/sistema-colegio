package com.primeschool.matricula.service.impl;

import com.primeschool.matricula.dto.NotaForm;
import com.primeschool.matricula.exception.ReglaNegocioException;
import com.primeschool.matricula.model.entity.Curso;
import com.primeschool.matricula.model.entity.Estudiante;
import com.primeschool.matricula.model.entity.Matricula;
import com.primeschool.matricula.model.entity.Nota;
import com.primeschool.matricula.model.entity.PeriodoAcademico;
import com.primeschool.matricula.model.entity.Rol;
import com.primeschool.matricula.model.entity.Seccion;
import com.primeschool.matricula.model.entity.Usuario;
import com.primeschool.matricula.model.enums.EstadoMatricula;
import com.primeschool.matricula.repository.CursoRepository;
import com.primeschool.matricula.repository.MatriculaRepository;
import com.primeschool.matricula.repository.NotaRepository;
import com.primeschool.matricula.repository.PeriodoAcademicoRepository;
import com.primeschool.matricula.repository.SeccionRepository;
import com.primeschool.matricula.service.AlertaService;
import com.primeschool.matricula.service.PeriodoService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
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
class NotaServiceImplTest {

    @Mock
    private NotaRepository notaRepository;
    @Mock
    private MatriculaRepository matriculaRepository;
    @Mock
    private CursoRepository cursoRepository;
    @Mock
    private SeccionRepository seccionRepository;
    @Mock
    private PeriodoAcademicoRepository periodoRepository;
    @Mock
    private PeriodoService periodoService;
    @Mock
    private AlertaService alertaService;

    @InjectMocks
    private NotaServiceImpl service;

    private Usuario docente;
    private Seccion seccion;
    private PeriodoAcademico periodo;
    private Curso curso;
    private Matricula matricula;

    @BeforeEach
    void setUp() {
        Rol rol = new Rol();
        rol.setIdRol(2);
        rol.setNombreRol("DOCENTE");

        docente = new Usuario();
        docente.setIdUsuario(5);
        docente.setNombres("Luis");
        docente.setApellidos("Docente");
        docente.setRol(rol);

        seccion = new Seccion();
        seccion.setIdSeccion(1);
        seccion.setTutor(docente);
        seccion.setNombreSeccion("A");
        seccion.setVacantesTotales(20);
        seccion.setVacantesDisponibles(20);

        periodo = new PeriodoAcademico();
        periodo.setIdPeriodo(2);
        periodo.setNombrePeriodo("Bimestre 1");
        periodo.setFechaInicio(LocalDate.of(2026, 3, 1));
        periodo.setFechaFin(LocalDate.of(2026, 5, 31));

        curso = new Curso();
        curso.setIdCurso(3);
        curso.setNombreCurso("Matemática");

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
    }

    private NotaForm form(BigDecimal nota) {
        NotaForm form = new NotaForm();
        form.setSeccionId(1);
        form.setPeriodoId(2);
        form.setCursoId(3);
        Map<Integer, BigDecimal> notas = new LinkedHashMap<>();
        notas.put(10, nota);
        form.setNotas(notas);
        return form;
    }

    private void stubDatosBase() {
        when(seccionRepository.findById(1)).thenReturn(Optional.of(seccion));
        when(periodoRepository.findById(2)).thenReturn(Optional.of(periodo));
        when(periodoService.periodoAnualPara(periodo)).thenReturn(periodo);
        when(cursoRepository.findById(3)).thenReturn(Optional.of(curso));
        when(matriculaRepository
                .findBySeccion_IdSeccionAndPeriodo_IdPeriodoAndEstadoInOrderByEstudiante_ApellidosAsc(
                        eq(1), eq(2), anyCollection()))
                .thenReturn(List.of(matricula));
    }

    @Test
    void rechazaNotaFueraDeRango() {
        stubDatosBase();

        assertThatThrownBy(() -> service.guardar(form(new BigDecimal("21")), docente))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("0 y 20");
        verify(notaRepository, never()).save(any(Nota.class));
        verify(alertaService, never()).evaluarRiesgoAcademico(any(), any());
    }

    @Test
    void guardaNotaValidaYEvaluarAlerta() {
        stubDatosBase();
        when(notaRepository.findByMatricula_IdMatriculaAndCurso_IdCursoAndPeriodo_IdPeriodo(10, 3, 2))
                .thenReturn(Optional.empty());
        when(notaRepository.save(any(Nota.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.guardar(form(new BigDecimal("15")), docente);

        verify(notaRepository).save(any(Nota.class));
        verify(alertaService).evaluarRiesgoAcademico(10, 2);
    }

    @Test
    void rechazaRegistroSiUsuarioNoEsDocente() {
        Rol rol = new Rol();
        rol.setNombreRol("DIRECTIVO");
        Usuario directivo = new Usuario();
        directivo.setIdUsuario(7);
        directivo.setRol(rol);

        assertThatThrownBy(() -> service.guardar(form(new BigDecimal("15")), directivo))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("docente");
        verify(notaRepository, never()).save(any(Nota.class));
    }

    @Test
    void promedioRedondeaADosDecimales() {
        when(notaRepository.promedio(10, 2)).thenReturn(14.666);

        assertThat(service.promedio(10, 2)).isEqualByComparingTo("14.67");
    }

    @Test
    void promedioSinNotasDevuelveNull() {
        when(notaRepository.promedio(10, 2)).thenReturn(null);

        assertThat(service.promedio(10, 2)).isNull();
    }
}
