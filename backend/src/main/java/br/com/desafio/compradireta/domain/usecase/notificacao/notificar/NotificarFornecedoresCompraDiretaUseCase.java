package br.com.desafio.compradireta.domain.usecase.notificacao.notificar;

import java.time.LocalDateTime;

import br.com.desafio.compradireta.domain.constant.StatusCompraDireta;
import br.com.desafio.compradireta.domain.constant.StatusNotificacao;
import br.com.desafio.compradireta.domain.entity.entities.CompraDireta;
import br.com.desafio.compradireta.domain.entity.entities.CompraDiretaFornecedor;
import br.com.desafio.compradireta.domain.entity.entities.Fornecedor;
import br.com.desafio.compradireta.domain.entity.entities.NotificacaoFornecedor;
import br.com.desafio.compradireta.domain.exception.RecursoNaoEncontradoException;
import br.com.desafio.compradireta.domain.interfaces.dataprovider.ICompraDiretaDataProvider;
import br.com.desafio.compradireta.domain.interfaces.dataprovider.INotificacaoFornecedorDataProvider;
import br.com.desafio.compradireta.domain.validation.Validator;
import lombok.Builder;

@Builder
public class NotificarFornecedoresCompraDiretaUseCase {

    private final ICompraDiretaDataProvider compraDiretaDataProvider;
    private final INotificacaoFornecedorDataProvider notificacaoFornecedorDataProvider;

    public void executar(Long compraDiretaId) {
        Validator.notNull(compraDiretaId, "O identificador da compra direta é obrigatório");

        CompraDireta compraDireta = compraDiretaDataProvider.buscarPorId(compraDiretaId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Compra direta não encontrada"));

        Validator.isTrue(compraDireta.getStatus() != StatusCompraDireta.RASCUNHO,
                "Não é possível notificar fornecedores de uma compra direta em RASCUNHO");

        for (CompraDiretaFornecedor convidado : compraDireta.getFornecedoresConvidados()) {
            notificarFornecedor(compraDireta, convidado.getFornecedor());
        }
    }

    private void notificarFornecedor(CompraDireta compraDireta, Fornecedor fornecedor) {
        if (notificacaoFornecedorDataProvider.existePorCompraDiretaEFornecedor(compraDireta.getId(),
                fornecedor.getId())) {
            return;
        }

        NotificacaoFornecedor notificacao = NotificacaoFornecedor.builder()
                .compraDireta(compraDireta)
                .fornecedor(fornecedor)
                .dataEnvio(LocalDateTime.now())
                .status(StatusNotificacao.ENVIADA)
                .build();

        notificacaoFornecedorDataProvider.salvar(notificacao);
    }
}
