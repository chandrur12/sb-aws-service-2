package com.example.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.service.SnsNotificationService;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final SnsNotificationService notificationService;

    public NotificationController(SnsNotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @PostMapping("/send")
    public ResponseEntity<String> triggerNotification(
            @RequestParam String message,
            @RequestParam(required = false, defaultValue = "Spring Boot Alert") String subject) {
        
        notificationService.sendNotification(message, subject);
        return ResponseEntity.ok("Notification sent successfully!");
    }
}
