package com.example.Evidencije.repository;

import com.example.Evidencije.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    boolean existsByItemId(Long itemId);
}