package br.com.desafio.compradireta.adapter.entrypoint.consumer.notificacao;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import br.com.desafio.compradireta.adapter.gateway.integration.notificacao.CompraDiretaPublicadaMensagem;
import br.com.desafio.compradireta.domain.exception.NegocioException;
import br.com.desafio.compradireta.domain.exception.RecursoNaoEncontradoException;
import br.com.desafio.compradireta.domain.usecase.notificacao.notificar.NotificarFornecedoresCompraDiretaUseCase;
import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class NotificacaoCompraDiretaConsumer {

    private static final Logger LOGGER = LoggerFactory.getLogger(NotificacaoCompraDiretaConsumer.class);

    private final NotificarFornecedoresCompraDiretaUseCase notificarFornecedoresCompraDiretaUseCase;

    @RabbitListener(queues = "${app.rabbitmq.notificacao-publicacao.queue}")
    public void consumir(CompraDiretaPublicadaMensagem mensagem) {
        if (mensagem == null || mensagem.getCompraDiretaId() == null) {
            LOGGER.warn("Mensagem inválida recebida na fila de notificação de publicação; encaminhando para DLQ");
            throw new AmqpRejectAndDontRequeueException("Mensagem de publicação de compra direta inválida");
        }

        try {
            notificarFornecedoresCompraDiretaUseCase.executar(mensagem.getCompraDiretaId());
        } catch (NegocioException | RecursoNaoEncontradoException ex) {
            LOGGER.warn("Erro não recuperável ao processar notificação da compra direta {}: {}",
                    mensagem.getCompraDiretaId(), ex.getMessage());
            throw new AmqpRejectAndDontRequeueException(ex.getMessage(), ex);
        }
    }
}
