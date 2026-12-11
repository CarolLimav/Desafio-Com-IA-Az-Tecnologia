package br.com.desafio.compradireta.application.factory.integration;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import br.com.desafio.compradireta.adapter.gateway.integration.notificacao.NotificacaoCompraDiretaIntegrationImpl;
import br.com.desafio.compradireta.application.config.rabbitmq.RabbitMQProperties;
import br.com.desafio.compradireta.domain.interfaces.integration.INotificacaoCompraDiretaIntegration;

@Configuration
public class IntegrationFactory {

    @Bean
    public INotificacaoCompraDiretaIntegration notificacaoCompraDiretaIntegration(RabbitTemplate rabbitTemplate,
            RabbitMQProperties rabbitMQProperties) {
        return new NotificacaoCompraDiretaIntegrationImpl(rabbitTemplate,
                rabbitMQProperties.getExchange(),
                rabbitMQProperties.getRoutingKey());
    }
}
