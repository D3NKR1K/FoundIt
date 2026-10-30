package com.foundit.backend.notification.repository;

import com.foundit.backend.notification.entity.Notification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface NotificationRepository extends JpaRepository<Notification, UUID> {
    @EntityGraph(attributePaths = {"match"})
    Page<Notification> findByRecipientId(UUID recipientId, Pageable pageable);

    @EntityGraph(attributePaths = {"match"})
    Page<Notification> findByRecipientIdAndIsRead(UUID recipientId, boolean isRead, Pageable pageable);

    @Query("SELECT n FROM Notification n WHERE n.id = :id AND n.recipient.id = :userId")
    Optional<Notification> findByIdAndRecipientId(@Param("id") UUID id, @Param("userId") UUID userId);

    int countByRecipientIdAndIsReadFalse(UUID recipientId);

    @Modifying
    @Query("""
    UPDATE Notification n SET n.isRead = true
    WHERE n.recipient.id = :userId AND n.isRead = false
    """)
    int markAllAsReadByRecipientId(@Param("userId") UUID userId);
}

