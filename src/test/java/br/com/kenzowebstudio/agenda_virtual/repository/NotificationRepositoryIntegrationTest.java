package br.com.kenzowebstudio.agenda_virtual.repository;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.test.context.ActiveProfiles;

import br.com.kenzowebstudio.agenda_virtual.model.Notification;
import br.com.kenzowebstudio.agenda_virtual.model.NotificationType;
import br.com.kenzowebstudio.agenda_virtual.model.Role;
import br.com.kenzowebstudio.agenda_virtual.model.User;
import jakarta.persistence.EntityManager;

@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class NotificationRepositoryIntegrationTest {

        @Autowired
        private NotificationRepository notificationRepository;

        @Autowired
        private EntityManager entityManager;

        @Test
        void deveMarcarSomenteNotificacoesDoResponsavelComoLidas() {

                // Arrange
                LocalDateTime agora = LocalDateTime.now();

                User responsavelA = User.builder()
                                .nome("Responsável A")
                                .email("responsavel.a.notificacao@teste.com")
                                .senha("senha-teste")
                                .role(Role.RESPONSAVEL)
                                .ativo(true)
                                .createdAt(agora)
                                .updatedAt(agora)
                                .build();

                User responsavelB = User.builder()
                                .nome("Responsável B")
                                .email("responsavel.b.notificacao@teste.com")
                                .senha("senha-teste")
                                .role(Role.RESPONSAVEL)
                                .ativo(true)
                                .createdAt(agora)
                                .updatedAt(agora)
                                .build();

                entityManager.persist(responsavelA);
                entityManager.persist(responsavelB);

                Notification primeira = criarNotificacao(responsavelA, 1L);
                Notification segunda = criarNotificacao(responsavelA, 2L);
                Notification outroResponsavel = criarNotificacao(responsavelB, 3L);

                LocalDateTime leituraAnterior = agora.minusDays(1)
                                .truncatedTo(ChronoUnit.MICROS);

                Notification jaLida = criarNotificacao(responsavelA, 4L);
                jaLida.setLida(true);
                jaLida.setReadAt(leituraAnterior);

                entityManager.persist(primeira);
                entityManager.persist(segunda);
                entityManager.persist(outroResponsavel);
                entityManager.persist(jaLida);

                entityManager.flush();
                entityManager.clear();

                // Act
                int atualizadas = notificationRepository
                                .markAllAsRead(responsavelA.getId());

                entityManager.clear();

                // Assert
                assertEquals(2, atualizadas);

                Notification primeiraAtualizada = entityManager.find(
                                Notification.class, primeira.getId());

                Notification segundaAtualizada = entityManager.find(
                                Notification.class, segunda.getId());

                Notification outraAtualizada = entityManager.find(
                                Notification.class, outroResponsavel.getId());

                Notification jaLidaAtualizada = entityManager.find(
                                Notification.class, jaLida.getId());

                // As notificações do responsável A foram atualizadas
                assertTrue(primeiraAtualizada.getLida());
                assertNotNull(primeiraAtualizada.getReadAt());

                assertTrue(segundaAtualizada.getLida());
                assertNotNull(segundaAtualizada.getReadAt());

                // A notificação do responsável B permanece não lida
                assertFalse(outraAtualizada.getLida());
                assertNull(outraAtualizada.getReadAt());

                // A notificação já lida mantém sua data original
                assertTrue(jaLidaAtualizada.getLida());
                assertEquals(leituraAnterior, jaLidaAtualizada.getReadAt());
        }

        private Notification criarNotificacao(User responsavel, Long referenciaId) {

                return Notification.builder()
                                .user(responsavel)
                                .tipo(NotificationType.EVENTO)
                                .referenciaId(referenciaId)
                                .titulo("Evento de teste")
                                .mensagem("Notificação criada para teste de integração.")
                                .build();
        }
}
