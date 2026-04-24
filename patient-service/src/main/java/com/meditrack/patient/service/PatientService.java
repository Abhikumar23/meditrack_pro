package com.meditrack.patient.service;

import com.meditrack.patient.dto.PatientDto;
import com.meditrack.patient.entity.Patient;
import com.meditrack.patient.entity.PatientStatus;
import com.meditrack.patient.exception.PatientNotFoundException;
import com.meditrack.patient.kafka.PatientEvent;
import com.meditrack.patient.kafka.PatientEventProducer;
import com.meditrack.patient.repository.PatientRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class PatientService {

    private final PatientRepository patientRepository;
    private final PatientEventProducer eventProducer;

    @Transactional
    public PatientDto.Response registerPatient(PatientDto.CreateRequest request) {
        if (patientRepository.existsByEmail(request.getEmail())) {
            throw new IllegalArgumentException("Patient already exists with email: " + request.getEmail());
        }

        Patient patient = Patient.builder()
                .fullName(request.getFullName())
                .email(request.getEmail())
                .phone(request.getPhone())
                .dateOfBirth(request.getDateOfBirth())
                .gender(request.getGender())
                .bloodGroup(request.getBloodGroup())
                .allergies(request.getAllergies())
                .chronicConditions(request.getChronicConditions())
                .emergencyContactName(request.getEmergencyContactName())
                .emergencyContactPhone(request.getEmergencyContactPhone())
                .address(request.getAddress())
                .authUserId(request.getAuthUserId())
                .status(PatientStatus.ACTIVE)
                .build();

        Patient saved = patientRepository.save(patient);
        log.info("Patient registered: id={}, email={}", saved.getId(), saved.getEmail());

        // Publish Kafka event for notification
        eventProducer.publishEvent(PatientEvent.builder()
                .patientId(saved.getId())
                .patientName(saved.getFullName())
                .email(saved.getEmail())
                .eventType("REGISTERED")
                .occurredAt(LocalDateTime.now())
                .build());

        return toResponse(saved);
    }

    @Cacheable(value = "patients", key = "#id")
    public PatientDto.Response getPatientById(Long id) {
        log.info("Fetching patient id={} (cache miss)", id);
        Patient patient = patientRepository.findById(id)
                .orElseThrow(() -> new PatientNotFoundException("Patient not found with id: " + id));
        return toResponse(patient);
    }

    @Cacheable(value = "patients", key = "#email")
    public PatientDto.Response getPatientByEmail(String email) {
        Patient patient = patientRepository.findByEmail(email)
                .orElseThrow(() -> new PatientNotFoundException("Patient not found with email: " + email));
        return toResponse(patient);
    }

    public List<PatientDto.Response> getAllPatients() {
        return patientRepository.findAll().stream().map(this::toResponse).toList();
    }

    public List<PatientDto.Response> searchPatients(String keyword) {
        return patientRepository.searchPatients(keyword).stream().map(this::toResponse).toList();
    }

    @Transactional
    @CacheEvict(value = "patients", key = "#id")
    public PatientDto.Response updatePatient(Long id, PatientDto.UpdateRequest request) {
        Patient patient = patientRepository.findById(id)
                .orElseThrow(() -> new PatientNotFoundException("Patient not found: " + id));

        if (request.getPhone() != null) patient.setPhone(request.getPhone());
        if (request.getBloodGroup() != null) patient.setBloodGroup(request.getBloodGroup());
        if (request.getAllergies() != null) patient.setAllergies(request.getAllergies());
        if (request.getChronicConditions() != null) patient.setChronicConditions(request.getChronicConditions());
        if (request.getEmergencyContactName() != null) patient.setEmergencyContactName(request.getEmergencyContactName());
        if (request.getEmergencyContactPhone() != null) patient.setEmergencyContactPhone(request.getEmergencyContactPhone());
        if (request.getAddress() != null) patient.setAddress(request.getAddress());

        Patient updated = patientRepository.save(patient);
        log.info("Patient updated: id={}", updated.getId());

        eventProducer.publishEvent(PatientEvent.builder()
                .patientId(updated.getId())
                .patientName(updated.getFullName())
                .email(updated.getEmail())
                .eventType("UPDATED")
                .occurredAt(LocalDateTime.now())
                .build());

        return toResponse(updated);
    }

    @Transactional
    @CacheEvict(value = "patients", key = "#id")
    public void deactivatePatient(Long id) {
        Patient patient = patientRepository.findById(id)
                .orElseThrow(() -> new PatientNotFoundException("Patient not found: " + id));
        patient.setStatus(PatientStatus.INACTIVE);
        patientRepository.save(patient);
        log.info("Patient deactivated: id={}", id);

        eventProducer.publishEvent(PatientEvent.builder()
                .patientId(patient.getId())
                .patientName(patient.getFullName())
                .email(patient.getEmail())
                .eventType("DEACTIVATED")
                .occurredAt(LocalDateTime.now())
                .build());
    }

    private PatientDto.Response toResponse(Patient p) {
        return PatientDto.Response.builder()
                .id(p.getId())
                .fullName(p.getFullName())
                .email(p.getEmail())
                .phone(p.getPhone())
                .dateOfBirth(p.getDateOfBirth())
                .gender(p.getGender())
                .bloodGroup(p.getBloodGroup())
                .allergies(p.getAllergies())
                .chronicConditions(p.getChronicConditions())
                .emergencyContactName(p.getEmergencyContactName())
                .emergencyContactPhone(p.getEmergencyContactPhone())
                .address(p.getAddress())
                .status(p.getStatus())
                .registeredAt(p.getRegisteredAt())
                .build();
    }
}
