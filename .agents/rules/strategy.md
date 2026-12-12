# Strategy — apuração de vencedor

**Escopo:** `<pkg>/domain/usecase/compradireta/apurar/**`,
`<pkg>/application/factory/usecase/CompraDiretaUseCaseFactory.java`

Implementação do padrão Strategy para apuração do fornecedor vencedor em
`ApurarVencedorCompraDiretaUseCase`.

## Regras

- DEVE existir uma interface de estratégia no domínio, e **uma implementação por valor de
  `CriterioJulgamento`** (`MENOR_PRECO`, `MAIOR_DESCONTO`, `NAO_SE_APLICA`).
- A interface DEVE declarar qual critério atende (ex.: `CriterioJulgamento getCriterio()`) e um
  método que recebe a compra e a lista de propostas e devolve a **proposta vencedora**, lançando
  `NegocioException` quando não é possível apurar. Esse contrato acomoda as duas naturezas:
  "comparar e escolher" (preço/desconto) e "validar exclusividade" (`NAO_SE_APLICA`: exige
  exatamente 1 proposta).
- As estratégias DEVEM ser puras (sem data provider, sem salvar) e ter `@Builder`.
- Estratégias, interface e resolvedor ficam em `domain/usecase/compradireta/apurar/` (ex.: subpacote
  `estrategia/`), não em `adapter` nem `application`.
- `ApurarVencedorCompraDiretaUseCase` NÃO DEVE conter `if`, `switch`, ternário ou `Map` literal
  que escolha o algoritmo pelo critério. Ele pede a estratégia ao resolvedor e a executa.
- A resolução DEVE ser polimórfica: a factory recebe `List<interface>` (todos os `@Bean`
  de estratégia) e monta o resolvedor indexando por `getCriterio()`. O resolvedor DEVE lançar
  `NegocioException` se não houver estratégia para o critério (ou critério nulo). Erros de montagem
  na subida (lista de estratégias nula, estratégia sem critério ou duas estratégias para o mesmo
  critério) DEVEM lançar `IllegalStateException` no construtor do resolvedor para impedir o
  bootstrap — esta é a única exceção não-domínio admitida em `domain/` (ver `use-case.md`), pois
  trata falha de configuração e não deve virar HTTP 422.
- Adicionar um 4º critério DEVE exigir apenas: novo valor no enum + nova classe de estratégia +
  novo `@Bean`. Nenhuma linha do use case muda.
- Após apurar, o use case DEVE: `setFornecedorVencedor(proposta.getFornecedor())`,
  `setStatus(HOMOLOGADA)`, `setDataHomologacao(LocalDateTime.now())`, salvar pela porta e retornar
  `CompraDiretaResumoOutputConverter.converter(...)`. As validações já existentes no use case
  (status e lista vazia) DEVEM ser mantidas.
- Empate (mesmo valor / desconto): regra de desempate DEVE ser explícita e testada — decisão do
  projeto: menor `prazoEntregaDias`, depois `dataEnvio` mais antiga.
- Campo obrigatório ausente: a estratégia `MENOR_PRECO` DEVE lançar `NegocioException`
  (via `Validator.notNull`) se alguma proposta tiver `valorProposto` nulo; a `MAIOR_DESCONTO`, se
  alguma tiver `percentualDesconto` nulo. NÃO DEVE ignorar a proposta silenciosamente.
  (`RegistrarPropostaUseCase` já impede isso na entrada; a estratégia valida de novo porque não
  pode depender de quem a chama.)

## Testes

- Uma classe de teste por estratégia, sem Mockito, cobrindo vencedor correto, empate e cenário
  inválido (`NAO_SE_APLICA` com 2 propostas → `NegocioException`; `MENOR_PRECO` com
  `valorProposto` nulo → `NegocioException`; `MAIOR_DESCONTO` com `percentualDesconto` nulo →
  `NegocioException`).
- Teste do resolvedor: devolve a estratégia certa para cada critério; lança para critério sem
  estratégia.
- Teste do use case: mocka data providers e o resolvedor/estratégia; verifica status `HOMOLOGADA`,
  vencedor e `salvar`.

## Exemplos reais no projeto

- Interface e resolvedor: `domain/usecase/compradireta/apurar/estrategia/IApuracaoVencedorStrategy.java`,
  `IApuracaoVencedorStrategyResolver.java` e `ApuracaoVencedorStrategyResolverImpl.java`
- Estratégias: `MenorPrecoApuracaoStrategy.java`, `MaiorDescontoApuracaoStrategy.java` e
  `NaoSeAplicaApuracaoStrategy.java` (mesmo pacote `apurar/estrategia/`)
- Use case e montagem: `ApurarVencedorCompraDiretaUseCase.java` e
  `application/factory/usecase/CompraDiretaUseCaseFactory.java`
- Referência complementar de regra pura:
  `domain/usecase/extended/compradireta/validarregras/ValidarRegrasCompraDiretaExtendedUseCaseImpl.java`

## Contraexemplo

```java
switch (compraDireta.getCriterioJulgamento()) {
    case MENOR_PRECO -> ...
    case MAIOR_DESCONTO -> ...
}   // ERRADO dentro de ApurarVencedorCompraDiretaUseCase
```
Por quê: cada critério novo obriga a editar o use case — exatamente o que o Strategy deve evitar.
