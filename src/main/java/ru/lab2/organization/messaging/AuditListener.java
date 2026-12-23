package ru.lab2.organization.messaging;

import jakarta.jms.JMSException;
import jakarta.jms.Message;
import org.springframework.jms.annotation.JmsListener;
import org.springframework.stereotype.Component;

@Component
public class AuditListener {
    private final ChangeEventCodec codec;
    private final AuditLogWriter writer;

    public AuditListener(ChangeEventCodec codec, AuditLogWriter writer) {
        this.codec = codec;
        this.writer = writer;
    }

    @JmsListener(id = "audit", destination = "${lab4.jms.topic}",
            subscription = "change-log", containerFactory = "auditJmsFactory")
    public void receive(Message message) throws JMSException {
        codec.decode(message).ifPresent(writer::write);
    }
}
