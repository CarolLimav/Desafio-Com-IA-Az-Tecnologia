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

class MaiorDescontoApuracaoStrategyTest {

    private MaiorDescontoApuracaoStrategy strategy;

    @BeforeEach
    void setUp() {
        strategy = MaiorDescontoApuracaoStrategy.builder().build();
    }

    @Test
    void deveRetornarCriterioMaiorDescontoQuandoConsultadoTest() {
        assertEquals(CriterioJulgamento.MAIOR_DESCONTO, strategy.getCriterio());
    }

    @Test
    void deveEscolherPropostaComMaiorDescontoQuandoMultiplasPropostasTest() {
        CompraDireta compra = CompraDireta.builder().id(1L).criterioJulgamento(CriterioJulgamento.MAIOR_DESCONTO).build();
        Proposta descontoMenor = proposta(1L, "5.00", 3, LocalDateTime.of(2026, 10, 15, 9, 0));
        Proposta descontoMaior = proposta(2L, "18.50", 10, LocalDateTime.of(2026, 10, 15, 11, 0));
        Proposta descontoMedio = proposta(3L, "12.00", 5, LocalDateTime.of(2026, 10, 15, 10, 0));

        Proposta vencedora = strategy.apurar(compra, List.of(descontoMenor, descontoMaior, descontoMedio));

        assertEquals(2L, vencedora.getFornecedor().getId());
    }

    @Test
    void deveDesempatarPorMenorPrazoEntregaQuandoDescontosIguaisTest() {
        CompraDireta compra = CompraDireta.builder().id(1L).criterioJulgamento(CriterioJulgamento.MAIOR_DESCONTO).build();
        Proposta prazoMaior = proposta(1L, "15.00", 8, LocalDateTime.of(2026, 10, 15, 8, 0));
        Proposta prazoMenor = proposta(2L, "15.0", 3, LocalDateTime.of(2026, 10, 15, 15, 0));

        Proposta vencedora = strategy.apurar(compra, List.of(prazoMaior, prazoMenor));

        assertEquals(2L, vencedora.getFornecedor().getId());
    }

    @Test
    void deveDesempatarPorDataEnvioMaisAntigaQuandoDescontosEPrazosIguaisTest() {
        CompraDireta compra = CompraDireta.builder().id(1L).criterioJulgamento(CriterioJulgamento.MAIOR_DESCONTO).build();
        Proposta enviadaDepois = proposta(1L, "15.00", 5, LocalDateTime.of(2026, 10, 15, 16, 0));
        Proposta enviadaAntes = proposta(2L, "15.00", 5, LocalDateTime.of(2026, 10, 15, 9, 0));

        Proposta vencedora = strategy.apurar(compra, List.of(enviadaDepois, enviadaAntes));

        assertEquals(2L, vencedora.getFornecedor().getId());
    }

    @Test
    void deveLancarNegocioExceptionQuandoPercentualDescontoNuloTest() {
        CompraDireta compra = CompraDireta.builder().id(1L).criterioJulgamento(CriterioJulgamento.MAIOR_DESCONTO).build();
        Proposta valida = proposta(1L, "10.00", 5, LocalDateTime.of(2026, 10, 15, 10, 0));
        Proposta semDesconto = Proposta.builder()
                .fornecedor(Fornecedor.builder().id(2L).build())
                .percentualDesconto(null)
                .prazoEntregaDias(3)
                .dataEnvio(LocalDateTime.of(2026, 10, 15, 11, 0))
                .build();

        assertThrows(NegocioException.class, () -> strategy.apurar(compra, List.of(valida, semDesconto)));
    }

    @Test
    void deveLancarNegocioExceptionQuandoListaDePropostasVaziaTest() {
        CompraDireta compra = CompraDireta.builder().id(1L).criterioJulgamento(CriterioJulgamento.MAIOR_DESCONTO).build();

        assertThrows(NegocioException.class, () -> strategy.apurar(compra, List.of()));
    }

    private Proposta proposta(Long fornecedorId, String desconto, int prazoDias, LocalDateTime dataEnvio) {
        return Proposta.builder()
                .fornecedor(Fornecedor.builder().id(fornecedorId).razaoSocial("Fornecedor " + fornecedorId).build())
                .percentualDesconto(new BigDecimal(desconto))
                .prazoEntregaDias(prazoDias)
                .dataEnvio(dataEnvio)
                .build();
    }
}
