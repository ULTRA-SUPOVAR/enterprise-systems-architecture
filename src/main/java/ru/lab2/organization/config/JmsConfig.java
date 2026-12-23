package ru.lab2.organization.config;

import jakarta.jms.ConnectionFactory;
import jakarta.jms.JMSException;
import jakarta.jms.Topic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jms.annotation.EnableJms;
import org.springframework.jms.config.DefaultJmsListenerContainerFactory;
import org.springframework.jms.core.JmsTemplate;

@Configuration(proxyBeanMethods = false)
@EnableJms
public class JmsConfig {
    @Bean
    ConnectionFactory connectionFactory(@Value("${lab4.jms.address}") String address,
                                        @Value("${lab4.jms.username}") String username,
                                        @Value("${lab4.jms.password}") String password) throws JMSException {
        var factory = new com.sun.messaging.ConnectionFactory();
        factory.setProperty("imqAddressList", address);
        factory.setProperty("imqDefaultUsername", username);
        factory.setProperty("imqDefaultPassword", password);
        factory.setProperty("imqReconnectEnabled", "true");
        return factory;
    }

    @Bean
    Topic changeTopic(@Value("${lab4.jms.topic}") String name) throws JMSException {
        return new com.sun.messaging.Topic(name);
    }

    @Bean
    JmsTemplate jmsTemplate(ConnectionFactory connectionFactory) {
        var template = new JmsTemplate(connectionFactory);
        template.setPubSubDomain(true);
        template.setExplicitQosEnabled(true);
        template.setDeliveryPersistent(true);
        return template;
    }

    @Bean
    DefaultJmsListenerContainerFactory auditJmsFactory(ConnectionFactory connectionFactory,
                                                      @Value("${lab4.jms.client-id}") String clientId) {
        return listenerFactory(connectionFactory, clientId + "-audit");
    }

    @Bean
    DefaultJmsListenerContainerFactory mailJmsFactory(ConnectionFactory connectionFactory,
                                                     @Value("${lab4.jms.client-id}") String clientId) {
        return listenerFactory(connectionFactory, clientId + "-mail");
    }

    private DefaultJmsListenerContainerFactory listenerFactory(ConnectionFactory factory, String clientId) {
        var listener = new DefaultJmsListenerContainerFactory();
        listener.setConnectionFactory(factory);
        listener.setPubSubDomain(true);
        listener.setSubscriptionDurable(true);
        listener.setClientId(clientId);
        listener.setSessionTransacted(true);
        listener.setConcurrency("1");
        return listener;
    }
}
