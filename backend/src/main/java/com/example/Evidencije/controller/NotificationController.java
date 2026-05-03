package com.example.Evidencije.controller;

import com.example.Evidencije.dto.NotificationDto;
import com.example.Evidencije.service.NotificationService;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;

import com.example.Evidencije.dto.ExportNotificationDto;

@RestController
@RequestMapping("/notifications")
@CrossOrigin(origins = "*")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    public List<NotificationDto> getAll(@RequestParam(required = false) String sort) {
        return notificationService.getAllSorted(sort);
    }

    @PostMapping("/export/xls")
    public ResponseEntity<byte[]> exportFilteredNotificationsToXls(
            @RequestBody List<ExportNotificationDto> rows
    ) {
        byte[] file = notificationService.exportNotificationsToXls(rows);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=obavestenja.xls")
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(file);
    }

    @PostMapping("/regenerate")
    public String regenerate() {
        notificationService.deleteAll();
        notificationService.generateNotifications();
        return "Notifications regenerated";
    }
}