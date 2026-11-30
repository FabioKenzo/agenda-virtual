package br.com.kenzowebstudio.agenda_virtual.service;

import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import br.com.kenzowebstudio.agenda_virtual.dto.NotificationCountResponse;
import br.com.kenzowebstudio.agenda_virtual.dto.NotificationResponse;
import br.com.kenzowebstudio.agenda_virtual.exception.ResourceNotFoundException;
import br.com.kenzowebstudio.agenda_virtual.model.Announcement;
import br.com.kenzowebstudio.agenda_virtual.model.Event;
import br.com.kenzowebstudio.agenda_virtual.model.Notification;
import br.com.kenzowebstudio.agenda_virtual.model.NotificationType;
import br.com.kenzowebstudio.agenda_virtual.model.User;
import br.com.kenzowebstudio.agenda_virtual.repository.NotificationRepository;
import br.com.kenzowebstudio.agenda_virtual.repository.UserRepository;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;

    public NotificationService(
            NotificationRepository notificationRepository,
            UserRepository userRepository) {

        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public Page<NotificationResponse> findAll(
            Long userId,
            boolean somenteNaoLidas,
            Pageable pageable) {

        Page<Notification> notifications = somenteNaoLidas
                ? notificationRepository
                        .findByUserIdAndLidaFalseOrderByCreatedAtDescIdDesc(
                                userId, pageable)
                : notificationRepository
                        .findByUserIdOrderByCreatedAtDescIdDesc(
                                userId, pageable);

        return notifications.map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public NotificationCountResponse countUnread(Long userId) {

        long count = notificationRepository.countByUserIdAndLidaFalse(userId);

        return new NotificationCountResponse(count);
    }

    @Transactional
    public NotificationResponse markAsRead(Long notificationId, Long userId) {

        Notification notification = notificationRepository
                .findByIdAndUserId(notificationId, userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Notificação não encontrada!"));

        notification.marcarComoLida();

        return toResponse(notification);
    }

    @Transactional
    public void markAllAsRead(Long userId) {
        notificationRepository.markAllAsRead(userId);
    }

    @Transactional
    public void notifyEvent(Event event) {

        List<User> responsaveis;

        if (Boolean.TRUE.equals(event.getParaTodos())) {
            responsaveis = userRepository.findAllActiveResponsaveis();
        } else {
            if (event.getTurmas() == null || event.getTurmas().isEmpty()) {
                return;
            }

            responsaveis = userRepository
                    .findActiveResponsaveisByTurmas(event.getTurmas());
        }

        List<Notification> notifications = responsaveis.stream()
                .map(user -> Notification.builder()
                        .user(user)
                        .tipo(NotificationType.EVENTO)
                        .referenciaId(event.getId())
                        .titulo("Novo evento: " + event.getTitulo())
                        .mensagem("Um novo evento foi publicado na agenda escolar.")
                        .build())
                .toList();

        notificationRepository.saveAll(notifications);
    }

    @Transactional
    public void notifyAnnouncement(Announcement announcement) {

        List<User> responsaveis = userRepository.findAllActiveResponsaveis();

        List<Notification> notifications = responsaveis.stream()
                .map(user -> Notification.builder()
                        .user(user)
                        .tipo(NotificationType.COMUNICADO)
                        .referenciaId(announcement.getId())
                        .titulo("Novo comunicado: " + announcement.getTitulo())
                        .mensagem("Um novo comunicado foi publicado pela escola.")
                        .build())
                .toList();

        notificationRepository.saveAll(notifications);
    }

    private NotificationResponse toResponse(Notification notification) {

        return new NotificationResponse(
                notification.getId(),
                notification.getTipo(),
                notification.getReferenciaId(),
                notification.getTitulo(),
                notification.getMensagem(),
                notification.getLida(),
                notification.getCreatedAt(),
                notification.getReadAt());
    }
}
