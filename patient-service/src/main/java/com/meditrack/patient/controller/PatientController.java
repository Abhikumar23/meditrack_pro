package com.meditrack.patient.controller;

import com.meditrack.patient.dto.PatientDto;
import com.meditrack.patient.service.PatientService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/patients")
@RequiredArgsConstructor
public class PatientController {

    private final PatientService patientService;

    @PostMapping
    public ResponseEntity<PatientDto.Response> register(
            @Valid @RequestBody PatientDto.CreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(patientService.registerPatient(request));
    }

    @GetMapping("/{id}")
    public ResponseEntity<PatientDto.Response> getById(@PathVariable Long id) {
        return ResponseEntity.ok(patientService.getPatientById(id));
    }

    @GetMapping("/email/{email}")
    public ResponseEntity<PatientDto.Response> getByEmail(@PathVariable String email) {
        return ResponseEntity.ok(patientService.getPatientByEmail(email));
    }

    @GetMapping
    public ResponseEntity<List<PatientDto.Response>> getAll() {
        return ResponseEntity.ok(patientService.getAllPatients());
    }

    @GetMapping("/search")
    public ResponseEntity<List<PatientDto.Response>> search(@RequestParam String keyword) {
        return ResponseEntity.ok(patientService.searchPatients(keyword));
    }

    @PutMapping("/{id}")
    public ResponseEntity<PatientDto.Response> update(
            @PathVariable Long id,
            @Valid @RequestBody PatientDto.UpdateRequest request) {
        return ResponseEntity.ok(patientService.updatePatient(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<String> deactivate(@PathVariable Long id) {
        patientService.deactivatePatient(id);
        return ResponseEntity.ok("Patient deactivated successfully");
    }
}
