package br.com.desafio.compradireta.application.config.rabbitmq;

import java.util.Map;

import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.ExchangeBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.boot.autoconfigure.amqp.RabbitProperties;
import org.springframework.boot.autoconfigure.amqp.RabbitRetryTemplateCustomizer;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.retry.policy.SimpleRetryPolicy;

@Configuration
@EnableConfigurationProperties(RabbitMQProperties.class)
public class RabbitMQConfig {

    @Bean
    public DirectExchange notificacaoPublicacaoExchange(RabbitMQProperties properties) {
        return ExchangeBuilder.directExchange(properties.getExchange())
                .durable(true)
                .build();
    }

    @Bean
    public DirectExchange notificacaoPublicacaoDlx(RabbitMQProperties properties) {
        return ExchangeBuilder.directExchange(properties.getDlx())
                .durable(true)
                .build();
    }

    @Bean
    public Queue notificacaoPublicacaoQueue(RabbitMQProperties properties) {
        return QueueBuilder.durable(properties.getQueue())
                .withArgument("x-dead-letter-exchange", properties.getDlx())
                .withArgument("x-dead-letter-routing-key", properties.getDlqRoutingKey())
                .build();
    }

    @Bean
    public Queue notificacaoPublicacaoDlq(RabbitMQProperties properties) {
        return QueueBuilder.durable(properties.getDlq())
                .build();
    }

    @Bean
    public Binding notificacaoPublicacaoBinding(Queue notificacaoPublicacaoQueue,
            DirectExchange notificacaoPublicacaoExchange,
            RabbitMQProperties properties) {
        return BindingBuilder.bind(notificacaoPublicacaoQueue)
                .to(notificacaoPublicacaoExchange)
                .with(properties.getRoutingKey());
    }

    @Bean
    public Binding notificacaoPublicacaoDlqBinding(Queue notificacaoPublicacaoDlq,
            DirectExchange notificacaoPublicacaoDlx,
            RabbitMQProperties properties) {
        return BindingBuilder.bind(notificacaoPublicacaoDlq)
                .to(notificacaoPublicacaoDlx)
                .with(properties.getDlqRoutingKey());
    }

    @Bean
    public MessageConverter jackson2JsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    @Bean
    public RabbitRetryTemplateCustomizer notificacaoRetryTemplateCustomizer(RabbitProperties rabbitProperties) {
        int maxAttempts = rabbitProperties.getListener().getSimple().getRetry().getMaxAttempts();
        return (target, retryTemplate) -> {
            if (target == RabbitRetryTemplateCustomizer.Target.LISTENER) {
                SimpleRetryPolicy retryPolicy = new SimpleRetryPolicy(
                        maxAttempts,
                        Map.of(AmqpRejectAndDontRequeueException.class, false),
                        true,
                        true);
                retryTemplate.setRetryPolicy(retryPolicy);
            }
        };
    }
}
