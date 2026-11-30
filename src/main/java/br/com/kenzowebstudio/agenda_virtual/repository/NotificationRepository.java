package br.com.kenzowebstudio.agenda_virtual.repository;

import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import br.com.kenzowebstudio.agenda_virtual.model.Notification;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface NotificationRepository
                extends JpaRepository<Notification, Long> {

        Page<Notification> findByUserIdOrderByCreatedAtDescIdDesc(
                        Long userId,
                        Pageable pageable);

        Page<Notification> findByUserIdAndLidaFalseOrderByCreatedAtDescIdDesc(
                        Long userId,
                        Pageable pageable);

        long countByUserIdAndLidaFalse(Long userId);

        Optional<Notification> findByIdAndUserId(
                        Long id,
                        Long userId);

        @Modifying(clearAutomatically = true, flushAutomatically = true)
        @Query("""
                        UPDATE Notification n
                        SET n.lida = true,
                            n.readAt = CURRENT_TIMESTAMP
                        WHERE n.user.id = :userId
                          AND n.lida = false
                        """)
        int markAllAsRead(Long userId);

}
