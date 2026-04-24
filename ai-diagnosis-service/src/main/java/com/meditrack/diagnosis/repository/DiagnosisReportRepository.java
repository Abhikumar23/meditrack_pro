package com.meditrack.diagnosis.repository;

import com.meditrack.diagnosis.entity.DiagnosisReport;
import com.meditrack.diagnosis.entity.DiagnosisStatus;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DiagnosisReportRepository extends MongoRepository<DiagnosisReport, String> {

    List<DiagnosisReport> findByPatientIdOrderByCreatedAtDesc(Long patientId);

    List<DiagnosisReport> findByAppointmentId(Long appointmentId);

    List<DiagnosisReport> findByStatus(DiagnosisStatus status);

    @Query("{ 'patientId': ?0, 'urgencyLevel': { $in: ['HIGH', 'CRITICAL'] } }")
    List<DiagnosisReport> findHighUrgencyByPatient(Long patientId);

    @Query("{ 'urgencyLevel': 'CRITICAL' }")
    List<DiagnosisReport> findAllCriticalCases();
}
