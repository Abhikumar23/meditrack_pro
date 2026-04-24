package com.meditrack.diagnosis.kafka;

import lombok.*;

import java.io.Serializable;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DiagnosisEvent implements Serializable {
    private String reportId;
    private Long patientId;
    private String patientName;
    private String urgencyLevel;
    private String eventType;   // DIAGNOSIS_COMPLETED, CRITICAL_ALERT
    private LocalDateTime occurredAt;
}
