package com.meditrack.diagnosis.controller;

import com.meditrack.diagnosis.dto.DiagnosisDto;
import com.meditrack.diagnosis.service.DiagnosisService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/diagnosis")
@RequiredArgsConstructor
public class DiagnosisController {

    private final DiagnosisService diagnosisService;

    @PostMapping("/analyze")
    public ResponseEntity<DiagnosisDto.Response> analyze(
            @Valid @RequestBody DiagnosisDto.AnalysisRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(diagnosisService.analyzeSymptoms(request));
    }

    @GetMapping("/{id}")
    public ResponseEntity<DiagnosisDto.Response> getById(@PathVariable String id) {
        return ResponseEntity.ok(diagnosisService.getReportById(id));
    }

    @GetMapping("/patient/{patientId}")
    public ResponseEntity<List<DiagnosisDto.Response>> getPatientHistory(
            @PathVariable Long patientId) {
        return ResponseEntity.ok(diagnosisService.getPatientHistory(patientId));
    }

    @GetMapping("/patient/{patientId}/high-urgency")
    public ResponseEntity<List<DiagnosisDto.Response>> getHighUrgency(
            @PathVariable Long patientId) {
        return ResponseEntity.ok(diagnosisService.getHighUrgencyByPatient(patientId));
    }

    @GetMapping("/critical")
    public ResponseEntity<List<DiagnosisDto.Response>> getCriticalCases() {
        return ResponseEntity.ok(diagnosisService.getCriticalCases());
    }

    @PatchMapping("/{id}/review")
    public ResponseEntity<DiagnosisDto.Response> markReviewed(@PathVariable String id) {
        return ResponseEntity.ok(diagnosisService.markAsReviewed(id));
    }
}
