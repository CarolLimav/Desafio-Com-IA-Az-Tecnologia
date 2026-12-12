# Injeção de dependência

**Escopo:** `<pkg>/domain/**`, `<pkg>/adapter/**`, `<pkg>/application/factory/**`, `<pkg>/application/config/**`

## Onde cada bean é montado

| Bean | Factory (`application/factory/`) |
|---|---|
| Data providers | `dataprovider/DataProviderFactory.java` |
| Integrações (`I<Assunto>Integration`) | `integration/IntegrationFactory.java` |
| Extended use cases | `extended/ExtendedUseCaseFactory.java` |
| Use cases de compra direta | `usecase/CompraDiretaUseCaseFactory.java` |
| Use cases de proposta | `usecase/PropostaUseCaseFactory.java` |
| Use cases de cadastros auxiliares e notificações (fornecedor, unidade, categoria, notificação) | `usecase/DominioUseCaseFactory.java` |
| Estratégias e resolvedor de apuração | `usecase/CompraDiretaUseCaseFactory.java` (ver `strategy.md`) |

## Regras

- Classes de `domain/` NÃO DEVEM ter `@Component`, `@Service`, `@Repository`, `@Autowired`,
  `@Value`, `@Configuration`, `@Bean` nem `@RabbitListener`.
- Implementações em `adapter/gateway/**` também NÃO DEVEM ter anotação de componente: são criadas
  com `new` dentro de um `@Bean`.
- Todo use case novo DEVE ter um `@Bean` na factory do seu agregado, montado com o builder do
  Lombok (`XUseCase.builder()....build()`), recebendo as dependências como **parâmetros do método
  `@Bean`** tipados pela **interface** (porta / extended).
- O nome do método `@Bean` DEVE ser o nome da classe (ou da interface sem o `I`) em lowerCamelCase.
- Ao adicionar uma dependência a um use case existente, DEVE atualizar o `@Bean` dele na factory
  **e** o `setUp()` do teste correspondente.
- Anotações Spring SÓ SÃO permitidas em:
  - `application/factory/**` e `application/config/**` (`@Configuration`, `@Bean`,
    `@ConfigurationProperties`, `@EnableConfigurationProperties`);
  - `adapter/entrypoint/**` (`@RestController`, `@RestControllerAdvice`, `@RequiredArgsConstructor`
    para injetar use cases; `@Component` + `@RabbitListener` para consumidores).

## Exemplo correto

`application/factory/usecase/CompraDiretaUseCaseFactory#publicarCompraDiretaUseCase`:

```java
@Bean
public PublicarCompraDiretaUseCase publicarCompraDiretaUseCase(
        ICompraDiretaDataProvider compraDiretaDataProvider,
        INotificacaoCompraDiretaIntegration notificacaoCompraDiretaIntegration) {
    return PublicarCompraDiretaUseCase.builder()
            .compraDiretaDataProvider(compraDiretaDataProvider)
            .notificacaoCompraDiretaIntegration(notificacaoCompraDiretaIntegration)
            .build();
}
```

## Contraexemplo

```java
@Component
@RequiredArgsConstructor
public class PublicarCompraDiretaUseCase { ... }   // ERRADO
```
Por quê: o domínio passa a depender do container do Spring e o bean deixa de ser declarado na
factory, quebrando o ponto único de montagem que o projeto usa.
