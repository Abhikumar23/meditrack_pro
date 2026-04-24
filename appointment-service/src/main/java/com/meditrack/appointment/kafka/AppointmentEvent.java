package com.meditrack.appointment.kafka;

import lombok.*;

import java.io.Serializable;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AppointmentEvent implements Serializable {
    private Long appointmentId;
    private Long patientId;
    private String patientName;
    private String patientEmail;
    private String doctorName;
    private String specialization;
    private LocalDateTime appointmentDateTime;
    private String eventType;  // BOOKED, CONFIRMED, CANCELLED, COMPLETED, REMINDER
    private LocalDateTime occurredAt;
}
