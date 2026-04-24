package com.meditrack.notification.entity;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.index.Indexed;

import java.time.LocalDateTime;

@Document(collection = "notifications")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Notification {

    @Id
    private String id;

    @Indexed
    private Long patientId;

    private String patientEmail;
    private String patientName;

    private String eventType;       // PATIENT_REGISTERED, APPOINTMENT_BOOKED, etc.
    private String title;
    private String message;
    private String channel;         // EMAIL, SMS, PUSH (simulated here)

    private boolean sent;
    private String errorMessage;

    private LocalDateTime createdAt;
    private LocalDateTime sentAt;
}
