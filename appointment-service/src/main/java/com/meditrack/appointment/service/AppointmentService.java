package com.meditrack.appointment.service;

import com.meditrack.appointment.dto.AppointmentDto;
import com.meditrack.appointment.entity.Appointment;
import com.meditrack.appointment.entity.AppointmentStatus;
import com.meditrack.appointment.entity.AppointmentType;
import com.meditrack.appointment.exception.AppointmentNotFoundException;
import com.meditrack.appointment.exception.SlotUnavailableException;
import com.meditrack.appointment.kafka.AppointmentEvent;
import com.meditrack.appointment.kafka.AppointmentEventProducer;
import com.meditrack.appointment.repository.AppointmentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class AppointmentService {

    private final AppointmentRepository appointmentRepository;
    private final AppointmentEventProducer eventProducer;

    @Transactional
    public AppointmentDto.Response bookAppointment(AppointmentDto.CreateRequest request) {
        if (appointmentRepository.isDoctorSlotTaken(request.getDoctorId(), request.getAppointmentDateTime())) {
            throw new SlotUnavailableException("Doctor slot is already taken at: " + request.getAppointmentDateTime());
        }

        Appointment appointment = Appointment.builder()
                .patientId(request.getPatientId())
                .patientName(request.getPatientName())
                .patientEmail(request.getPatientEmail())
                .doctorId(request.getDoctorId())
                .doctorName(request.getDoctorName())
                .specialization(request.getSpecialization())
                .appointmentDateTime(request.getAppointmentDateTime())
                .durationMinutes(request.getDurationMinutes())
                .status(AppointmentStatus.SCHEDULED)
                .type(request.getType())
                .reasonForVisit(request.getReasonForVisit())
                .meetingLink(request.getType() == AppointmentType.VIRTUAL
                        ? generateMeetingLink() : null)
                .build();

        Appointment saved = appointmentRepository.save(appointment);
        log.info("Appointment booked: id={}, patient={}, doctor={}", saved.getId(), saved.getPatientName(), saved.getDoctorName());

        eventProducer.publishEvent(AppointmentEvent.builder()
                .appointmentId(saved.getId())
                .patientId(saved.getPatientId())
                .patientName(saved.getPatientName())
                .patientEmail(saved.getPatientEmail())
                .doctorName(saved.getDoctorName())
                .specialization(saved.getSpecialization())
                .appointmentDateTime(saved.getAppointmentDateTime())
                .eventType("BOOKED")
                .occurredAt(LocalDateTime.now())
                .build()
        );

        return toResponse(saved);
    }

    @Cacheable(value = "appointments", key = "#id")
    public AppointmentDto.Response getAppointmentById(Long id) {
        Appointment appt = appointmentRepository.findById(id)
                .orElseThrow(() -> new AppointmentNotFoundException("Appointment not found: " + id));
        return toResponse(appt);
    }

    public List<AppointmentDto.Response> getPatientAppointments(Long patientId) {
        return appointmentRepository.findByPatientIdOrderByAppointmentDateTimeDesc(patientId)
                .stream().map(this::toResponse).toList();
    }

    public List<AppointmentDto.Response> getUpcomingAppointments(Long patientId) {
        return appointmentRepository.findUpcomingByPatient(patientId, LocalDateTime.now())
                .stream().map(this::toResponse).toList();
    }

    public List<AppointmentDto.Response> getDoctorSchedule(Long doctorId, LocalDateTime start, LocalDateTime end) {
        return appointmentRepository.findDoctorSchedule(doctorId, start, end)
                .stream().map(this::toResponse).toList();
    }

    @Transactional
    @CacheEvict(value = "appointments", key = "#id")
    public AppointmentDto.Response updateStatus(Long id, AppointmentDto.UpdateStatusRequest request) {
        Appointment appt = appointmentRepository.findById(id)
                .orElseThrow(() -> new AppointmentNotFoundException("Appointment not found: " + id));

        appt.setStatus(request.getStatus());
        if (request.getDoctorNotes() != null) {
            appt.setDoctorNotes(request.getDoctorNotes());
        }

        Appointment updated = appointmentRepository.save(appt);
        log.info("Appointment status updated: id={}, status={}", updated.getId(), updated.getStatus());

        eventProducer.publishEvent(AppointmentEvent.builder()
                .appointmentId(updated.getId())
                .patientId(updated.getPatientId())
                .patientName(updated.getPatientName())
                .patientEmail(updated.getPatientEmail())
                .doctorName(updated.getDoctorName())
                .specialization(updated.getSpecialization())
                .appointmentDateTime(updated.getAppointmentDateTime())
                .eventType(request.getStatus().name())
                .occurredAt(LocalDateTime.now())
                .build());

        return toResponse(updated);
    }

    @Transactional
    @CacheEvict(value = "appointments", key = "#id")
    public void cancelAppointment(Long id, String reason) {
        Appointment appt = appointmentRepository.findById(id)
                .orElseThrow(() -> new AppointmentNotFoundException("Appointment not found: " + id));

        if (appt.getStatus() == AppointmentStatus.COMPLETED) {
            throw new IllegalStateException("Cannot cancel a completed appointment");
        }

        appt.setStatus(AppointmentStatus.CANCELLED);
        appt.setDoctorNotes("Cancellation reason: " + reason);
        appointmentRepository.save(appt);

        eventProducer.publishEvent(AppointmentEvent.builder()
                .appointmentId(appt.getId())
                .patientId(appt.getPatientId())
                .patientName(appt.getPatientName())
                .patientEmail(appt.getPatientEmail())
                .doctorName(appt.getDoctorName())
                .specialization(appt.getSpecialization())
                .appointmentDateTime(appt.getAppointmentDateTime())
                .eventType("CANCELLED")
                .occurredAt(LocalDateTime.now())
                .build());
    }

    private String generateMeetingLink() {
        return "https://meet.meditrack.pro/" + UUID.randomUUID().toString().substring(0, 8);
    }

    private AppointmentDto.Response toResponse(Appointment a) {
        return AppointmentDto.Response.builder()
                .id(a.getId())
                .patientId(a.getPatientId())
                .patientName(a.getPatientName())
                .patientEmail(a.getPatientEmail())
                .doctorId(a.getDoctorId())
                .doctorName(a.getDoctorName())
                .specialization(a.getSpecialization())
                .appointmentDateTime(a.getAppointmentDateTime())
                .durationMinutes(a.getDurationMinutes())
                .status(a.getStatus())
                .type(a.getType())
                .reasonForVisit(a.getReasonForVisit())
                .doctorNotes(a.getDoctorNotes())
                .meetingLink(a.getMeetingLink())
                .createdAt(a.getCreatedAt())
                .build();
    }
}
