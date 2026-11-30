package br.com.kenzowebstudio.agenda_virtual.dto;

import java.time.LocalDateTime;

import br.com.kenzowebstudio.agenda_virtual.model.NotificationType;

public record NotificationResponse(
        Long id,
        NotificationType tipo,
        Long referenciaId,
        String titulo,
        String mensagem,
        Boolean lida,
        LocalDateTime createdAt,
        LocalDateTime readAt) {
}
