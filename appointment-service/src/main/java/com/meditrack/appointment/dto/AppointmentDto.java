package com.meditrack.appointment.dto;

import com.meditrack.appointment.entity.AppointmentStatus;
import com.meditrack.appointment.entity.AppointmentType;
import jakarta.validation.constraints.*;
import lombok.*;

import java.time.LocalDateTime;

public class AppointmentDto {

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CreateRequest {

        @NotNull(message = "Patient ID is required")
        private Long patientId;

        @NotBlank(message = "Patient name is required")
        private String patientName;

        @Email @NotBlank
        private String patientEmail;

        @NotNull(message = "Doctor ID is required")
        private Long doctorId;

        @NotBlank(message = "Doctor name is required")
        private String doctorName;

        @NotBlank(message = "Specialization is required")
        private String specialization;

        @NotNull(message = "Appointment date and time is required")
        @Future(message = "Appointment must be in the future")
        private LocalDateTime appointmentDateTime;

        @NotNull @Min(15) @Max(120)
        private Integer durationMinutes;

        @NotNull(message = "Appointment type is required")
        private AppointmentType type;

        @NotBlank(message = "Reason for visit is required")
        private String reasonForVisit;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class UpdateStatusRequest {
        @NotNull(message = "Status is required")
        private AppointmentStatus status;
        private String doctorNotes;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Response {
        private Long id;
        private Long patientId;
        private String patientName;
        private String patientEmail;
        private Long doctorId;
        private String doctorName;
        private String specialization;
        private LocalDateTime appointmentDateTime;
        private Integer durationMinutes;
        private AppointmentStatus status;
        private AppointmentType type;
        private String reasonForVisit;
        private String doctorNotes;
        private String meetingLink;
        private LocalDateTime createdAt;
    }
}
