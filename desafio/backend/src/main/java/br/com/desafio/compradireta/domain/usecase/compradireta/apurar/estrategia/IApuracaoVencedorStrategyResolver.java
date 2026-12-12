package br.com.desafio.compradireta.domain.usecase.compradireta.apurar.estrategia;

import br.com.desafio.compradireta.domain.constant.CriterioJulgamento;

public interface IApuracaoVencedorStrategyResolver {

    IApuracaoVencedorStrategy resolver(CriterioJulgamento criterioJulgamento);
}
