package com.meditrack.diagnosis.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.time.LocalDateTime;
import java.util.List;

public class DiagnosisDto {

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AnalysisRequest {

        @NotNull(message = "Patient ID is required")
        private Long patientId;

        @NotBlank(message = "Patient name is required")
        private String patientName;

        private Long appointmentId;

        @NotEmpty(message = "At least one symptom is required")
        private List<String> symptoms;

        @NotBlank(message = "Age is required")
        private String age;

        @NotBlank(message = "Gender is required")
        private String gender;

        private String existingConditions;
        private String currentMedications;
        private String additionalNotes;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Response {
        private String id;
        private Long patientId;
        private String patientName;
        private Long appointmentId;
        private List<String> reportedSymptoms;
        private String aiAnalysis;
        private List<String> possibleConditions;
        private String urgencyLevel;
        private List<String> recommendedTests;
        private String lifestyleAdvice;
        private String disclaimer;
        private String status;
        private LocalDateTime createdAt;
    }
}
