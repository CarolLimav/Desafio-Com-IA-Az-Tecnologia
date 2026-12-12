package br.com.desafio.compradireta.domain.usecase.compradireta.apurar.estrategia;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import br.com.desafio.compradireta.domain.constant.CriterioJulgamento;
import br.com.desafio.compradireta.domain.entity.entities.CompraDireta;
import br.com.desafio.compradireta.domain.entity.entities.Fornecedor;
import br.com.desafio.compradireta.domain.entity.entities.Proposta;
import br.com.desafio.compradireta.domain.exception.NegocioException;

class NaoSeAplicaApuracaoStrategyTest {

    private NaoSeAplicaApuracaoStrategy strategy;

    @BeforeEach
    void setUp() {
        strategy = NaoSeAplicaApuracaoStrategy.builder().build();
    }

    @Test
    void deveRetornarCriterioNaoSeAplicaQuandoConsultadoTest() {
        assertEquals(CriterioJulgamento.NAO_SE_APLICA, strategy.getCriterio());
    }

    @Test
    void deveRetornarUnicaPropostaQuandoExatamenteUmaPropostaRegistradaTest() {
        CompraDireta compra = CompraDireta.builder().id(2L).criterioJulgamento(CriterioJulgamento.NAO_SE_APLICA).build();
        Proposta unica = proposta(4L);

        Proposta vencedora = strategy.apurar(compra, List.of(unica));

        assertEquals(4L, vencedora.getFornecedor().getId());
    }

    @Test
    void deveLancarNegocioExceptionQuandoMaisDeUmaPropostaRegistradaTest() {
        CompraDireta compra = CompraDireta.builder().id(2L).criterioJulgamento(CriterioJulgamento.NAO_SE_APLICA).build();
        List<Proposta> propostas = List.of(proposta(4L), proposta(5L));

        assertThrows(NegocioException.class, () -> strategy.apurar(compra, propostas));
    }

    @Test
    void deveLancarNegocioExceptionQuandoListaDePropostasVaziaTest() {
        CompraDireta compra = CompraDireta.builder().id(2L).criterioJulgamento(CriterioJulgamento.NAO_SE_APLICA).build();

        assertThrows(NegocioException.class, () -> strategy.apurar(compra, List.of()));
    }

    private Proposta proposta(Long fornecedorId) {
        return Proposta.builder()
                .fornecedor(Fornecedor.builder().id(fornecedorId).razaoSocial("Fornecedor " + fornecedorId).build())
                .prazoEntregaDias(15)
                .dataEnvio(LocalDateTime.of(2026, 10, 15, 10, 0))
                .build();
    }
}
