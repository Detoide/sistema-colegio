package com.primeschool.matricula.service.impl;

import com.primeschool.matricula.dto.UsuarioRequest;
import com.primeschool.matricula.exception.ReglaNegocioException;
import com.primeschool.matricula.model.entity.Rol;
import com.primeschool.matricula.model.entity.Usuario;
import com.primeschool.matricula.repository.RolRepository;
import com.primeschool.matricula.repository.UsuarioRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UsuarioServiceImplTest {

    @Mock
    private UsuarioRepository usuarioRepository;
    @Mock
    private RolRepository rolRepository;
    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UsuarioServiceImpl service;

    private UsuarioRequest request;

    @BeforeEach
    void setUp() {
        request = new UsuarioRequest();
        request.setNombres("  Nuevo  ");
        request.setApellidos("  Docente  ");
        request.setCorreo("  Nuevo.Docente@Colegio.Test  ");
        request.setPassword("secreto123");
        request.setRol("docente");
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void creaUsuarioConCorreoNormalizadoYClaveCifrada() {
        Rol rol = new Rol();
        rol.setIdRol(2);
        rol.setNombreRol("DOCENTE");

        when(usuarioRepository.existsByCorreo("nuevo.docente@colegio.test")).thenReturn(false);
        when(rolRepository.findByNombreRol("DOCENTE")).thenReturn(Optional.of(rol));
        when(passwordEncoder.encode("secreto123")).thenReturn("hash-bcrypt");
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(invocation -> {
            Usuario guardado = invocation.getArgument(0);
            guardado.setIdUsuario(7);
            return guardado;
        });

        Usuario creado = service.crear(request);

        assertThat(creado.getIdUsuario()).isEqualTo(7);
        assertThat(creado.getCorreo()).isEqualTo("nuevo.docente@colegio.test");
        assertThat(creado.getNombres()).isEqualTo("Nuevo");
        assertThat(creado.getApellidos()).isEqualTo("Docente");
        assertThat(creado.getContrasenaHash()).isEqualTo("hash-bcrypt");
        assertThat(creado.getRol().getNombreRol()).isEqualTo("DOCENTE");
        assertThat(creado.getActivo()).isTrue();
    }

    @Test
    void rechazaCorreoDuplicado() {
        when(usuarioRepository.existsByCorreo("nuevo.docente@colegio.test")).thenReturn(true);

        assertThatThrownBy(() -> service.crear(request))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("correo");
        verify(usuarioRepository, never()).save(any(Usuario.class));
    }

    @Test
    void rechazaRolNoPermitido() {
        request.setRol("APODERADO");
        when(usuarioRepository.existsByCorreo("nuevo.docente@colegio.test")).thenReturn(false);

        assertThatThrownBy(() -> service.crear(request))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("Rol no permitido");
        verify(usuarioRepository, never()).save(any(Usuario.class));
    }

    @Test
    void soloAdministradorPuedeCrearAdministrador() {
        request.setRol("ADMINISTRADOR");
        when(usuarioRepository.existsByCorreo("nuevo.docente@colegio.test")).thenReturn(false);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("docente@colegio.test", "x",
                        List.of(new SimpleGrantedAuthority("ROLE_DOCENTE"))));

        assertThatThrownBy(() -> service.crear(request))
                .isInstanceOf(AccessDeniedException.class);
        verify(usuarioRepository, never()).save(any(Usuario.class));
    }

    @Test
    void administradorPuedeCrearAdministrador() {
        request.setRol("ADMINISTRADOR");
        Rol rol = new Rol();
        rol.setIdRol(1);
        rol.setNombreRol("ADMINISTRADOR");

        when(usuarioRepository.existsByCorreo("nuevo.docente@colegio.test")).thenReturn(false);
        when(rolRepository.findByNombreRol("ADMINISTRADOR")).thenReturn(Optional.of(rol));
        when(passwordEncoder.encode("secreto123")).thenReturn("hash-bcrypt");
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(invocation -> invocation.getArgument(0));
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("admin@colegio.test", "x",
                        List.of(new SimpleGrantedAuthority("ROLE_ADMINISTRADOR"))));

        Usuario creado = service.crear(request);

        assertThat(creado.getRol().getNombreRol()).isEqualTo("ADMINISTRADOR");
        verify(usuarioRepository).save(any(Usuario.class));
    }
}
