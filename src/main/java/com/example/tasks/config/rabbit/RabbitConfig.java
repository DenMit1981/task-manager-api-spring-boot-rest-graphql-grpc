package com.example.tasks.config.rabbit;

import org.springframework.amqp.core.*;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import static com.example.tasks.util.Constants.Rabbit.*;

@Configuration
public class RabbitConfig {

    @Value("${rabbitmq.exchange}")
    private String exchangeName;

    @Value("${rabbitmq.queue.events}")
    private String eventsQueue;

    @Value("${rabbitmq.queue.dead-letter}")
    private String deadLetterQueue;

    @Value("${rabbitmq.queue.retry}")
    private String retryQueue;

    @Value("${rabbitmq.routing-key.dead-letter}")
    private String deadLetterRoutingKey;

    @Value("${rabbitmq.retry.delay}")
    private int retryDelay;

    @Bean
    public TopicExchange taskExchange() {
        return new TopicExchange(exchangeName, true, false);
    }

    @Bean
    public Queue taskEventsQueue() {
        return QueueBuilder.durable(eventsQueue)
                .withArgument(DEAD_LETTER_EXCHANGE_ARGUMENT, exchangeName)
                .withArgument(DEAD_LETTER_ROUTING_KEY_ARGUMENT, deadLetterRoutingKey)
                .build();
    }

    @Bean
    public Queue taskEventsDlq() {
        return QueueBuilder.durable(deadLetterQueue).build();
    }

    @Bean
    public Queue taskEventsRetryQueue() {
        return QueueBuilder.durable(retryQueue)
                .withArgument(MESSAGE_TTL_ARGUMENT, retryDelay)
                .withArgument(DEAD_LETTER_EXCHANGE_ARGUMENT, exchangeName)
                .withArgument(DEAD_LETTER_ROUTING_KEY_ARGUMENT, deadLetterRoutingKey)
                .build();
    }

    @Bean
    public Binding createdBinding(@Qualifier(EVENTS_QUEUE_BEAN) Queue taskEventsQueue, TopicExchange taskExchange) {
        return BindingBuilder.bind(taskEventsQueue)
                .to(taskExchange)
                .with(CREATED_ROUTING_KEY);
    }

    @Bean
    public Binding updatedBinding(@Qualifier(EVENTS_QUEUE_BEAN) Queue taskEventsQueue, TopicExchange taskExchange) {
        return BindingBuilder.bind(taskEventsQueue)
                .to(taskExchange)
                .with(UPDATED_ROUTING_KEY);
    }

    @Bean
    public Binding statusUpdatedBinding(@Qualifier(EVENTS_QUEUE_BEAN) Queue taskEventsQueue, TopicExchange taskExchange) {
        return BindingBuilder.bind(taskEventsQueue)
                .to(taskExchange)
                .with(STATUS_UPDATED_ROUTING_KEY);
    }

    @Bean
    public Binding deletedBinding(@Qualifier(EVENTS_QUEUE_BEAN) Queue taskEventsQueue, TopicExchange taskExchange) {
        return BindingBuilder.bind(taskEventsQueue)
                .to(taskExchange)
                .with(DELETED_ROUTING_KEY);
    }

    @Bean
    public Binding deadLetterBinding(@Qualifier(DLQ_QUEUE_BEAN) Queue taskEventsDlq, TopicExchange taskExchange) {
        return BindingBuilder.bind(taskEventsDlq)
                .to(taskExchange)
                .with(deadLetterRoutingKey);
    }

    @Bean
    public MessageConverter rabbitMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }
}
