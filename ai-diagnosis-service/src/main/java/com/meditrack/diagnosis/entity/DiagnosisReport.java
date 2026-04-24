package com.meditrack.diagnosis.entity;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.index.Indexed;

import java.time.LocalDateTime;
import java.util.List;

@Document(collection = "diagnosis_reports")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DiagnosisReport {

    @Id
    private String id;

    @Indexed
    private Long patientId;

    private String patientName;

    @Indexed
    private Long appointmentId;    // optional: linked appointment

    private List<String> reportedSymptoms;

    private String patientAge;
    private String patientGender;
    private String existingConditions;
    private String currentMedications;

    // AI-generated fields
    private String aiAnalysis;
    private List<String> possibleConditions;
    private String urgencyLevel;          // LOW, MEDIUM, HIGH, CRITICAL
    private List<String> recommendedTests;
    private String lifestyleAdvice;
    private String disclaimer;

    private DiagnosisStatus status;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
