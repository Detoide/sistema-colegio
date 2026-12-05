package com.primeschool.matricula.security;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.security.authentication.event.AbstractAuthenticationFailureEvent;
import org.springframework.security.authentication.event.AuthenticationSuccessEvent;
import org.springframework.stereotype.Component;

/**
 * Registra en el log los intentos de inicio de sesión exitosos y fallidos.
 */
@Component
public class AuthenticationEventListener {

    private static final Logger log = LoggerFactory.getLogger(AuthenticationEventListener.class);

    /**
     * Registra un inicio de sesión exitoso.
     *
     * @param event evento de autenticación exitosa
     */
    @EventListener
    public void onSuccess(AuthenticationSuccessEvent event) {
        log.info("Inicio de sesión exitoso: usuario={}", event.getAuthentication().getName());
    }

    /**
     * Registra un inicio de sesión fallido.
     *
     * @param event evento de autenticación fallida
     */
    @EventListener
    public void onFailure(AbstractAuthenticationFailureEvent event) {
        log.warn("Inicio de sesión fallido: usuario={}, motivo={}",
                event.getAuthentication().getName(), event.getException().getMessage());
    }
}
