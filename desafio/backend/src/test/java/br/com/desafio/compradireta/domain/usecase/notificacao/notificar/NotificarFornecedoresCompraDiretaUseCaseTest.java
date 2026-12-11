package br.com.desafio.compradireta.domain.usecase.notificacao.notificar;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import br.com.desafio.compradireta.domain.constant.StatusCompraDireta;
import br.com.desafio.compradireta.domain.constant.StatusNotificacao;
import br.com.desafio.compradireta.domain.entity.entities.CompraDireta;
import br.com.desafio.compradireta.domain.entity.entities.CompraDiretaFornecedor;
import br.com.desafio.compradireta.domain.entity.entities.Fornecedor;
import br.com.desafio.compradireta.domain.entity.entities.NotificacaoFornecedor;
import br.com.desafio.compradireta.domain.exception.NegocioException;
import br.com.desafio.compradireta.domain.exception.RecursoNaoEncontradoException;
import br.com.desafio.compradireta.domain.interfaces.dataprovider.ICompraDiretaDataProvider;
import br.com.desafio.compradireta.domain.interfaces.dataprovider.INotificacaoFornecedorDataProvider;

@ExtendWith(MockitoExtension.class)
class NotificarFornecedoresCompraDiretaUseCaseTest {

    @Mock
    private ICompraDiretaDataProvider compraDiretaDataProvider;
    @Mock
    private INotificacaoFornecedorDataProvider notificacaoFornecedorDataProvider;

    private NotificarFornecedoresCompraDiretaUseCase notificarFornecedoresCompraDiretaUseCase;

    @BeforeEach
    void setUp() {
        notificarFornecedoresCompraDiretaUseCase = NotificarFornecedoresCompraDiretaUseCase.builder()
                .compraDiretaDataProvider(compraDiretaDataProvider)
                .notificacaoFornecedorDataProvider(notificacaoFornecedorDataProvider)
                .build();
    }

