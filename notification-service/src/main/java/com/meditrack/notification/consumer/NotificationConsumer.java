package com.meditrack.notification.consumer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.meditrack.notification.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationConsumer {

    private final NotificationService notificationService;
    private final ObjectMapper objectMapper;

    @KafkaListener(topics = "patient-events", groupId = "notification-service-group")
    public void consumePatientEvent(String message) {

        try {
            
            Map<?, ?> event = objectMapper.readValue(message, Map.class);

            String eventType = (String) event.get("eventType");
            Long patientId = Long.valueOf(event.get("patientId").toString());
            String patientName = (String) event.get("patientName");
            String email = (String) event.get("email");

            String title = switch (eventType) {
                case "REGISTERED" -> "Welcome to MediTrack Pro!";
                case "UPDATED"    -> "Your profile has been updated";
                case "DEACTIVATED" -> "Account status changed";
                default -> "MediTrack Notification";
            };

            String body = switch (eventType) {
                case "REGISTERED" -> "Dear " + patientName + ", your account has been successfully created. Welcome!";
                case "UPDATED"    -> "Dear " + patientName + ", your profile details have been updated successfully.";
                case "DEACTIVATED" -> "Dear " + patientName + ", your account has been deactivated. Contact support if this is an error.";
                default -> "You have a new notification from MediTrack Pro.";
            };

            notificationService.createAndSend(patientId, email, patientName, eventType, title, body);

        } catch (Exception e) {
            log.error("Error processing patient event: {}", e.getMessage(), e);
        }
    }

    @KafkaListener(topics = "appointment-events", groupId = "notification-service-group")
    public void consumeAppointmentEvent(String message) {
        try {
            Map<?, ?> event = objectMapper.readValue(message, Map.class);
            String eventType = (String) event.get("eventType");
            Long patientId = Long.valueOf(event.get("patientId").toString());
            String patientName = (String) event.get("patientName");
            String email = (String) event.get("patientEmail");
            String doctorName = (String) event.get("doctorName");
            String appointmentTime = event.get("appointmentDateTime") != null
                    ? event.get("appointmentDateTime").toString() : "N/A";

            String title = switch (eventType) {
                case "BOOKED"     -> "Appointment Booked Successfully";
                case "CONFIRMED"  -> "Appointment Confirmed";
                case "CANCELLED"  -> "Appointment Cancelled";
                case "COMPLETED"  -> "Appointment Completed";
                default           -> "Appointment Update";
            };

            String body = switch (eventType) {
                case "BOOKED"    -> String.format("Dear %s, your appointment with Dr. %s is scheduled for %s.",
                        patientName, doctorName, appointmentTime);
                case "CONFIRMED" -> String.format("Dear %s, your appointment with Dr. %s has been confirmed.",
                        patientName, doctorName);
                case "CANCELLED" -> String.format("Dear %s, your appointment with Dr. %s has been cancelled.",
                        patientName, doctorName);
                case "COMPLETED" -> String.format("Dear %s, your appointment with Dr. %s is complete. We hope you're well.",
                        patientName, doctorName);
                default          -> "Your appointment status has been updated.";
            };

            notificationService.createAndSend(patientId, email, patientName, eventType, title, body);

        } catch (Exception e) {
            log.error("Error processing appointment event: {}", e.getMessage(), e);
        }
    }

    @KafkaListener(topics = "diagnosis-events", groupId = "notification-service-group")
    public void consumeDiagnosisEvent(String message) {
        try {
            Map<?, ?> event = objectMapper.readValue(message, Map.class);
            String urgencyLevel = (String) event.get("urgencyLevel");
            Long patientId = Long.valueOf(event.get("patientId").toString());
            String patientName = (String) event.get("patientName");

            String title = "CRITICAL" .equals(urgencyLevel)
                    ? "⚠️ URGENT: Critical Symptoms Detected"
                    : "AI Diagnosis Report Ready";

            String body = "CRITICAL".equals(urgencyLevel)
                    ? String.format("Dear %s, our AI system detected potentially critical symptoms. Please seek immediate medical attention.", patientName)
                    : String.format("Dear %s, your AI-assisted symptom analysis report is ready. Please review it with your doctor.", patientName);

            // For CRITICAL cases, we'd ideally also send SMS — extensible here
            notificationService.createAndSend(patientId, null, patientName, "DIAGNOSIS_COMPLETED", title, body);

        } catch (Exception e) {
            log.error("Error processing diagnosis event: {}", e.getMessage(), e);
        }
    }
}
