package com.meditrack.diagnosis.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.meditrack.diagnosis.dto.DiagnosisDto;
import com.meditrack.diagnosis.entity.DiagnosisReport;
import com.meditrack.diagnosis.entity.DiagnosisStatus;
import com.meditrack.diagnosis.kafka.DiagnosisEvent;
import com.meditrack.diagnosis.kafka.DiagnosisEventProducer;
import com.meditrack.diagnosis.repository.DiagnosisReportRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class DiagnosisService {

    private final DiagnosisReportRepository reportRepository;
    private final ChatClient chatClient;
    private final DiagnosisEventProducer eventProducer;
    private final ObjectMapper objectMapper;

    private static final String SYSTEM_PROMPT = """
            You are MediTrack AI, a clinical decision support assistant.
            Your role is to analyze patient symptoms and provide structured preliminary insights.
            
            IMPORTANT RULES:
            - You are NOT replacing a licensed physician. Always include a disclaimer.
            - Be evidence-based, factual, and concise.
            - Never provide a definitive diagnosis. Use language like "may indicate", "could suggest".
            - If symptoms suggest emergency (chest pain, stroke, severe bleeding), urgencyLevel must be CRITICAL.
            
            You MUST respond ONLY in this exact JSON format (no markdown, no extra text):
            {
              "aiAnalysis": "Brief clinical analysis paragraph",
              "possibleConditions": ["Condition 1", "Condition 2", "Condition 3"],
              "urgencyLevel": "LOW|MEDIUM|HIGH|CRITICAL",
              "recommendedTests": ["Test 1", "Test 2"],
              "lifestyleAdvice": "Brief lifestyle recommendations",
              "disclaimer": "This is an AI-generated preliminary analysis and NOT a medical diagnosis. Please consult a licensed healthcare professional."
            }
            """;

    public DiagnosisDto.Response analyzeSymptoms(DiagnosisDto.AnalysisRequest request) {
        log.info("Running AI symptom analysis for patientId={}", request.getPatientId());

        String userPrompt = buildUserPrompt(request);

        // Call Spring AI Chat Client
        String aiResponse = chatClient.prompt(
                new Prompt(List.of(
                        new SystemMessage(SYSTEM_PROMPT),
                        new UserMessage(userPrompt)
                ))
        ).call().content();

        log.debug("AI raw response: {}", aiResponse);

        DiagnosisReport report = parseAndBuildReport(request, aiResponse);
        DiagnosisReport saved = reportRepository.save(report);

        log.info("Diagnosis report saved: id={}, urgency={}", saved.getId(), saved.getUrgencyLevel());

        // Publish Kafka event for notification service (especially for HIGH/CRITICAL)
        eventProducer.publishEvent(DiagnosisEvent.builder()
                .reportId(saved.getId())
                .patientId(saved.getPatientId())
                .patientName(saved.getPatientName())
                .urgencyLevel(saved.getUrgencyLevel())
                .eventType("DIAGNOSIS_COMPLETED")
                .occurredAt(LocalDateTime.now())
                .build());

        return toResponse(saved);
    }

    public DiagnosisDto.Response getReportById(String id) {
        DiagnosisReport report = reportRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Diagnosis report not found: " + id));
        return toResponse(report);
    }

    public List<DiagnosisDto.Response> getPatientHistory(Long patientId) {
        return reportRepository.findByPatientIdOrderByCreatedAtDesc(patientId)
                .stream().map(this::toResponse).toList();
    }

    public List<DiagnosisDto.Response> getCriticalCases() {
        return reportRepository.findAllCriticalCases()
                .stream().map(this::toResponse).toList();
    }

    public List<DiagnosisDto.Response> getHighUrgencyByPatient(Long patientId) {
        return reportRepository.findHighUrgencyByPatient(patientId)
                .stream().map(this::toResponse).toList();
    }

    public DiagnosisDto.Response markAsReviewed(String id) {
        DiagnosisReport report = reportRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Diagnosis report not found: " + id));
        report.setStatus(DiagnosisStatus.REVIEWED_BY_DOCTOR);
        report.setUpdatedAt(LocalDateTime.now());
        return toResponse(reportRepository.save(report));
    }

    // ─── Private Helpers ─────────────────────────────────────────────────────

    private String buildUserPrompt(DiagnosisDto.AnalysisRequest request) {
        return String.format("""
                Patient Information:
                - Name: %s
                - Age: %s
                - Gender: %s
                - Reported Symptoms: %s
                - Existing Conditions: %s
                - Current Medications: %s
                - Additional Notes: %s
                
                Please analyze these symptoms and provide your structured assessment.
                """,
                request.getPatientName(),
                request.getAge(),
                request.getGender(),
                String.join(", ", request.getSymptoms()),
                request.getExistingConditions() != null ? request.getExistingConditions() : "None",
                request.getCurrentMedications() != null ? request.getCurrentMedications() : "None",
                request.getAdditionalNotes() != null ? request.getAdditionalNotes() : "None"
        );
    }

    private DiagnosisReport parseAndBuildReport(DiagnosisDto.AnalysisRequest request, String aiResponse) {
        String aiAnalysis = "AI analysis unavailable";
        List<String> possibleConditions = List.of("Unable to determine");
        String urgencyLevel = "MEDIUM";
        List<String> recommendedTests = List.of("Consult a doctor");
        String lifestyleAdvice = "Please seek professional medical advice";
        String disclaimer = "This is an AI-generated preliminary analysis and NOT a medical diagnosis.";

        try {
            // Clean response in case AI wraps it in markdown
            String cleanJson = aiResponse.trim()
                    .replaceAll("```json", "")
                    .replaceAll("```", "")
                    .trim();

            JsonNode node = objectMapper.readTree(cleanJson);
            aiAnalysis = node.path("aiAnalysis").asText(aiAnalysis);
            urgencyLevel = node.path("urgencyLevel").asText(urgencyLevel);
            lifestyleAdvice = node.path("lifestyleAdvice").asText(lifestyleAdvice);
            disclaimer = node.path("disclaimer").asText(disclaimer);

            possibleConditions = objectMapper.convertValue(
                    node.path("possibleConditions"),
                    objectMapper.getTypeFactory().constructCollectionType(List.class, String.class)
            );
            recommendedTests = objectMapper.convertValue(
                    node.path("recommendedTests"),
                    objectMapper.getTypeFactory().constructCollectionType(List.class, String.class)
            );
        } catch (Exception e) {
            log.warn("Could not parse AI JSON response, using defaults. Error: {}", e.getMessage());
        }

        return DiagnosisReport.builder()
                .patientId(request.getPatientId())
                .patientName(request.getPatientName())
                .appointmentId(request.getAppointmentId())
                .reportedSymptoms(request.getSymptoms())
                .patientAge(request.getAge())
                .patientGender(request.getGender())
                .existingConditions(request.getExistingConditions())
                .currentMedications(request.getCurrentMedications())
                .aiAnalysis(aiAnalysis)
                .possibleConditions(possibleConditions)
                .urgencyLevel(urgencyLevel)
                .recommendedTests(recommendedTests)
                .lifestyleAdvice(lifestyleAdvice)
                .disclaimer(disclaimer)
                .status(DiagnosisStatus.COMPLETED)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
    }

    private DiagnosisDto.Response toResponse(DiagnosisReport r) {
        return DiagnosisDto.Response.builder()
                .id(r.getId())
                .patientId(r.getPatientId())
                .patientName(r.getPatientName())
                .appointmentId(r.getAppointmentId())
                .reportedSymptoms(r.getReportedSymptoms())
                .aiAnalysis(r.getAiAnalysis())
                .possibleConditions(r.getPossibleConditions())
                .urgencyLevel(r.getUrgencyLevel())
                .recommendedTests(r.getRecommendedTests())
                .lifestyleAdvice(r.getLifestyleAdvice())
                .disclaimer(r.getDisclaimer())
                .status(r.getStatus() != null ? r.getStatus().name() : null)
                .createdAt(r.getCreatedAt())
                .build();
    }
}
