# Use cases, Inputs, Outputs e converters

**Escopo:** `<pkg>/domain/usecase/**`

## Organização

- Cada ação DEVE ter seu próprio pacote: `domain/usecase/<agregado>/<acao>/`, com `<agregado>` e
  `<acao>` em minúsculas sem separador (ex.: `compradireta/publicar`, `proposta/registrar`,
  `notificacao/listar`).
- A classe DEVE se chamar `<Acao><Agregado>UseCase` (verbo no infinitivo + substantivo):
  `PublicarCompraDiretaUseCase`, `RegistrarPropostaUseCase`, `ListarNotificacoesPorCompraUseCase`.
- Input da ação: `<Acao><Agregado>Input` no mesmo pacote. Output exclusivo: `<...>Output` no mesmo
  pacote. Converter: `converter/<Nome>Converter` no subpacote `converter/` da ação.
- Input/Output/converter usados por mais de uma ação DEVEM ir para `usecase/<agregado>/dto/`
  (ex.: `compradireta/dto/CompraDiretaResumoOutput` + `CompraDiretaResumoOutputConverter`).

## Classe de use case

- DEVE ser anotada com `@Builder` (Lombok) e ter dependências como campos `private final`.
- NÃO DEVE ter construtor manual, `@Component`, `@Service`, `@Autowired` nem `@Transactional`.
- DEVE expor um único método público `executar(...)`. Métodos auxiliares são `private`.
- DEVE receber um Input (ou o `Long id` quando só precisa do id) e retornar um Output —
  NUNCA retornar a entidade JPA para o controller.
- **Única exceção ao Output:** use case acionado só por consumidor de mensageria (sem controller,
  ex.: o que persiste `NotificacaoFornecedor`) DEVE retornar `void`, pois ninguém consome a
  resposta. Ele continua recebendo `Long id` ou Input e NUNCA retorna entidade.
- DEVE depender apenas de portas (`I<Nome>DataProvider`, `I<Nome>Integration`), interfaces de
  extended use case ou resolvedores de estratégia do domínio (ex.: `IApuracaoVencedorStrategyResolver`)
  — nunca de implementações concretas de adapter.

## Validação e erros

- Validação de regra DEVE usar `Validator.isTrue / notNull / notBlank`
  (`domain/validation/Validator.java`), que lança `NegocioException`, com mensagem em português
  explicando a regra.
- Recurso não encontrado DEVE usar
  `dataProvider.buscarPorId(id).orElseThrow(() -> new RecursoNaoEncontradoException("<Recurso> não encontrado(a)"))`.
- NÃO DEVE lançar `IllegalArgumentException`, `RuntimeException` genérica ou retornar `null` para
  sinalizar erro de negócio. Única exceção admitida em `domain/`: `IllegalStateException` no
  construtor de componentes de montagem (como `ApuracaoVencedorStrategyResolverImpl`, ver
  `strategy.md`) para impedir a subida da aplicação em caso de configuração inválida.

## Input / Output / converter

- Input: `@Getter @Setter @NoArgsConstructor @AllArgsConstructor` (é desserializado pelo Jackson e
  o controller faz `input.setId(id)`). Ex.: `compradireta/cancelar/CancelarCompraDiretaInput.java`.
- Output: `@Getter @Builder @AllArgsConstructor`, sem setters. Sub-objetos como `static class`
  internas com as mesmas anotações. Ex.: `compradireta/buscar/BuscarCompraDiretaOutput.java`.
- Converter: `public final class` com construtor `private` vazio e métodos `public static
  converter(...)`. Ex.: `notificacao/listar/converter/NotificacaoFornecedorOutputConverter.java`.

## Extended use case

Regra de negócio reutilizável e **sem efeito colateral** (não salva, não publica).

- Mora em `domain/usecase/extended/<agregado>/<regra>/`.
- DEVE ter interface `I<Regra><Agregado>ExtendedUseCase` e implementação
  `<Regra><Agregado>ExtendedUseCaseImpl` com `@Builder`, no mesmo pacote.
- Use cases DEVEM depender da **interface**, nunca da `Impl`.
- Bean registrado em `application/factory/extended/ExtendedUseCaseFactory.java`.
- Exemplo: `extended/compradireta/validarregras/IValidarRegrasCompraDiretaExtendedUseCase` +
  `ValidarRegrasCompraDiretaExtendedUseCaseImpl`.

## Exemplo correto

`domain/usecase/compradireta/cancelar/CancelarCompraDiretaUseCase.java`: `@Builder`, campo
`private final ICompraDiretaDataProvider`, `executar(CancelarCompraDiretaInput)`, busca com
`orElseThrow(RecursoNaoEncontradoException)`, valida com `Validator`, salva pela porta, retorna
`CompraDiretaResumoOutputConverter.converter(...)`.

## Contraexemplo

```java
@Service
public class PublicarCompraDiretaUseCase {
    @Autowired private CompraDiretaJpaRepository repository;   // ERRADO
    public CompraDireta executar(Long id) {                     // ERRADO: devolve entidade
        if (compra == null) throw new IllegalArgumentException(); // ERRADO
```
Por quê: anotação Spring no domínio, dependência de adapter em vez de porta, entidade vazando para
a API e exceção que o `GeneralExceptionHandler` transforma em 500.
