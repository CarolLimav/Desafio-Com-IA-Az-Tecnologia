# Testes

**Escopo:** `backend/src/test/java/**`

## Regras

- Teste DEVE ficar no **mesmo pacote** da classe testada, em `src/test/java`, com nome
  `<Classe>Test` (ex.: `domain/usecase/compradireta/publicar/PublicarCompraDiretaUseCaseTest.java`).
- Classe de teste e métodos DEVEM ser package-private (`class XTest`, `void deve...Test()`).
- Nome do método DEVE seguir `deve<Comportamento>Quando<Cenario>Test`, em português, camelCase.
  Ex.: `deveLancarNegocioExceptionQuandoCompraNaoEstaEmRascunhoTest`.
- Um comportamento por método. Cada regra de `Validator` da classe testada DEVE ter um cenário de
  falha que espera a exceção específica (`NegocioException` / `RecursoNaoEncontradoException`) com
  `assertThrows`.
- Estrutura AAA (Arrange, Act, Assert) separada por **linha em branco**, sem comentários
  `// Arrange`. Ver `RegistrarPropostaUseCaseTest#deveRegistrarPropostaComSucessoQuando...`.
- Classes com dependências: `@ExtendWith(MockitoExtension.class)`, dependências com `@Mock`, objeto
  testado montado em `@BeforeEach void setUp()` **pelo builder** do Lombok nas classes de `domain/`
  (ou por construtor explícito em adapters, que não usam `@Builder`) — nunca `@InjectMocks`.
- Classes sem dependências (ex.: extended use case, estratégias): sem Mockito, instância via
  `builder().build()` no `setUp()`. Ver `ValidarRegrasCompraDiretaExtendedUseCaseImplTest`.

## O que mockar e o que usar de verdade

| Mockar (`@Mock`) | Usar de verdade |
|---|---|
| portas `I<Nome>DataProvider` | entidades (`CompraDireta.builder()...`, `Fornecedor.builder()...`) |
| portas `I<Nome>Integration` | Inputs, Outputs, converters, `Validator` |
| interfaces de extended use case (`IValidarRegras...`) quando testa o use case que o usa | enums |
| resolvedor e estratégias (`IApuracaoVencedorStrategyResolver`, `IApuracaoVencedorStrategy`) quando testa o use case que as aciona | |

- `salvar` mockado DEVE devolver o argumento:
  `when(dp.salvar(any(X.class))).thenAnswer(inv -> inv.getArgument(0));`
- Efeito colateral (salvou, publicou, não duplicou) DEVE ser verificado com `verify(...)`,
  `verify(..., never())` ou `ArgumentCaptor`. Ex.: `CriarCompraDiretaUseCaseTest` verifica
  `validarRegrasCompraDiretaExtendedUseCase.executar(...)` e `compraDiretaDataProvider.salvar(...)`.
- Antes de escrever asserções sobre um Output ou entidade, DEVE conferir a definição real da classe
  (nunca assumir getters de memória). Em especial, `CompraDiretaResumoOutput` não expõe
  `fornecedorVencedor` nem `dataHomologacao`: para verificar vencedor e homologação (ex.: em
  `ApurarVencedorCompraDiretaUseCaseTest`), valide os campos de resumo no Output e faça asserções na
  entidade `CompraDireta` passada ao `salvar` (instância ou `ArgumentCaptor`).
- Massa de teste repetida DEVE ir para método `private` de fábrica no próprio teste
  (ex.: `compraDiretaEmRascunho(...)` em `PublicarCompraDiretaUseCaseTest`).
- Testes unitários NÃO DEVEM subir contexto Spring (`@SpringBootTest`), banco nem RabbitMQ.

## Exemplo correto

`backend/src/test/java/br/com/desafio/compradireta/domain/usecase/compradireta/publicar/PublicarCompraDiretaUseCaseTest.java`

## Contraexemplo

```java
@SpringBootTest
public class PublicarTest {
    @Autowired PublicarCompraDiretaUseCase useCase;
    @Test public void test1() { ... }
```
Por quê: sobe o contexto inteiro (depende de Postgres/RabbitMQ), nome não diz comportamento nem
cenário e foge do padrão Mockito + builder do projeto.
