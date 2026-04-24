package com.meditrack.patient.kafka;

import lombok.*;

import java.io.Serializable;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PatientEvent implements Serializable {
    private Long patientId;
    private String patientName;
    private String email;
    private String eventType;   // REGISTERED, UPDATED, DEACTIVATED
    private LocalDateTime occurredAt;
}
