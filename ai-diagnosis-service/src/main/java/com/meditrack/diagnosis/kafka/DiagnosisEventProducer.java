package com.meditrack.diagnosis.kafka;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class DiagnosisEventProducer {

    private static final String TOPIC = "diagnosis-events";
    private final KafkaTemplate<String, DiagnosisEvent> kafkaTemplate;

    public void publishEvent(DiagnosisEvent event) {
        kafkaTemplate.send(TOPIC, event.getReportId(), event)
                .whenComplete((result, ex) -> {
                    if (ex == null) {
                        log.info("Diagnosis event published: type={}, reportId={}, urgency={}",
                                event.getEventType(), event.getReportId(), event.getUrgencyLevel());
                    } else {
                        log.error("Failed to publish diagnosis event: {}", ex.getMessage());
                    }
                });
    }
}
