package com.meditrack.patient.dto;

import com.meditrack.patient.entity.Gender;
import com.meditrack.patient.entity.PatientStatus;
import jakarta.validation.constraints.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class PatientDto {

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CreateRequest {
        @NotBlank(message = "Full name is required")
        private String fullName;

        @Email(message = "Valid email required")
        @NotBlank
        private String email;

        @NotBlank(message = "Phone is required")
        private String phone;

        @NotNull(message = "Date of birth is required")
        @Past(message = "Date of birth must be in the past")
        private LocalDate dateOfBirth;

        @NotNull(message = "Gender is required")
        private Gender gender;

        private String bloodGroup;
        private String allergies;
        private String chronicConditions;
        private String emergencyContactName;
        private String emergencyContactPhone;

        @NotBlank(message = "Address is required")
        private String address;

        private Long authUserId;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class UpdateRequest {
        private String phone;
        private String bloodGroup;
        private String allergies;
        private String chronicConditions;
        private String emergencyContactName;
        private String emergencyContactPhone;
        private String address;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Response {
        private Long id;
        private String fullName;
        private String email;
        private String phone;
        private LocalDate dateOfBirth;
        private Gender gender;
        private String bloodGroup;
        private String allergies;
        private String chronicConditions;
        private String emergencyContactName;
        private String emergencyContactPhone;
        private String address;
        private PatientStatus status;
        private LocalDateTime registeredAt;
    }
}
