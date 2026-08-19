package com.meditrack.notification.service;

import com.meditrack.notification.entity.Notification;
import com.meditrack.notification.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepository;

    public void createAndSend(Long patientId, String patientEmail, String patientName,
                               String eventType, String title, String message) {
        Notification notification = Notification.builder()
                .patientId(patientId)
                .patientEmail(patientEmail)
                .patientName(patientName)
                .eventType(eventType)
                .title(title)
                .message(message)
                .channel("EMAIL")
                .sent(false)
                .createdAt(LocalDateTime.now())
                .build();

        try {
            // Simulated email sending — replace with JavaMailSender / SendGrid in production
            simulateSend(notification);
            notification.setSent(true);
            notification.setSentAt(LocalDateTime.now());
            log.info("Notification sent: type={}, recipient={}", eventType, patientEmail);
        } catch (Exception e) {
            notification.setSent(false);
            notification.setErrorMessage(e.getMessage());
            log.error("Failed to send notification to {}: {}", patientEmail, e.getMessage());
        }

        notificationRepository.save(notification);
    }

    public List<Notification> getPatientNotifications(Long patientId) {
        
        return notificationRepository.findByPatientIdOrderByCreatedAtDesc(patientId);
    }

    private void simulateSend(Notification notification) {
        // In production: inject JavaMailSender or a messaging SDK here
        log.info("📧 [SIMULATED EMAIL] To: {} | Subject: {} | Body: {}",
                notification.getPatientEmail(),
                notification.getTitle(),
                notification.getMessage());
    }
}
