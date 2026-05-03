package com.example.Evidencije.service;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class NotificationStartupService implements CommandLineRunner {

    private final NotificationService notificationService;

    public NotificationStartupService(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @Override
    public void run(String... args) {
        try {
            notificationService.deleteAll();
            notificationService.generateNotifications();
            System.out.println("✅ Notifications regenerated on startup.");
        } catch (Exception e) {
            System.out.println("⚠️ Notifications regeneration failed on startup.");
            e.printStackTrace();
        }
    }
}