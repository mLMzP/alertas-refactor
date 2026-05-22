package com.lm2a.alertas.services;

import com.lm2a.alertas.dtos.NotificacionDTO;
import com.lm2a.alertas.entities.Alerta;
import com.lm2a.alertas.entities.Tarea;
import jakarta.mail.internet.MimeMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.format.DateTimeFormatter;

@Service
@Slf4j
public class NotificacionService {
    
    @Autowired
    private JavaMailSender mailSender;
    
    @Autowired
    private SimpMessagingTemplate messagingTemplate;
    
    @Value("${app.notification.email.from}")
    private String emailFrom;
    
    @Value("${app.notification.email.enabled:true}")
    private boolean emailEnabled;
    
    @Value("${app.notification.websocket.enabled:true}")
    private boolean websocketEnabled;
    
    /**
     * Envía notificación por múltiples canales de forma ASÍNCRONA
     */
    public void enviarNotificacion(Alerta alerta) {
        log.info("Enviando notificación para alerta {} a usuario {}", 
                 alerta.getId(), alerta.getDestinatario().getNombre());
        
        // Notificación por email (asíncrono)
        if (emailEnabled) {
            enviarEmailAsync(alerta);
        }
        
        // Notificación en tiempo real por WebSocket (síncrono, es rápido)
        if (websocketEnabled) {
            enviarWebSocket(alerta);
        }
        
        // Aquí puedes agregar otros canales: SMS, Push notifications, Slack, etc.
    }
    
    /**
     * Envía email de forma ASÍNCRONA para no bloquear
     */
    @Async("taskExecutor")
    public void enviarEmailAsync(Alerta alerta) {
        log.info("Thread [{}] - Enviando email asíncrono", Thread.currentThread().getName());
        enviarEmail(alerta);
    }
    
    private void enviarEmail(Alerta alerta) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            
            helper.setFrom(emailFrom);
            helper.setTo(alerta.getDestinatario().getEmail());
            helper.setSubject(construirAsuntoEmail(alerta));
            helper.setText(construirCuerpoEmail(alerta), true);
            
            mailSender.send(message);
            log.info("Email enviado a {}", alerta.getDestinatario().getEmail());
        } catch (Exception e) {
            log.error("Error al enviar email para alerta {}: {}", alerta.getId(), e.getMessage());
        }
    }
    
    private String construirAsuntoEmail(Alerta alerta) {
        String prioridad = alerta.getNivelEscalamiento() > 0 ? "[URGENTE] " : "";
        
        return switch (alerta.getTipo()) {
            case TAREA_ASIGNADA -> prioridad + "Nueva tarea asignada";
            case TAREA_PROXIMA_VENCER -> prioridad + "Tarea próxima a vencer";
            case TAREA_VENCIDA -> prioridad + "Tarea VENCIDA";
            case TAREA_ESCALADA -> "[ESCALAMIENTO NIVEL " + alerta.getNivelEscalamiento() + "] Tarea vencida requiere atención";
        };
    }
    
    private String construirCuerpoEmail(Alerta alerta) {
        StringBuilder html = new StringBuilder();
        html.append("<html><body>");
        html.append("<h2>").append(construirAsuntoEmail(alerta)).append("</h2>");
        html.append("<p>").append(alerta.getMensaje()).append("</p>");
        html.append("<hr>");
        html.append("<h3>Detalles de la Tarea:</h3>");
        html.append("<ul>");
        html.append("<li><strong>Título:</strong> ").append(alerta.getTarea().getTitulo()).append("</li>");
        html.append("<li><strong>Descripción:</strong> ").append(alerta.getTarea().getDescripcion()).append("</li>");
        html.append("<li><strong>Fecha límite:</strong> ").append(
            alerta.getTarea().getFechaLimite().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))
        ).append("</li>");
        html.append("<li><strong>Estado:</strong> ").append(alerta.getTarea().getEstado()).append("</li>");
        
        if (alerta.getNivelEscalamiento() > 0) {
            html.append("<li><strong>Asignado originalmente a:</strong> ")
                .append(alerta.getTarea().getAsignadoA().getNombre()).append("</li>");
        }
        
        html.append("</ul>");
        html.append("<p><a href=\"").append(construirUrlTarea(alerta.getTarea()))
            .append("\">Ver tarea</a></p>");
        html.append("</body></html>");
        
        return html.toString();
    }
    
    private void enviarWebSocket(Alerta alerta) {
        try {
            NotificacionDTO dto = new NotificacionDTO(
                alerta.getId(),
                alerta.getTipo(),
                alerta.getMensaje(),
                alerta.getTarea().getId(),
                alerta.getTarea().getTitulo(),
                alerta.getNivelEscalamiento(),
                alerta.getFechaCreacion()
            );
            
            // Enviar a canal específico del usuario
            String destination = "/topic/alertas/" + alerta.getDestinatario().getId();
            messagingTemplate.convertAndSend(destination, dto);
            
            log.info("Notificación WebSocket enviada a {}", destination);
        } catch (Exception e) {
            log.error("Error al enviar WebSocket para alerta {}: {}", alerta.getId(), e.getMessage());
        }
    }
    
    private String construirUrlTarea(Tarea tarea) {
        // Construir URL al frontend
        return "https://tu-aplicacion.com/tareas/" + tarea.getId();
    }
}