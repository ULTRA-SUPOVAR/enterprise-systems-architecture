package ru.lab2.organization.messaging;

import jakarta.jms.JMSException;
import jakarta.jms.Message;
import jakarta.mail.MessagingException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jms.annotation.JmsListener;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;

@Component
public class NotificationListener {
    private final ChangeEventCodec codec;
    private final JavaMailSender mail;
    private final String from;
    private final String[] recipients;

    public NotificationListener(ChangeEventCodec codec, JavaMailSender mail,
                                @Value("${lab4.mail.from}") String from,
                                @Value("${lab4.mail.to}") String[] recipients) {
        this.codec = codec;
        this.mail = mail;
        this.from = from;
        this.recipients = recipients;
    }

    @JmsListener(id = "notifications", destination = "${lab4.jms.topic}",
            subscription = "employee-notifications", containerFactory = "mailJmsFactory")
    public void receive(Message message) throws JMSException, MessagingException {
        var decoded = codec.decode(message);
        if (decoded.isEmpty()) {
            return;
        }
        ChangeEvent event = decoded.get();
        if (event.entityType() != ChangeEvent.EntityType.Employee || event.operation() != ChangeEvent.Operation.INSERT) {
            return;
        }
        var mime = mail.createMimeMessage();
        var helper = new MimeMessageHelper(mime, false, "UTF-8");
        helper.setFrom(from);
        helper.setTo(recipients);
        helper.setSubject("Новый сотрудник: " + event.values().get("fullName"));
        helper.setText("""
                Создан сотрудник.
                ID: %s
                ФИО: %s
                Email: %s
                Должность: %s
                Подразделение: %s
                Время события: %s
                """.formatted(event.entityId(), event.values().get("fullName"), event.values().get("email"),
                event.values().get("jobTitle"), event.values().get("departmentId"), event.occurredAt()));
        mail.send(mime);
    }
}