    @Test
    void deveNotificarTodosOsFornecedoresConvidadosQuandoCompraPublicadaTest() {
        Fornecedor fornecedorAlpha = Fornecedor.builder().id(1L).razaoSocial("Alpha").build();
        Fornecedor fornecedorBeta = Fornecedor.builder().id(2L).razaoSocial("Beta").build();
        CompraDireta compraDireta = compraDiretaComConvidados(StatusCompraDireta.PUBLICADA,
                List.of(fornecedorAlpha, fornecedorBeta));
        when(compraDiretaDataProvider.buscarPorId(10L)).thenReturn(Optional.of(compraDireta));
        when(notificacaoFornecedorDataProvider.existePorCompraDiretaEFornecedor(10L, 1L)).thenReturn(false);
        when(notificacaoFornecedorDataProvider.existePorCompraDiretaEFornecedor(10L, 2L)).thenReturn(false);
        when(notificacaoFornecedorDataProvider.salvar(any(NotificacaoFornecedor.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        notificarFornecedoresCompraDiretaUseCase.executar(10L);

        ArgumentCaptor<NotificacaoFornecedor> captor = ArgumentCaptor.forClass(NotificacaoFornecedor.class);
        verify(notificacaoFornecedorDataProvider, times(2)).salvar(captor.capture());
        List<NotificacaoFornecedor> salvas = captor.getAllValues();
        assertEquals(1L, salvas.get(0).getFornecedor().getId());
        assertEquals(2L, salvas.get(1).getFornecedor().getId());
        assertEquals(StatusNotificacao.ENVIADA, salvas.get(0).getStatus());
        assertEquals(StatusNotificacao.ENVIADA, salvas.get(1).getStatus());
        assertNotNull(salvas.get(0).getDataEnvio());
        assertNotNull(salvas.get(1).getDataEnvio());
    }

    @Test
    void deveIgnorarFornecedorJaNotificadoQuandoMensagemReprocessadaTest() {
        Fornecedor fornecedor = Fornecedor.builder().id(1L).razaoSocial("Alpha").build();
        CompraDireta compraDireta = compraDiretaComConvidados(StatusCompraDireta.PUBLICADA, List.of(fornecedor));
        when(compraDiretaDataProvider.buscarPorId(10L)).thenReturn(Optional.of(compraDireta));
        when(notificacaoFornecedorDataProvider.existePorCompraDiretaEFornecedor(10L, 1L)).thenReturn(true);

        notificarFornecedoresCompraDiretaUseCase.executar(10L);

        verify(notificacaoFornecedorDataProvider, never()).salvar(any(NotificacaoFornecedor.class));
    }

    @Test
    void deveNotificarApenasFornecedoresPendentesQuandoReprocessamentoParcialTest() {
        Fornecedor jaNotificado = Fornecedor.builder().id(1L).razaoSocial("Alpha").build();
        Fornecedor pendente = Fornecedor.builder().id(2L).razaoSocial("Beta").build();
        CompraDireta compraDireta = compraDiretaComConvidados(StatusCompraDireta.PUBLICADA,
                List.of(jaNotificado, pendente));
        when(compraDiretaDataProvider.buscarPorId(10L)).thenReturn(Optional.of(compraDireta));
        when(notificacaoFornecedorDataProvider.existePorCompraDiretaEFornecedor(10L, 1L)).thenReturn(true);
        when(notificacaoFornecedorDataProvider.existePorCompraDiretaEFornecedor(10L, 2L)).thenReturn(false);
        when(notificacaoFornecedorDataProvider.salvar(any(NotificacaoFornecedor.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        notificarFornecedoresCompraDiretaUseCase.executar(10L);

        ArgumentCaptor<NotificacaoFornecedor> captor = ArgumentCaptor.forClass(NotificacaoFornecedor.class);
        verify(notificacaoFornecedorDataProvider, times(1)).salvar(captor.capture());
        assertEquals(2L, captor.getValue().getFornecedor().getId());
        assertEquals(StatusNotificacao.ENVIADA, captor.getValue().getStatus());
    }

    @Test
    void deveLancarNegocioExceptionQuandoCompraDiretaIdNuloTest() {
        assertThrows(NegocioException.class, () -> notificarFornecedoresCompraDiretaUseCase.executar(null));

        verify(compraDiretaDataProvider, never()).buscarPorId(any());
        verify(notificacaoFornecedorDataProvider, never()).salvar(any(NotificacaoFornecedor.class));
    }

    @Test
    void deveLancarRecursoNaoEncontradoExceptionQuandoCompraNaoExisteTest() {
        when(compraDiretaDataProvider.buscarPorId(99L)).thenReturn(Optional.empty());

        assertThrows(RecursoNaoEncontradoException.class, () -> notificarFornecedoresCompraDiretaUseCase.executar(99L));

        verify(notificacaoFornecedorDataProvider, never()).salvar(any(NotificacaoFornecedor.class));
    }

    @Test
    void deveLancarNegocioExceptionQuandoCompraEstaEmRascunhoTest() {
        Fornecedor fornecedor = Fornecedor.builder().id(1L).build();
        CompraDireta compraDireta = compraDiretaComConvidados(StatusCompraDireta.RASCUNHO, List.of(fornecedor));
        when(compraDiretaDataProvider.buscarPorId(10L)).thenReturn(Optional.of(compraDireta));

        assertThrows(NegocioException.class, () -> notificarFornecedoresCompraDiretaUseCase.executar(10L));

        verify(notificacaoFornecedorDataProvider, never()).salvar(any(NotificacaoFornecedor.class));
    }

    private CompraDireta compraDiretaComConvidados(StatusCompraDireta status, List<Fornecedor> fornecedores) {
        CompraDireta compraDireta = CompraDireta.builder()
                .id(10L)
                .numero("CD-0001/2026")
                .status(status)
                .build();
        List<CompraDiretaFornecedor> convidados = fornecedores.stream()
                .map(fornecedor -> CompraDiretaFornecedor.builder()
                        .compraDireta(compraDireta)
                        .fornecedor(fornecedor)
                        .build())
                .toList();
        compraDireta.setFornecedoresConvidados(convidados);
        return compraDireta;
    }
}
