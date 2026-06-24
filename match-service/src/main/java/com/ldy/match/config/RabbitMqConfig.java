package com.ldy.match.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMqConfig {

    public static final String EXCHANGE = "worldcup.exchange";
    public static final String QUEUE = "settle.queue";
    public static final String ROUTING_KEY = "match.settle";

    // Live SSE fanout
    public static final String FANOUT_EXCHANGE = "worldcup.fanout";
    public static final String LIVE_QUEUE = "live.queue";

    @Bean
    public TopicExchange worldcupFanoutExchange() {
        return new TopicExchange(FANOUT_EXCHANGE);
    }

    @Bean
    public Queue liveQueue() {
        return new Queue(LIVE_QUEUE, true);
    }

    @Bean
    public Binding liveBinding() {
        return BindingBuilder.bind(liveQueue()).to(worldcupFanoutExchange()).with("#");
    }

    @Bean
    public TopicExchange worldcupExchange() {
        return new TopicExchange(EXCHANGE);
    }

    @Bean
    public Queue settleQueue() {
        return new Queue(QUEUE, true);
    }

    @Bean
    public Binding settleBinding() {
        return BindingBuilder.bind(settleQueue()).to(worldcupExchange()).with(ROUTING_KEY);
    }

    @Bean
    public MessageConverter rabbitJsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory,
                                         MessageConverter rabbitJsonMessageConverter) {
        RabbitTemplate rabbitTemplate = new RabbitTemplate(connectionFactory);
        rabbitTemplate.setMessageConverter(rabbitJsonMessageConverter);
        return rabbitTemplate;
    }

    @Bean
    public SimpleRabbitListenerContainerFactory rabbitListenerContainerFactory(
            ConnectionFactory connectionFactory,
            MessageConverter rabbitJsonMessageConverter) {
        SimpleRabbitListenerContainerFactory factory = new SimpleRabbitListenerContainerFactory();
        factory.setConnectionFactory(connectionFactory);
        factory.setMessageConverter(rabbitJsonMessageConverter);
        return factory;
    }
}
