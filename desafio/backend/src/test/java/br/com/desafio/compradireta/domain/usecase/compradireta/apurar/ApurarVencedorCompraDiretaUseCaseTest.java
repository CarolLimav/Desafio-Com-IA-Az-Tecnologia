package br.com.desafio.compradireta.domain.usecase.compradireta.apurar;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import br.com.desafio.compradireta.domain.constant.CriterioJulgamento;
import br.com.desafio.compradireta.domain.constant.StatusCompraDireta;
import br.com.desafio.compradireta.domain.entity.entities.CompraDireta;
import br.com.desafio.compradireta.domain.entity.entities.Fornecedor;
import br.com.desafio.compradireta.domain.entity.entities.Proposta;
import br.com.desafio.compradireta.domain.exception.NegocioException;
import br.com.desafio.compradireta.domain.exception.RecursoNaoEncontradoException;
import br.com.desafio.compradireta.domain.interfaces.dataprovider.ICompraDiretaDataProvider;
import br.com.desafio.compradireta.domain.interfaces.dataprovider.IPropostaDataProvider;
import br.com.desafio.compradireta.domain.usecase.compradireta.apurar.estrategia.IApuracaoVencedorStrategy;
import br.com.desafio.compradireta.domain.usecase.compradireta.apurar.estrategia.IApuracaoVencedorStrategyResolver;
import br.com.desafio.compradireta.domain.usecase.compradireta.dto.CompraDiretaResumoOutput;

@ExtendWith(MockitoExtension.class)
class ApurarVencedorCompraDiretaUseCaseTest {

    @Mock
    private ICompraDiretaDataProvider compraDiretaDataProvider;
    @Mock
    private IPropostaDataProvider propostaDataProvider;
    @Mock
    private IApuracaoVencedorStrategyResolver apuracaoVencedorStrategyResolver;
    @Mock
    private IApuracaoVencedorStrategy estrategia;

    private ApurarVencedorCompraDiretaUseCase apurarVencedorCompraDiretaUseCase;

    @BeforeEach
    void setUp() {
        apurarVencedorCompraDiretaUseCase = ApurarVencedorCompraDiretaUseCase.builder()
                .compraDiretaDataProvider(compraDiretaDataProvider)
                .propostaDataProvider(propostaDataProvider)
                .apuracaoVencedorStrategyResolver(apuracaoVencedorStrategyResolver)
                .build();
    }

