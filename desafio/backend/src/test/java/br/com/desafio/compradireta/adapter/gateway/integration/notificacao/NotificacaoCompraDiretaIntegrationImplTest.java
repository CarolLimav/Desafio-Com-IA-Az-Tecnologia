package br.com.desafio.compradireta.adapter.gateway.integration.notificacao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

@ExtendWith(MockitoExtension.class)
class NotificacaoCompraDiretaIntegrationImplTest {

    private static final String EXCHANGE = "compra-direta.publicada.exchange";
    private static final String ROUTING_KEY = "compra-direta.publicada.notificacao";

    @Mock
    private RabbitTemplate rabbitTemplate;

    private NotificacaoCompraDiretaIntegrationImpl notificacaoCompraDiretaIntegration;

    @BeforeEach
    void setUp() {
        notificacaoCompraDiretaIntegration = new NotificacaoCompraDiretaIntegrationImpl(
                rabbitTemplate, EXCHANGE, ROUTING_KEY);
    }

    @Test
    void devePublicarMensagemNoRabbitMQQuandoNotificarPublicacaoTest() {
        notificacaoCompraDiretaIntegration.notificarPublicacao(10L);

        ArgumentCaptor<CompraDiretaPublicadaMensagem> captor =
                ArgumentCaptor.forClass(CompraDiretaPublicadaMensagem.class);
        verify(rabbitTemplate).convertAndSend(eq(EXCHANGE), eq(ROUTING_KEY), captor.capture());
        assertEquals(10L, captor.getValue().getCompraDiretaId());
    }
}
