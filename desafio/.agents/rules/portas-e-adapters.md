# Portas e adapters

**Escopo:** `<pkg>/domain/interfaces/**`, `<pkg>/adapter/gateway/**`

O domínio só acessa recurso externo por uma **porta** (interface) declarada no próprio domínio.

## Data providers (persistência) — padrão existente

- Porta: `domain/interfaces/dataprovider/I<Entidade>DataProvider.java`.
- Implementação: `adapter/gateway/dataprovider/<entidade>/<Entidade>DataProviderImpl.java`.
- Repositório Spring Data: `adapter/gateway/dataprovider/<entidade>/<Entidade>JpaRepository.java`,
  no mesmo pacote da Impl, estendendo `JpaRepository<Entidade, Long>`.
- Métodos da porta DEVEM ter nomes em português, no padrão já usado:
  `salvar`, `buscarPorId` (retorna `Optional`), `listarTodos/listarTodas`, `listarPorIds`,
  `listarPorCompraDireta`, `buscarPorCompraDiretaEFornecedor`, `existePorCompraDiretaEFornecedor`,
  `contarPorAno`. Os nomes em inglês do Spring Data (`findBy…`, `existsBy…`) ficam só no
  `JpaRepository`.
- A Impl DEVE receber o `JpaRepository` por **construtor explícito** e NÃO DEVE ter
  `@Component`/`@Repository`/`@Autowired`.
- A porta NÃO DEVE expor tipos de Spring (`Page`, `Pageable`, `Specification`…).

## Integrações (recursos externos não-banco)

Para RabbitMQ e qualquer próximo recurso externo, adotamos o mesmo formato dos data providers:

- Porta: `domain/interfaces/integration/I<Assunto>Integration.java`
  (ex.: `INotificacaoCompraDiretaIntegration`).
- Implementação: `adapter/gateway/integration/<assunto>/<Assunto>IntegrationImpl.java`.
- Os parâmetros e retornos da porta DEVEM ser tipos do domínio ou primitivos/`Long`/`String` —
  NUNCA `Message`, `RabbitTemplate` ou DTO de mensageria.
- Mesmas restrições da Impl de data provider: construtor explícito, sem anotação Spring.

## Exemplo correto

- Porta: `domain/interfaces/dataprovider/INotificacaoFornecedorDataProvider.java`
- Impl: `adapter/gateway/dataprovider/notificacao/NotificacaoFornecedorDataProviderImpl.java`
- Repo: `adapter/gateway/dataprovider/notificacao/NotificacaoFornecedorJpaRepository.java`
- Ligação: `application/factory/dataprovider/DataProviderFactory#notificacaoFornecedorDataProvider`
- Integração RabbitMQ: `INotificacaoCompraDiretaIntegration` →
  `adapter/gateway/integration/notificacao/NotificacaoCompraDiretaIntegrationImpl.java` →
  `application/factory/integration/IntegrationFactory#notificacaoCompraDiretaIntegration`

## Contraexemplo

```java
// domain/interfaces/integration/INotificacaoCompraDiretaIntegration.java
void publicar(org.springframework.amqp.core.Message mensagem); // ERRADO
```
Por quê: a porta passa a depender do framework e o use case teria de montar a mensagem AMQP.
A porta recebe dado de domínio (ex.: `Long compraDiretaId`); a serialização é do adapter.
