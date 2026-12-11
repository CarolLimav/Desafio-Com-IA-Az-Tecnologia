package br.com.desafio.compradireta.application.config.rabbitmq;

import org.springframework.boot.context.properties.ConfigurationProperties;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@ConfigurationProperties(prefix = "app.rabbitmq.notificacao-publicacao")
public class RabbitMQProperties {

    private String exchange;
    private String queue;
    private String routingKey;
    private String dlx;
    private String dlq;
    private String dlqRoutingKey;
}
