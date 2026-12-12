package br.com.desafio.compradireta.domain.usecase.compradireta.apurar.estrategia;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;

import org.junit.jupiter.api.Test;

import br.com.desafio.compradireta.domain.constant.CriterioJulgamento;
import br.com.desafio.compradireta.domain.exception.NegocioException;

class ApuracaoVencedorStrategyResolverImplTest {

    @Test
    void deveResolverEstrategiaCorretaQuandoCriterioRegistradoTest() {
        ApuracaoVencedorStrategyResolverImpl resolver = ApuracaoVencedorStrategyResolverImpl.builder()
                .estrategias(List.of(
                        MenorPrecoApuracaoStrategy.builder().build(),
                        MaiorDescontoApuracaoStrategy.builder().build(),
                        NaoSeAplicaApuracaoStrategy.builder().build()))
                .build();

        assertInstanceOf(MenorPrecoApuracaoStrategy.class, resolver.resolver(CriterioJulgamento.MENOR_PRECO));
        assertInstanceOf(MaiorDescontoApuracaoStrategy.class, resolver.resolver(CriterioJulgamento.MAIOR_DESCONTO));
        assertInstanceOf(NaoSeAplicaApuracaoStrategy.class, resolver.resolver(CriterioJulgamento.NAO_SE_APLICA));
    }

    @Test
    void deveLancarNegocioExceptionQuandoCriterioSemEstrategiaRegistradaTest() {
        ApuracaoVencedorStrategyResolverImpl resolver = ApuracaoVencedorStrategyResolverImpl.builder()
                .estrategias(List.of(MenorPrecoApuracaoStrategy.builder().build()))
                .build();

        assertThrows(NegocioException.class, () -> resolver.resolver(CriterioJulgamento.MAIOR_DESCONTO));
    }

    @Test
    void deveLancarNegocioExceptionQuandoCriterioNuloTest() {
        ApuracaoVencedorStrategyResolverImpl resolver = ApuracaoVencedorStrategyResolverImpl.builder()
                .estrategias(List.of(MenorPrecoApuracaoStrategy.builder().build()))
                .build();

        assertThrows(NegocioException.class, () -> resolver.resolver(null));
    }

    @Test
    void deveLancarIllegalStateExceptionQuandoDuasEstrategiasParaMesmoCriterioTest() {
        List<IApuracaoVencedorStrategy> duplicadas = List.of(
                MenorPrecoApuracaoStrategy.builder().build(),
                MenorPrecoApuracaoStrategy.builder().build());

        assertThrows(IllegalStateException.class, () -> ApuracaoVencedorStrategyResolverImpl.builder()
                .estrategias(duplicadas)
                .build());
    }
}