    @Test
    void deveHomologarCompraEDefinirVencedorQuandoCompraPublicadaComPropostasTest() {
        CompraDireta compra = compraDireta(StatusCompraDireta.PUBLICADA, CriterioJulgamento.MENOR_PRECO);
        Fornecedor vencedor = Fornecedor.builder().id(2L).razaoSocial("Beta").build();
        Proposta propostaVencedora = Proposta.builder()
                .id(20L)
                .compraDireta(compra)
                .fornecedor(vencedor)
                .valorProposto(new BigDecimal("150.00"))
                .prazoEntregaDias(5)
                .dataEnvio(LocalDateTime.of(2026, 10, 15, 10, 0))
                .build();
        List<Proposta> propostas = List.of(propostaVencedora);
        when(compraDiretaDataProvider.buscarPorId(10L)).thenReturn(Optional.of(compra));
        when(propostaDataProvider.listarPorCompraDireta(10L)).thenReturn(propostas);
        when(apuracaoVencedorStrategyResolver.resolver(CriterioJulgamento.MENOR_PRECO)).thenReturn(estrategia);
        when(estrategia.apurar(compra, propostas)).thenReturn(propostaVencedora);
        when(compraDiretaDataProvider.salvar(any(CompraDireta.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        CompraDiretaResumoOutput output = apurarVencedorCompraDiretaUseCase.executar(10L);

        assertEquals(StatusCompraDireta.HOMOLOGADA, output.getStatus());
        assertEquals(10L, output.getId());
        assertNotNull(compra.getDataHomologacao());
        assertEquals(vencedor, compra.getFornecedorVencedor());
        verify(apuracaoVencedorStrategyResolver).resolver(CriterioJulgamento.MENOR_PRECO);
        verify(estrategia).apurar(compra, propostas);
        verify(compraDiretaDataProvider).salvar(compra);
    }

    @Test
    void deveHomologarCompraQuandoCompraEmJulgamentoComPropostasTest() {
        CompraDireta compra = compraDireta(StatusCompraDireta.EM_JULGAMENTO, CriterioJulgamento.MAIOR_DESCONTO);
        Fornecedor vencedor = Fornecedor.builder().id(3L).razaoSocial("Gamma").build();
        Proposta propostaVencedora = Proposta.builder()
                .id(30L)
                .compraDireta(compra)
                .fornecedor(vencedor)
                .percentualDesconto(new BigDecimal("20.00"))
                .prazoEntregaDias(4)
                .dataEnvio(LocalDateTime.of(2026, 10, 15, 11, 0))
                .build();
        List<Proposta> propostas = List.of(propostaVencedora);
        when(compraDiretaDataProvider.buscarPorId(10L)).thenReturn(Optional.of(compra));
        when(propostaDataProvider.listarPorCompraDireta(10L)).thenReturn(propostas);
        when(apuracaoVencedorStrategyResolver.resolver(CriterioJulgamento.MAIOR_DESCONTO)).thenReturn(estrategia);
        when(estrategia.apurar(compra, propostas)).thenReturn(propostaVencedora);
        when(compraDiretaDataProvider.salvar(any(CompraDireta.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        CompraDiretaResumoOutput output = apurarVencedorCompraDiretaUseCase.executar(10L);

        assertEquals(StatusCompraDireta.HOMOLOGADA, output.getStatus());
        assertEquals(vencedor, compra.getFornecedorVencedor());
        assertNotNull(compra.getDataHomologacao());
        verify(compraDiretaDataProvider).salvar(compra);
    }

    @Test
    void deveLancarRecursoNaoEncontradoExceptionQuandoCompraNaoExisteTest() {
        when(compraDiretaDataProvider.buscarPorId(99L)).thenReturn(Optional.empty());

        assertThrows(RecursoNaoEncontradoException.class, () -> apurarVencedorCompraDiretaUseCase.executar(99L));

        verify(compraDiretaDataProvider, never()).salvar(any(CompraDireta.class));
    }

    @Test
    void deveLancarNegocioExceptionQuandoCompraNaoEstaPublicadaNemEmJulgamentoTest() {
        CompraDireta compra = compraDireta(StatusCompraDireta.RASCUNHO, CriterioJulgamento.MENOR_PRECO);
        when(compraDiretaDataProvider.buscarPorId(10L)).thenReturn(Optional.of(compra));

        assertThrows(NegocioException.class, () -> apurarVencedorCompraDiretaUseCase.executar(10L));

        verify(propostaDataProvider, never()).listarPorCompraDireta(any());
        verify(compraDiretaDataProvider, never()).salvar(any(CompraDireta.class));
    }

    @Test
    void deveLancarNegocioExceptionQuandoNaoExistemPropostasRegistradasTest() {
        CompraDireta compra = compraDireta(StatusCompraDireta.PUBLICADA, CriterioJulgamento.MENOR_PRECO);
        when(compraDiretaDataProvider.buscarPorId(10L)).thenReturn(Optional.of(compra));
        when(propostaDataProvider.listarPorCompraDireta(10L)).thenReturn(List.of());

        assertThrows(NegocioException.class, () -> apurarVencedorCompraDiretaUseCase.executar(10L));

        verify(apuracaoVencedorStrategyResolver, never()).resolver(any());
        verify(compraDiretaDataProvider, never()).salvar(any(CompraDireta.class));
    }

    private CompraDireta compraDireta(StatusCompraDireta status, CriterioJulgamento criterio) {
        return CompraDireta.builder()
                .id(10L)
                .numero("CD-0001/2026")
                .status(status)
                .criterioJulgamento(criterio)
                .build();
    }
}
