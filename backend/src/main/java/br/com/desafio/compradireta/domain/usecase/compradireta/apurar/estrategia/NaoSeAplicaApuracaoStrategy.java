package br.com.desafio.compradireta.domain.usecase.compradireta.apurar.estrategia;

import java.util.List;

import br.com.desafio.compradireta.domain.constant.CriterioJulgamento;
import br.com.desafio.compradireta.domain.entity.entities.CompraDireta;
import br.com.desafio.compradireta.domain.entity.entities.Proposta;
import br.com.desafio.compradireta.domain.validation.Validator;
import lombok.Builder;

@Builder
public class NaoSeAplicaApuracaoStrategy implements IApuracaoVencedorStrategy {

    @Override
    public CriterioJulgamento getCriterio() {
        return CriterioJulgamento.NAO_SE_APLICA;
    }

    @Override
    public Proposta apurar(CompraDireta compraDireta, List<Proposta> propostas) {
        Validator.isTrue(propostas != null && !propostas.isEmpty(),
                "Não é possível apurar o vencedor sem propostas registradas");
        Validator.isTrue(propostas.size() == 1,
                "Para o critério NAO_SE_APLICA (inexigibilidade) deve existir exatamente 1 proposta registrada");

        return propostas.get(0);
    }
}
