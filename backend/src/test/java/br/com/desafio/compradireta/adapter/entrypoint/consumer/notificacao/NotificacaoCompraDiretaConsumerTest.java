package br.com.desafio.compradireta.adapter.entrypoint.consumer.notificacao;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;

import br.com.desafio.compradireta.adapter.gateway.integration.notificacao.CompraDiretaPublicadaMensagem;
import br.com.desafio.compradireta.domain.exception.NegocioException;
import br.com.desafio.compradireta.domain.exception.RecursoNaoEncontradoException;
import br.com.desafio.compradireta.domain.usecase.notificacao.notificar.NotificarFornecedoresCompraDiretaUseCase;

@ExtendWith(MockitoExtension.class)
class NotificacaoCompraDiretaConsumerTest {

    @Mock
    private NotificarFornecedoresCompraDiretaUseCase notificarFornecedoresCompraDiretaUseCase;

    private NotificacaoCompraDiretaConsumer consumer;

    @BeforeEach
    void setUp() {
        consumer = new NotificacaoCompraDiretaConsumer(notificarFornecedoresCompraDiretaUseCase);
    }

    @Test
    void deveAcionarUseCaseQuandoMensagemValidaRecebidaTest() {
        CompraDiretaPublicadaMensagem mensagem = CompraDiretaPublicadaMensagem.builder()
                .compraDiretaId(10L)
                .build();

        consumer.consumir(mensagem);

        verify(notificarFornecedoresCompraDiretaUseCase).executar(10L);
    }

    @Test
    void deveRejeitarSemReenfileirarQuandoMensagemNulaTest() {
        assertThrows(AmqpRejectAndDontRequeueException.class, () -> consumer.consumir(null));

        verify(notificarFornecedoresCompraDiretaUseCase, never()).executar(any());
    }

    @Test
    void deveRejeitarSemReenfileirarQuandoCompraDiretaIdNuloTest() {
        CompraDiretaPublicadaMensagem mensagem = new CompraDiretaPublicadaMensagem(null);

        assertThrows(AmqpRejectAndDontRequeueException.class, () -> consumer.consumir(mensagem));

        verify(notificarFornecedoresCompraDiretaUseCase, never()).executar(any());
    }

    @Test
    void deveRejeitarSemReenfileirarQuandoCompraNaoEncontradaTest() {
        CompraDiretaPublicadaMensagem mensagem = new CompraDiretaPublicadaMensagem(99L);
        doThrow(new RecursoNaoEncontradoException("Compra direta não encontrada"))
                .when(notificarFornecedoresCompraDiretaUseCase).executar(99L);

        assertThrows(AmqpRejectAndDontRequeueException.class, () -> consumer.consumir(mensagem));
    }

    @Test
    void deveRejeitarSemReenfileirarQuandoRegraDeNegocioVioladaTest() {
        CompraDiretaPublicadaMensagem mensagem = new CompraDiretaPublicadaMensagem(10L);
        doThrow(new NegocioException("Compra direta em RASCUNHO"))
                .when(notificarFornecedoresCompraDiretaUseCase).executar(10L);

        assertThrows(AmqpRejectAndDontRequeueException.class, () -> consumer.consumir(mensagem));
    }

    @Test
    void devePropagarExcecaoQuandoOcorrerFalhaTransitoriaTest() {
        CompraDiretaPublicadaMensagem mensagem = new CompraDiretaPublicadaMensagem(10L);
        doThrow(new IllegalStateException("Falha temporária de conexão"))
                .when(notificarFornecedoresCompraDiretaUseCase).executar(10L);

        assertThrows(IllegalStateException.class, () -> consumer.consumir(mensagem));
    }
}
