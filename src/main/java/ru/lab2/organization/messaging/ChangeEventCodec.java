package ru.lab2.organization.messaging;

import jakarta.jms.JMSException;
import jakarta.jms.Message;
import jakarta.jms.TextMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.json.JsonMapper;
import java.util.Optional;
import java.util.Set;

@Component
public class ChangeEventCodec {
    public static final String MESSAGE_TYPE = "organization.change.v1";
    private static final Logger LOGGER = LoggerFactory.getLogger(ChangeEventCodec.class);
    private final JsonMapper mapper;

    public ChangeEventCodec(JsonMapper mapper) {
        this.mapper = mapper;
    }

    public String encode(ChangeEvent event) {
        validate(event);
        return mapper.writeValueAsString(event);
    }

    public String snapshot(ChangeEvent event) {
        return mapper.writeValueAsString(event.values());
    }

    public Optional<ChangeEvent> decode(Message message) throws JMSException {
        if (!(message instanceof TextMessage text) || !MESSAGE_TYPE.equals(message.getJMSType())) {
            LOGGER.warn("Отклонено JMS-сообщение неподдерживаемого типа: {}", message.getJMSMessageID());
            return Optional.empty();
        }
        try {
            ChangeEvent event = mapper.readerFor(ChangeEvent.class)
                    .with(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES).readValue(text.getText());
            validate(event);
            return Optional.of(event);
        } catch (RuntimeException exception) {
            LOGGER.warn("Отклонено JMS-сообщение с некорректной структурой: {}", message.getJMSMessageID());
            return Optional.empty();
        }
    }

    private void validate(ChangeEvent event) {
        if (event == null || event.version() != 1 || event.eventId() == null || event.occurredAt() == null
                || event.operation() == null || event.entityType() == null
                || event.entityId() == null || event.entityId() <= 0 || event.values() == null) {
            throw new IllegalArgumentException("Некорректное событие.");
        }
        var values = event.values();
        boolean valid;
        if (event.entityType() == ChangeEvent.EntityType.Department) {
            valid = values.keySet().equals(Set.of("name", "description", "parentId"))
                    && text(values.get("name"), 120)
                    && (values.get("description") == null || values.get("description") instanceof String s && s.length() <= 500)
                    && (values.get("parentId") == null || identifier(values.get("parentId")));
        } else {
            valid = values.keySet().equals(Set.of("fullName", "email", "jobTitle", "departmentId"))
                    && text(values.get("fullName"), 200) && text(values.get("email"), 254)
                    && text(values.get("jobTitle"), 120) && identifier(values.get("departmentId"));
        }
        if (!valid) {
            throw new IllegalArgumentException("Некорректный снимок сущности.");
        }
    }

    private boolean text(Object value, int limit) {
        return value instanceof String text && !text.isBlank() && text.length() <= limit;
    }

    private boolean identifier(Object value) {
        return (value instanceof Integer || value instanceof Long) && ((Number) value).longValue() > 0;
    }
}
