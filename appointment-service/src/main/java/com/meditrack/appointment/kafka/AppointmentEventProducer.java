package com.meditrack.appointment.kafka;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class AppointmentEventProducer {

    private static final String TOPIC = "appointment-events";
    private final KafkaTemplate<String, AppointmentEvent> kafkaTemplate;

    public void publishEvent(AppointmentEvent event) {
        kafkaTemplate.send(TOPIC, String.valueOf(event.getAppointmentId()), event)
                .whenComplete((result, ex) -> {
                    if (ex == null) {
                        log.info("Appointment event published: type={}, appointmentId={}",
                                event.getEventType(), event.getAppointmentId());
                    } else {
                        log.error("Failed to publish appointment event: {}", ex.getMessage());
                    }
                });
    }
}
