package ru.lab2.organization.messaging;

import jakarta.jms.Topic;
import org.springframework.jms.core.JmsTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class ChangePublisher {
    private final JmsTemplate jms;
    private final Topic topic;
    private final ChangeEventCodec codec;

    public ChangePublisher(JmsTemplate jms, Topic topic, ChangeEventCodec codec) {
        this.jms = jms;
        this.topic = topic;
        this.codec = codec;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void publish(ChangeEvent event) {
        String body = codec.encode(event);
        jms.send(topic, session -> {
            var message = session.createTextMessage(body);
            message.setJMSType(ChangeEventCodec.MESSAGE_TYPE);
            return message;
        });
    }
}
