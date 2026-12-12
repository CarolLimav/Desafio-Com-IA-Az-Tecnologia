package br.com.desafio.compradireta.domain.usecase.compradireta.apurar.estrategia;

import java.util.Comparator;
import java.util.List;

import br.com.desafio.compradireta.domain.constant.CriterioJulgamento;
import br.com.desafio.compradireta.domain.entity.entities.CompraDireta;
import br.com.desafio.compradireta.domain.entity.entities.Proposta;
import br.com.desafio.compradireta.domain.exception.NegocioException;
import br.com.desafio.compradireta.domain.validation.Validator;
import lombok.Builder;

@Builder
public class MaiorDescontoApuracaoStrategy implements IApuracaoVencedorStrategy {

    @Override
    public CriterioJulgamento getCriterio() {
        return CriterioJulgamento.MAIOR_DESCONTO;
    }

    @Override
    public Proposta apurar(CompraDireta compraDireta, List<Proposta> propostas) {
        Validator.isTrue(propostas != null && !propostas.isEmpty(),
                "Não é possível apurar o vencedor sem propostas registradas");

        for (Proposta proposta : propostas) {
            Validator.notNull(proposta.getPercentualDesconto(),
                    "Todas as propostas devem informar o percentual de desconto para o critério MAIOR_DESCONTO");
        }

        Comparator<Proposta> comparador = Comparator
                .comparing(Proposta::getPercentualDesconto, Comparator.reverseOrder())
                .thenComparing(Proposta::getPrazoEntregaDias, Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparing(Proposta::getDataEnvio, Comparator.nullsLast(Comparator.naturalOrder()));

        return propostas.stream()
                .min(comparador)
                .orElseThrow(() -> new NegocioException("Não foi possível apurar o vencedor para MAIOR_DESCONTO"));
    }
}
