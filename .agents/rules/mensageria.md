# Mensageria (RabbitMQ)

**Escopo:** `<pkg>/application/config/rabbitmq/**`, `<pkg>/adapter/gateway/integration/**`,
`<pkg>/adapter/entrypoint/consumer/**`, `<pkg>/domain/interfaces/integration/**`,
`backend/src/main/resources/application.yml`

Fluxo implementado para a notificação de fornecedores na publicação de uma compra direta.

## Fluxo obrigatório

```
PublicarCompraDiretaUseCase ──porta──▶ I<...>Integration ──▶ <...>IntegrationImpl (RabbitTemplate)
      ──▶ exchange ──routing key──▶ fila ──▶ consumidor (adapter/entrypoint/consumer)
      ──▶ use case de domínio que persiste NotificacaoFornecedor (via INotificacaoFornecedorDataProvider)
                         falha após retentativas ──▶ DLX ──▶ DLQ
```

- A publicação e a persistência das notificações DEVEM se comunicar **somente pela fila**.
  `PublicarCompraDiretaUseCase` NÃO DEVE chamar o data provider de notificação nem o use case de
  notificação diretamente.
- O use case só DEVE disparar a mensagem **depois** de `compraDiretaDataProvider.salvar(...)`.

## Topologia e propriedades

- Nomes DEVEM vir de `application.yml`, num bloco próprio (`app.rabbitmq.notificacao-publicacao`),
  lido por uma classe `@ConfigurationProperties` em `application/config/rabbitmq/`. Nenhum nome de
  exchange/fila/routing key hardcoded em Java.
- Declaração (`Exchange`, `Queue`, `Binding`, conversor JSON) DEVE ficar em
  `application/config/rabbitmq/RabbitMQConfig.java` (`@Configuration`), como `SwaggerConfig` e
  `WebConfig` em `application/config/`.
- Topologia mínima: exchange principal + fila principal + binding; **dead-letter exchange + DLQ**,
  com a fila principal declarando `x-dead-letter-exchange` (e routing key de DLQ).
- Filas e exchanges DEVEM ser `durable`.
- Mensagens DEVEM ser JSON (`Jackson2JsonMessageConverter`), nunca serialização Java.

## Produtor

- Implementa a porta `domain/interfaces/integration/I<...>Integration`
  (ver `portas-e-adapters.md`) em `adapter/gateway/integration/<assunto>/`.
- Recebe `RabbitTemplate`, nome do exchange e routing key pelo construtor; o bean é criado na
  factory de integrações, que lê a classe de propriedades.
- O payload DEVE ser um DTO de mensagem próprio no adapter (record/classe com Lombok) contendo só
  identificadores (ex.: `compraDiretaId`) — NÃO DEVE serializar entidade JPA.

## Consumidor

- Fica em `adapter/entrypoint/consumer/<assunto>/`, com `@Component` + `@RabbitListener(queues =
  "${...}")`. É um adapter de **entrada**, igual a um controller: só converte a mensagem e chama um
  use case do domínio.
- A regra (carregar a compra, iterar convidados, persistir `NotificacaoFornecedor` com
  `StatusNotificacao.ENVIADA`) DEVE estar num use case em
  `domain/usecase/notificacao/<acao>/`, registrado em `DominioUseCaseFactory` e testado. Esse use
  case recebe `Long compraDiretaId` e retorna `void` (exceção prevista em `use-case.md`).
- **Idempotência obrigatória:** antes de salvar, DEVE checar
  `INotificacaoFornecedorDataProvider.existePorCompraDiretaEFornecedor(compraId, fornecedorId)` e
  pular o fornecedor já notificado. Reprocessar a mesma mensagem NÃO DEVE duplicar linhas.
  Reforçar com unique constraint em changeset novo (ver `persistencia.md`).

## Erro e reprocessamento

- `NegocioException` / `RecursoNaoEncontradoException` (mensagem inválida, compra inexistente) NÃO
  DEVEM ser reenfileiradas em loop nem consumir retentativas: o consumidor lança
  `AmqpRejectAndDontRequeueException` e o `RabbitRetryTemplateCustomizer` em `RabbitMQConfig`
  classifica essa exceção como não-retentável, encaminhando direto para a DLQ (combinado com
  `default-requeue-rejected: false`).
- Falhas transitórias DEVEM ter retentativa limitada (`spring.rabbitmq.listener.simple.retry.*`)
  e, esgotadas, ir para a DLQ.
- Reprocessar a DLQ (mover de volta para a fila principal) DEVE ser seguro graças à idempotência.

## Exemplos reais no projeto

- Propriedades e topologia: `application/config/rabbitmq/RabbitMQProperties.java` e `RabbitMQConfig.java`
- Porta e produtor: `domain/interfaces/integration/INotificacaoCompraDiretaIntegration.java`,
  `adapter/gateway/integration/notificacao/NotificacaoCompraDiretaIntegrationImpl.java` e
  `CompraDiretaPublicadaMensagem.java`
- Factory da integração: `application/factory/integration/IntegrationFactory.java`
- Consumidor e use case: `adapter/entrypoint/consumer/notificacao/NotificacaoCompraDiretaConsumer.java`
  e `domain/usecase/notificacao/notificar/NotificarFornecedoresCompraDiretaUseCase.java`

## Testes

- Teste unitário do use case de notificação: mocka `INotificacaoFornecedorDataProvider` e
  `ICompraDiretaDataProvider`; cenário `deveIgnorarFornecedorJaNotificadoQuandoMensagemReprocessadaTest`
  com `verify(..., never()).salvar(...)`.
- Teste de `PublicarCompraDiretaUseCase`: mocka a porta de integração e verifica que foi chamada
  com o id da compra salva; e que NÃO é chamada quando a compra não está em `RASCUNHO`.

## Contraexemplo

```java
// PublicarCompraDiretaUseCase
compraDiretaSalva.getFornecedoresConvidados()
    .forEach(c -> notificacaoFornecedorDataProvider.salvar(...));   // ERRADO
```
Por quê: chamada direta. O requisito exige que a comunicação passe estritamente pelo RabbitMQ.
