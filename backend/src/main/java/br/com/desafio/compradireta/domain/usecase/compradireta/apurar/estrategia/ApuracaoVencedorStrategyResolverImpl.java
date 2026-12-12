package br.com.desafio.compradireta.domain.usecase.compradireta.apurar.estrategia;

import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import br.com.desafio.compradireta.domain.constant.CriterioJulgamento;
import br.com.desafio.compradireta.domain.validation.Validator;
import lombok.Builder;

public class ApuracaoVencedorStrategyResolverImpl implements IApuracaoVencedorStrategyResolver {

    private final Map<CriterioJulgamento, IApuracaoVencedorStrategy> estrategiasPorCriterio;

    @Builder
    public ApuracaoVencedorStrategyResolverImpl(List<IApuracaoVencedorStrategy> estrategias) {
        if (estrategias == null) {
            throw new IllegalStateException("A lista de estratégias de apuração não pode ser nula");
        }

        Map<CriterioJulgamento, IApuracaoVencedorStrategy> mapa = new EnumMap<>(CriterioJulgamento.class);
        for (IApuracaoVencedorStrategy estrategia : estrategias) {
            CriterioJulgamento criterio = estrategia.getCriterio();
            if (criterio == null) {
                throw new IllegalStateException("Estratégia de apuração sem critério de julgamento definido: "
                        + estrategia.getClass().getSimpleName());
            }
            if (mapa.containsKey(criterio)) {
                throw new IllegalStateException("Mais de uma estratégia de apuração registrada para o critério: "
                        + criterio);
            }
            mapa.put(criterio, estrategia);
        }

        this.estrategiasPorCriterio = Collections.unmodifiableMap(mapa);
    }

    @Override
    public IApuracaoVencedorStrategy resolver(CriterioJulgamento criterioJulgamento) {
        Validator.notNull(criterioJulgamento, "O critério de julgamento é obrigatório para apurar o vencedor");

        IApuracaoVencedorStrategy estrategia = estrategiasPorCriterio.get(criterioJulgamento);
        Validator.notNull(estrategia,
                "Nenhuma estratégia de apuração encontrada para o critério: " + criterioJulgamento);

        return estrategia;
    }
}
