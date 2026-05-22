package com.lm2a.alertas.controladores;

import com.lm2a.alertas.dtos.NotificacionDTO;
import com.lm2a.alertas.entities.enums.Rol;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.SendTo;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;


@Slf4j
@Controller
public class WebSocketController {
    
    @Autowired
    private SimpMessagingTemplate messagingTemplate;
    
/*    *//**
     * Envía una notificación a un usuario específico
     *//*
    public void enviarNotificacionAUsuario(Long usuarioId, NotificacionDTO notificacion) {
        String destination = "/topic/alertas/" + usuarioId;
        messagingTemplate.convertAndSend(destination, notificacion);
    }
    
    *//**
     * Envía una notificación a todos los usuarios de un rol
     *//*
    public void enviarNotificacionARol(Rol rol, NotificacionDTO notificacion) {
        String destination = "/topic/alertas/rol/" + rol.name();
        messagingTemplate.convertAndSend(destination, notificacion);
    }*/


    @MessageMapping("/saludo") // Solo /saludo, NO /app/saludo
    @SendTo("/topic/alertas/")
    public String handleSaludo(String mensaje) {
        return "Hola: " + mensaje;
    }

    /**
     * Envía una notificación a un usuario específico
     *
     * @param usuarioId ID del usuario destinatario
     * @param notificacion DTO con los datos de la notificación
     */
    public void enviarNotificacionAUsuario(Long usuarioId, NotificacionDTO notificacion) {
        String destination = "/topic/alertas/" + usuarioId;

        try {
            messagingTemplate.convertAndSend(destination, notificacion);
            log.info("Notificación enviada a usuario {} en canal {}", usuarioId, destination);
        } catch (Exception e) {
            log.error("Error enviando notificación a usuario {}: {}", usuarioId, e.getMessage());
        }
    }

    /**
     * Envía una notificación a todos los usuarios de un rol específico
     *
     * @param rol Rol (A, B, C, D)
     * @param notificacion DTO con los datos de la notificación
     */
    public void enviarNotificacionARol(Rol rol, NotificacionDTO notificacion) {
        String destination = "/topic/alertas/rol/" + rol.name();

        try {
            messagingTemplate.convertAndSend(destination, notificacion);
            log.info("Notificación broadcast al rol {} en canal {}", rol, destination);
        } catch (Exception e) {
            log.error("Error enviando notificación al rol {}: {}", rol, e.getMessage());
        }
    }

    /**
     * Envía una notificación global a TODOS los usuarios conectados
     *
     * @param notificacion DTO con los datos de la notificación
     */
    public void enviarNotificacionGlobal(NotificacionDTO notificacion) {
        String destination = "/topic/global";

        try {
            messagingTemplate.convertAndSend(destination, notificacion);
            log.info("Notificación global enviada a {}", destination);
        } catch (Exception e) {
            log.error("Error enviando notificación global: {}", e.getMessage());
        }
    }

    /**
     * Envía una notificación a múltiples usuarios
     *
     * @param usuarioIds Lista de IDs de usuarios
     * @param notificacion DTO con los datos de la notificación
     */
    public void enviarNotificacionAVariosUsuarios(Iterable<Long> usuarioIds, NotificacionDTO notificacion) {
        usuarioIds.forEach(usuarioId -> {
            enviarNotificacionAUsuario(usuarioId, notificacion);
        });

        log.info("Notificaciones enviadas a múltiples usuarios");
    }
}