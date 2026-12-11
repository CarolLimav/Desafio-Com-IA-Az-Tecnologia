# API REST

**Escopo:** `<pkg>/adapter/entrypoint/controller/**`

## Regras

- Um controller por agregado em `adapter/entrypoint/controller/<agregado>/<Agregado>Controller.java`,
  com `@RestController`, `@RequestMapping("/api/<recurso-no-plural-kebab-case>")`,
  `@RequiredArgsConstructor` e `@Tag` do springdoc.
- O controller DEVE receber **use cases** (campos `private final`) e NADA mais: NÃO DEVE injetar
  data provider, `JpaRepository` nem `RabbitTemplate`, e NÃO DEVE conter regra de negócio.
- Cada endpoint DEVE ter `@Operation(summary = "...")` em português e retornar `ResponseEntity<Output>`.
- Criação retorna `HttpStatus.CREATED`; demais, `ResponseEntity.ok(...)`.
- Id do path DEVE ser aplicado no Input com `input.setId(id)` / `input.setCompraDiretaId(id)` antes
  de chamar `executar`.
- Ações de transição de estado usam `POST /{id}/<acao>` (`/publicar`, `/cancelar`, `/apurar-vencedor`).
- Erros são tratados só em `exceptionhandler/GeneralExceptionHandler.java`
  (`NegocioException` → 422, `RecursoNaoEncontradoException` → 404, demais → 500 com
  `ErroResponse`). NÃO DEVE haver `try/catch` em controller.
- NÃO DEVE alterar os endpoints existentes: o frontend (`frontend/src/core/apiclient/**`) depende deles.

## Exemplo correto

`adapter/entrypoint/controller/compradireta/CompraDiretaController.java#apurarVencedor`

## Contraexemplo

```java
@PostMapping("/{id}/publicar")
public ResponseEntity<?> publicar(@PathVariable Long id) {
    try { ... rabbitTemplate.convertAndSend(...); }      // ERRADO
    catch (Exception e) { return ResponseEntity.badRequest().build(); }
```
Por quê: infraestrutura e regra no controller, e o `try/catch` esconde o mapeamento de erro padrão.
