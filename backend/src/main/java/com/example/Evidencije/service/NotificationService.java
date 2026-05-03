package com.example.Evidencije.service;

import com.example.Evidencije.dto.ExportNotificationDto;
import com.example.Evidencije.dto.NotificationDto;

import java.util.List;

public interface NotificationService {

    void generateNotifications();

    void deleteAll();

    List<NotificationDto> getAll();

    byte[] exportNotificationsToXls(List<ExportNotificationDto> rows);

    List<NotificationDto> getAllSorted(String sort);
}