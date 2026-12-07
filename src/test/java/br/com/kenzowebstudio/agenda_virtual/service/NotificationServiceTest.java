
package br.com.kenzowebstudio.agenda_virtual.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anySet;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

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

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

        @Mock
        private NotificationRepository notificationRepository;

        @Mock
        private UserRepository userRepository;

        @InjectMocks
        private NotificationService notificationService;

        // CONSULTAS

        @Test
        void deveListarNotificacoesDoResponsavel() {

                // Arrange
                Long userId = 10L;
                Pageable pageable = PageRequest.of(0, 10);

                Notification notification = criarNotificacao(1L, userId);

                when(notificationRepository
                                .findByUserIdOrderByCreatedAtDescIdDesc(userId, pageable))
                                .thenReturn(new PageImpl<>(List.of(notification)));

                // Act
                Page<NotificationResponse> response = notificationService.findAll(userId, false, pageable);

                // Assert
                assertEquals(1, response.getTotalElements());
                assertEquals(1L, response.getContent().get(0).id());
                assertEquals(NotificationType.EVENTO,
                                response.getContent().get(0).tipo());

                verify(notificationRepository)
                                .findByUserIdOrderByCreatedAtDescIdDesc(userId, pageable);
        }

        @Test
        void deveListarSomenteNotificacoesNaoLidas() {

                // Arrange
                Long userId = 10L;
                Pageable pageable = PageRequest.of(0, 10);

                Notification notification = criarNotificacao(1L, userId);

                when(notificationRepository
                                .findByUserIdAndLidaFalseOrderByCreatedAtDescIdDesc(
                                                userId, pageable))
                                .thenReturn(new PageImpl<>(List.of(notification)));

                // Act
                Page<NotificationResponse> response = notificationService.findAll(userId, true, pageable);

                // Assert
                assertEquals(1, response.getTotalElements());
                assertFalse(response.getContent().get(0).lida());

                verify(notificationRepository)
                                .findByUserIdAndLidaFalseOrderByCreatedAtDescIdDesc(
                                                userId, pageable);
        }

        @Test
        void deveContarNotificacoesNaoLidas() {

                // Arrange
                Long userId = 10L;

                when(notificationRepository.countByUserIdAndLidaFalse(userId))
                                .thenReturn(3L);

                // Act
                NotificationCountResponse response = notificationService.countUnread(userId);

                // Assert
                assertEquals(3L, response.naoLidas());

                verify(notificationRepository)
                                .countByUserIdAndLidaFalse(userId);
        }

        // MARCAR COMO LIDA

        @Test
        void deveMarcarNotificacaoComoLida() {

                // Arrange
                Long userId = 10L;
                Long notificationId = 1L;

                Notification notification = criarNotificacao(notificationId, userId);

                when(notificationRepository.findByIdAndUserId(
                                notificationId, userId))
                                .thenReturn(Optional.of(notification));

                // Act
                NotificationResponse response = notificationService.markAsRead(notificationId, userId);

                // Assert
                assertTrue(response.lida());
                assertNotNull(response.readAt());
                assertTrue(notification.getLida());

                verify(notificationRepository)
                                .findByIdAndUserId(notificationId, userId);
        }

        @Test
        void naoDeveMarcarNotificacaoDeOutroResponsavelComoLida() {

                // Arrange
                Long notificationId = 1L;
                Long outroResponsavelId = 20L;

                when(notificationRepository.findByIdAndUserId(
                                notificationId, outroResponsavelId))
                                .thenReturn(Optional.empty());

                // Act
                assertThrows(
                                ResourceNotFoundException.class,
                                () -> notificationService.markAsRead(
                                                notificationId, outroResponsavelId));

                // Assert
                verify(notificationRepository)
                                .findByIdAndUserId(notificationId, outroResponsavelId);
        }

        @Test
        void deveMarcarTodasNotificacoesComoLidas() {

                // Arrange
                Long userId = 10L;

                // Act
                notificationService.markAllAsRead(userId);

                // Assert
                verify(notificationRepository, times(1))
                                .markAllAsRead(userId);

                verifyNoMoreInteractions(notificationRepository);
        }

        // NOTIFICACOES DE EVENTOS

        @Test
        void deveNotificarTodosResponsaveisQuandoEventoForParaTodos() {

                // Arrange
                User maria = criarResponsavel(10L);
                User joao = criarResponsavel(20L);

                Event event = Event.builder()
                                .id(100L)
                                .titulo("Festa da Escola")
                                .paraTodos(true)
                                .build();

                when(userRepository.findAllActiveResponsaveis())
                                .thenReturn(List.of(maria, joao));

                // Act
                notificationService.notifyEvent(event);

                // Assert
                List<Notification> notifications = capturarNotificacoesSalvas();

                assertEquals(2, notifications.size());

                assertEquals(10L, notifications.get(0).getUser().getId());
                assertEquals(20L, notifications.get(1).getUser().getId());

                assertEquals(NotificationType.EVENTO,
                                notifications.get(0).getTipo());

                assertEquals(100L, notifications.get(0).getReferenciaId());

                assertEquals("Novo evento: Festa da Escola",
                                notifications.get(0).getTitulo());

                verify(userRepository).findAllActiveResponsaveis();

                verify(userRepository, never())
                                .findActiveResponsaveisByTurmas(anySet());
        }

        @Test
        void deveNotificarSomenteResponsaveisDasTurmasSelecionadas() {

                // Arrange
                Set<String> turmas = Set.of("G1", "G2");

                User maria = criarResponsavel(10L);
                User joao = criarResponsavel(20L);

                Event event = Event.builder()
                                .id(101L)
                                .titulo("Reunião de Pais")
                                .paraTodos(false)
                                .turmas(turmas)
                                .build();

                when(userRepository.findActiveResponsaveisByTurmas(turmas))
                                .thenReturn(List.of(maria, joao));

                // Act
                notificationService.notifyEvent(event);

                // Assert
                List<Notification> notifications = capturarNotificacoesSalvas();

                assertEquals(2, notifications.size());

                assertEquals(10L, notifications.get(0).getUser().getId());
                assertEquals(20L, notifications.get(1).getUser().getId());

                assertEquals(101L, notifications.get(0).getReferenciaId());

                verify(userRepository)
                                .findActiveResponsaveisByTurmas(turmas);

                verify(userRepository, never())
                                .findAllActiveResponsaveis();
        }

        @Test
        void naoDeveGerarNotificacoesQuandoEventoNaoTiverTurmas() {

                // Arrange
                Event event = Event.builder()
                                .id(102L)
                                .titulo("Evento sem turmas")
                                .paraTodos(false)
                                .turmas(Set.of())
                                .build();

                // Act
                notificationService.notifyEvent(event);

                // Assert
                verifyNoInteractions(userRepository);
                verifyNoInteractions(notificationRepository);
        }

        @Test
        void naoDeveGerarNotificacoesQuandoNaoExistiremDestinatarios() {

                // Arrange
                Event event = Event.builder()
                                .id(103L)
                                .titulo("Evento geral")
                                .paraTodos(true)
                                .build();

                when(userRepository.findAllActiveResponsaveis())
                                .thenReturn(List.of());

                // Act
                notificationService.notifyEvent(event);

                // Assert
                verify(userRepository).findAllActiveResponsaveis();

                verify(notificationRepository).saveAll(
                                argThat(notifications -> !notifications.iterator().hasNext()));
        }

        // NOTIFICACOES DE COMUNICADOS

        @Test
        void deveNotificarTodosResponsaveisQuandoComunicadoForPublicado() {

                // Arrange
                User maria = criarResponsavel(10L);
                User joao = criarResponsavel(20L);

                Announcement announcement = Announcement.builder()
                                .id(200L)
                                .titulo("Aviso importante")
                                .ativo(true)
                                .build();

                when(userRepository.findAllActiveResponsaveis())
                                .thenReturn(List.of(maria, joao));

                // Act
                notificationService.notifyAnnouncement(announcement);

                // Assert
                List<Notification> notifications = capturarNotificacoesSalvas();

                assertEquals(2, notifications.size());

                assertEquals(NotificationType.COMUNICADO,
                                notifications.get(0).getTipo());

                assertEquals(200L, notifications.get(0).getReferenciaId());

                assertEquals("Novo comunicado: Aviso importante",
                                notifications.get(0).getTitulo());

                assertEquals(10L, notifications.get(0).getUser().getId());
                assertEquals(20L, notifications.get(1).getUser().getId());

                verify(userRepository).findAllActiveResponsaveis();
        }

        @Test
        void naoDeveGerarNotificacoesDeComunicadoSemDestinatarios() {

                // Arrange
                Announcement announcement = Announcement.builder()
                                .id(201L)
                                .titulo("Comunicado")
                                .ativo(true)
                                .build();

                when(userRepository.findAllActiveResponsaveis())
                                .thenReturn(List.of());

                // Act
                notificationService.notifyAnnouncement(announcement);

                // Assert
                verify(userRepository).findAllActiveResponsaveis();

                verify(notificationRepository).saveAll(
                                argThat(notifications -> !notifications.iterator().hasNext()));
        }

        // METODOS AUXILIARES

        private User criarResponsavel(Long id) {

                return User.builder()
                                .id(id)
                                .nome("Responsável Teste")
                                .build();
        }

        private Notification criarNotificacao(Long id, Long userId) {

                return Notification.builder()
                                .id(id)
                                .user(criarResponsavel(userId))
                                .tipo(NotificationType.EVENTO)
                                .referenciaId(100L)
                                .titulo("Novo evento")
                                .mensagem("Um novo evento foi publicado.")
                                .lida(false)
                                .createdAt(LocalDateTime.now())
                                .build();
        }

        @SuppressWarnings({ "rawtypes", "unchecked" })
        private List<Notification> capturarNotificacoesSalvas() {

                ArgumentCaptor<List> captor = ArgumentCaptor.forClass(List.class);

                verify(notificationRepository).saveAll(captor.capture());

                return (List<Notification>) captor.getValue();
        }
}
