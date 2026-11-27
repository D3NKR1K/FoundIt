package com.foundit.backend.config;

import com.foundit.events.EventConstants;
import org.springframework.amqp.core.*;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfig {

    @Bean
    TopicExchange footItExchange() {
        return new TopicExchange(EventConstants.EXCHANGE, true, false);
    }

    @Bean
    Queue notificationsQueue() {
        return QueueBuilder.durable(EventConstants.QUEUE).build();
    }

    @Bean
    Binding notificationsBinding(Queue notificationsQueue, TopicExchange footItExchange) {
        return BindingBuilder.bind(notificationsQueue)
                .to(footItExchange).with(EventConstants.BINDING_KEY);
    }

    @Bean
    MessageConverter jsonMessageConverter() {
        return new JacksonJsonMessageConverter();
    }
}
