package br.com.desafio.compradireta.domain.usecase.compradireta.publicar;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import br.com.desafio.compradireta.domain.constant.StatusCompraDireta;
import br.com.desafio.compradireta.domain.entity.entities.CompraDireta;
import br.com.desafio.compradireta.domain.entity.entities.CompraDiretaFornecedor;
import br.com.desafio.compradireta.domain.entity.entities.Fornecedor;
import br.com.desafio.compradireta.domain.exception.NegocioException;
import br.com.desafio.compradireta.domain.exception.RecursoNaoEncontradoException;
import br.com.desafio.compradireta.domain.interfaces.dataprovider.ICompraDiretaDataProvider;
import br.com.desafio.compradireta.domain.interfaces.integration.INotificacaoCompraDiretaIntegration;
import br.com.desafio.compradireta.domain.usecase.compradireta.dto.CompraDiretaResumoOutput;

@ExtendWith(MockitoExtension.class)
class PublicarCompraDiretaUseCaseTest {

    @Mock
    private ICompraDiretaDataProvider compraDiretaDataProvider;
    @Mock
    private INotificacaoCompraDiretaIntegration notificacaoCompraDiretaIntegration;

    private PublicarCompraDiretaUseCase publicarCompraDiretaUseCase;

    @BeforeEach
    void setUp() {
        publicarCompraDiretaUseCase = PublicarCompraDiretaUseCase.builder()
                .compraDiretaDataProvider(compraDiretaDataProvider)
                .notificacaoCompraDiretaIntegration(notificacaoCompraDiretaIntegration)
                .build();
    }

    @Test
    void devePublicarCompraDiretaQuandoCompraEmRascunhoTest() {
        Fornecedor fornecedor = Fornecedor.builder().id(1L).razaoSocial("Alpha").email("alpha@teste.com").build();
        CompraDireta compraDireta = compraDiretaEmRascunho(fornecedor);
        when(compraDiretaDataProvider.buscarPorId(10L)).thenReturn(Optional.of(compraDireta));
        when(compraDiretaDataProvider.salvar(any(CompraDireta.class))).thenAnswer(invocation -> invocation.getArgument(0));

        CompraDiretaResumoOutput output = publicarCompraDiretaUseCase.executar(10L);

        assertEquals(StatusCompraDireta.PUBLICADA, output.getStatus());
        InOrder ordem = inOrder(compraDiretaDataProvider, notificacaoCompraDiretaIntegration);
        ordem.verify(compraDiretaDataProvider).salvar(compraDireta);
        ordem.verify(notificacaoCompraDiretaIntegration).notificarPublicacao(10L);
    }

    @Test
    void deveLancarNegocioExceptionQuandoCompraNaoEstaEmRascunhoTest() {
        CompraDireta compraDireta = compraDiretaEmRascunho(Fornecedor.builder().id(1L).build());
        compraDireta.setStatus(StatusCompraDireta.PUBLICADA);
        when(compraDiretaDataProvider.buscarPorId(10L)).thenReturn(Optional.of(compraDireta));

        assertThrows(NegocioException.class, () -> publicarCompraDiretaUseCase.executar(10L));

        verify(compraDiretaDataProvider, never()).salvar(any(CompraDireta.class));
        verify(notificacaoCompraDiretaIntegration, never()).notificarPublicacao(any());
    }

    @Test
    void deveLancarRecursoNaoEncontradoExceptionQuandoCompraNaoExisteTest() {
        when(compraDiretaDataProvider.buscarPorId(10L)).thenReturn(Optional.empty());

        assertThrows(RecursoNaoEncontradoException.class, () -> publicarCompraDiretaUseCase.executar(10L));

        verify(notificacaoCompraDiretaIntegration, never()).notificarPublicacao(any());
    }

    private CompraDireta compraDiretaEmRascunho(Fornecedor fornecedor) {
        CompraDireta compraDireta = CompraDireta.builder()
                .id(10L)
                .numero("CD-0001/2026")
                .status(StatusCompraDireta.RASCUNHO)
                .build();
        compraDireta.setFornecedoresConvidados(List.of(CompraDiretaFornecedor.builder()
                .compraDireta(compraDireta)
                .fornecedor(fornecedor)
                .build()));
        return compraDireta;
    }
}
