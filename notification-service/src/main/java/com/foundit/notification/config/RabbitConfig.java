package com.foundit.notification.config;

import com.foundit.events.EventConstants;
import org.springframework.amqp.core.*;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfig {
    @Bean
    TopicExchange exchange() { return new TopicExchange(EventConstants.EXCHANGE, true, false); }
    @Bean
    Queue queue() { return QueueBuilder.durable(EventConstants.QUEUE).build(); }
    @Bean
    Binding binding(Queue queue, TopicExchange exchange) {
        return BindingBuilder.bind(queue).to(exchange).with(EventConstants.BINDING_KEY);
    }
    @Bean
    MessageConverter jsonMessageConverter() { return new JacksonJsonMessageConverter(); }
}