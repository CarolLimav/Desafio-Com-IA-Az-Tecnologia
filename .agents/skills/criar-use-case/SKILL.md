---
name: criar-use-case
description: Cria um use case novo no backend seguindo o padrão do projeto (pacote por ação, Input/Output/converter, @Builder, bean na factory e teste). Use quando pedirem "crie o use case X".
---

# Criar use case

Antes: leia `AGENTS.md`, `.agents/rules/use-case.md`, `injecao-dependencia.md` e `testes.md`.

## Entradas que você precisa ter

- Agregado (`compradireta`, `proposta`, `notificacao`, …) e ação (`publicar`, `listar`, …).
- Portas de que o use case depende (existentes em `domain/interfaces/**` ou a criar).
- Regras de validação e mensagens de erro (português).

Se faltar alguma, pergunte antes de gerar código.

## Passos

1. **Pacote**: `backend/src/main/java/br/com/desafio/compradireta/domain/usecase/<agregado>/<acao>/`.
2. **Input** (se receber mais que um id): `<Acao><Agregado>Input` com
   `@Getter @Setter @NoArgsConstructor @AllArgsConstructor`.
3. **Output**: reutilize `usecase/<agregado>/dto/*Output` se servir; senão crie no pacote da ação
   com `@Getter @Builder @AllArgsConstructor`.
4. **Converter**: `converter/<Nome>OutputConverter` — `public final class`, construtor `private`,
   `public static converter(...)`.
5. **Use case**: `@Builder`, dependências `private final` (interfaces), um `public executar(...)`,
   validações com `Validator`, `orElseThrow(RecursoNaoEncontradoException)`.
6. **Factory**: adicione `@Bean` em `application/factory/usecase/<Agregado>UseCaseFactory.java`
   (ou `DominioUseCaseFactory` para cadastros auxiliares e notificações) usando o builder.
7. **Teste**: `backend/src/test/java/.../domain/usecase/<agregado>/<acao>/<Classe>Test.java` com
   `@ExtendWith(MockitoExtension.class)`, `@Mock` nas portas, `setUp()` via builder, um teste de
   sucesso + um por regra de `Validator` + um de recurso não encontrado.
8. **Controller** (só se pedirem endpoint): ver `.agents/rules/api-rest.md`.
9. **Verifique**: `cd backend && mvn test -Dtest=<Classe>Test` e os greps de
   `.agents/rules/arquitetura.md`.

## Modelo

Copie a estrutura de `domain/usecase/compradireta/cancelar/` (`CancelarCompraDiretaUseCase` +
`CancelarCompraDiretaInput`) e de
`backend/src/test/java/.../compradireta/publicar/PublicarCompraDiretaUseCaseTest.java`.
