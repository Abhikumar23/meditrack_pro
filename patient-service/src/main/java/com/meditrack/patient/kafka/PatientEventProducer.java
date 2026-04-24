package com.meditrack.patient.kafka;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Component;

import java.util.concurrent.CompletableFuture;

@Slf4j
@Component
@RequiredArgsConstructor
public class PatientEventProducer {

    private static final String TOPIC = "patient-events";
    private final KafkaTemplate<String, PatientEvent> kafkaTemplate;

    public void publishEvent(PatientEvent event) {
        CompletableFuture<SendResult<String, PatientEvent>> future =
                kafkaTemplate.send(TOPIC, String.valueOf(event.getPatientId()), event);

        future.whenComplete((result, ex) -> {
            if (ex == null) {
                log.info("Patient event published: type={}, patientId={}, offset={}",
                        event.getEventType(), event.getPatientId(),
                        result.getRecordMetadata().offset());
            } else {
                log.error("Failed to publish patient event for patientId={}: {}",
                        event.getPatientId(), ex.getMessage());
            }
        });
    }
}
