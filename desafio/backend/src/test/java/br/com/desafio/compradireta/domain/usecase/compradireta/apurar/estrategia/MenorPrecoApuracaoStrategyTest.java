package br.com.desafio.compradireta.domain.usecase.compradireta.apurar.estrategia;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import br.com.desafio.compradireta.domain.constant.CriterioJulgamento;
import br.com.desafio.compradireta.domain.entity.entities.CompraDireta;
import br.com.desafio.compradireta.domain.entity.entities.Fornecedor;
import br.com.desafio.compradireta.domain.entity.entities.Proposta;
import br.com.desafio.compradireta.domain.exception.NegocioException;

class MenorPrecoApuracaoStrategyTest {

    private MenorPrecoApuracaoStrategy strategy;

    @BeforeEach
    void setUp() {
        strategy = MenorPrecoApuracaoStrategy.builder().build();
    }

    @Test
    void deveRetornarCriterioMenorPrecoQuandoConsultadoTest() {
        assertEquals(CriterioJulgamento.MENOR_PRECO, strategy.getCriterio());
    }

    @Test
    void deveEscolherPropostaComMenorValorQuandoMultiplasPropostasTest() {
        CompraDireta compra = CompraDireta.builder().id(1L).criterioJulgamento(CriterioJulgamento.MENOR_PRECO).build();
        Proposta cara = proposta(1L, "500.00", 5, LocalDateTime.of(2026, 10, 15, 10, 0));
        Proposta barata = proposta(2L, "320.50", 10, LocalDateTime.of(2026, 10, 15, 11, 0));
        Proposta intermediaria = proposta(3L, "410.00", 3, LocalDateTime.of(2026, 10, 15, 9, 0));

        Proposta vencedora = strategy.apurar(compra, List.of(cara, barata, intermediaria));

        assertEquals(2L, vencedora.getFornecedor().getId());
    }

    @Test
    void deveDesempatarPorMenorPrazoEntregaQuandoValoresIguaisTest() {
        CompraDireta compra = CompraDireta.builder().id(1L).criterioJulgamento(CriterioJulgamento.MENOR_PRECO).build();
        Proposta prazoMaior = proposta(1L, "300.00", 10, LocalDateTime.of(2026, 10, 15, 9, 0));
        Proposta prazoMenor = proposta(2L, "300.0", 4, LocalDateTime.of(2026, 10, 15, 12, 0));

        Proposta vencedora = strategy.apurar(compra, List.of(prazoMaior, prazoMenor));

        assertEquals(2L, vencedora.getFornecedor().getId());
    }

    @Test
    void deveDesempatarPorDataEnvioMaisAntigaQuandoValoresEPrazosIguaisTest() {
        CompraDireta compra = CompraDireta.builder().id(1L).criterioJulgamento(CriterioJulgamento.MENOR_PRECO).build();
        Proposta enviadaDepois = proposta(1L, "300.00", 5, LocalDateTime.of(2026, 10, 15, 14, 0));
        Proposta enviadaAntes = proposta(2L, "300.00", 5, LocalDateTime.of(2026, 10, 15, 10, 30));

        Proposta vencedora = strategy.apurar(compra, List.of(enviadaDepois, enviadaAntes));

        assertEquals(2L, vencedora.getFornecedor().getId());
    }

    @Test
    void deveLancarNegocioExceptionQuandoValorPropostoNuloTest() {
        CompraDireta compra = CompraDireta.builder().id(1L).criterioJulgamento(CriterioJulgamento.MENOR_PRECO).build();
        Proposta valida = proposta(1L, "250.00", 5, LocalDateTime.of(2026, 10, 15, 10, 0));
        Proposta semValor = Proposta.builder()
                .fornecedor(Fornecedor.builder().id(2L).build())
                .valorProposto(null)
                .prazoEntregaDias(3)
                .dataEnvio(LocalDateTime.of(2026, 10, 15, 11, 0))
                .build();

        assertThrows(NegocioException.class, () -> strategy.apurar(compra, List.of(valida, semValor)));
    }

    @Test
    void deveLancarNegocioExceptionQuandoListaDePropostasVaziaTest() {
        CompraDireta compra = CompraDireta.builder().id(1L).criterioJulgamento(CriterioJulgamento.MENOR_PRECO).build();

        assertThrows(NegocioException.class, () -> strategy.apurar(compra, List.of()));
    }

    private Proposta proposta(Long fornecedorId, String valor, int prazoDias, LocalDateTime dataEnvio) {
        return Proposta.builder()
                .fornecedor(Fornecedor.builder().id(fornecedorId).razaoSocial("Fornecedor " + fornecedorId).build())
                .valorProposto(new BigDecimal(valor))
                .prazoEntregaDias(prazoDias)
                .dataEnvio(dataEnvio)
                .build();
    }
}
