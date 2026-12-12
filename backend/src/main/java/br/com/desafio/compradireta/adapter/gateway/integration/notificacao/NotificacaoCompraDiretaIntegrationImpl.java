package br.com.desafio.compradireta.adapter.gateway.integration.notificacao;

import org.springframework.amqp.rabbit.core.RabbitTemplate;

import br.com.desafio.compradireta.domain.interfaces.integration.INotificacaoCompraDiretaIntegration;

public class NotificacaoCompraDiretaIntegrationImpl implements INotificacaoCompraDiretaIntegration {

    private final RabbitTemplate rabbitTemplate;
    private final String exchange;
    private final String routingKey;

    public NotificacaoCompraDiretaIntegrationImpl(RabbitTemplate rabbitTemplate, String exchange, String routingKey) {
        this.rabbitTemplate = rabbitTemplate;
        this.exchange = exchange;
        this.routingKey = routingKey;
    }

    @Override
    public void notificarPublicacao(Long compraDiretaId) {
        CompraDiretaPublicadaMensagem mensagem = CompraDiretaPublicadaMensagem.builder()
                .compraDiretaId(compraDiretaId)
                .build();
        rabbitTemplate.convertAndSend(exchange, routingKey, mensagem);
    }
}
