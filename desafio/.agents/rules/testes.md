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
  testado montado em `@BeforeEach void setUp()` **pelo builder** do Lombok (não `@InjectMocks`).
- Classes sem dependências (ex.: extended use case, estratégias): sem Mockito, instância via
  `builder().build()` no `setUp()`. Ver `ValidarRegrasCompraDiretaExtendedUseCaseImplTest`.

## O que mockar e o que usar de verdade

| Mockar (`@Mock`) | Usar de verdade |
|---|---|
| portas `I<Nome>DataProvider` | entidades (`CompraDireta.builder()...`, `Fornecedor.builder()...`) |
| portas `I<Nome>Integration` | Inputs, Outputs, converters, `Validator` |
| interfaces de extended use case (`IValidarRegras...`) quando testa o use case que o usa | enums |
| estratégias quando testa o use case que as resolve | |

- `salvar` mockado DEVE devolver o argumento:
  `when(dp.salvar(any(X.class))).thenAnswer(inv -> inv.getArgument(0));`
- Efeito colateral (salvou, publicou, não duplicou) DEVE ser verificado com `verify(...)`,
  `verify(..., never())` ou `ArgumentCaptor`. Ex.: `CriarCompraDiretaUseCaseTest` verifica
  `validarRegrasCompraDiretaExtendedUseCase.executar(...)` e `compraDiretaDataProvider.salvar(...)`.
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
