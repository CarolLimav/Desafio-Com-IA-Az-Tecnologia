# Arquitetura em camadas

**Escopo:** `backend/src/main/java/br/com/desafio/compradireta/**` (abreviado `<pkg>`)

## Camadas

| Camada | Pacote | O que mora aqui |
|---|---|---|
| Domínio | `<pkg>/domain` | enums (`constant/`), entidades JPA (`entity/entities/`), exceções (`exception/`), portas (`interfaces/`), use cases (`usecase/`), `validation/Validator` |
| Adapter | `<pkg>/adapter` | entrada: `entrypoint/controller/` (REST) e, para mensageria, `entrypoint/consumer/`; saída: `gateway/dataprovider/` (JPA) e `gateway/integration/` (recursos externos, ex. RabbitMQ) |
| Aplicação | `<pkg>/application` | `factory/` (montagem de beans) e `config/` (infraestrutura: Swagger, CORS, RabbitMQ) |

## Regras

- O pacote `domain` NÃO DEVE importar `org.springframework.*`, `<pkg>.adapter.*` nem `<pkg>.application.*`.
- `jakarta.persistence.*` SÓ PODE aparecer em `domain/entity/entities/`.
- Lombok é permitido em todas as camadas.
- O pacote `adapter` NÃO DEVE importar `<pkg>.application.*`. Valores de configuração (nomes de
  exchange, routing key etc.) chegam ao adapter pelo construtor, passados pela factory.
- O pacote `application` PODE importar `domain` e `adapter` — é ele quem liga as duas pontas.
- Toda classe nova DEVE ir para o pacote da tabela acima que corresponde ao seu papel; não crie
  pacotes de primeiro nível novos (`service/`, `util/`, `infra/`…).
- Enum de domínio novo DEVE ir em `domain/constant/`.
- Exceção de domínio DEVE ser `NegocioException` (regra violada → HTTP 422) ou
  `RecursoNaoEncontradoException` (→ HTTP 404). NÃO DEVE ser criada outra sem pedir.

## Verificação (todos devem retornar vazio)

Git Bash / Linux:

```bash
cd backend/src/main/java/br/com/desafio/compradireta
grep -rln "org.springframework" domain
grep -rln "compradireta.adapter\|compradireta.application" domain
grep -rln "compradireta.application" adapter
grep -rln "jakarta.persistence" domain | grep -v entity/entities
```

PowerShell (Windows):

```powershell
cd backend/src/main/java/br/com/desafio/compradireta
Get-ChildItem domain -Recurse -Filter *.java | Select-String "org.springframework" -List
Get-ChildItem domain -Recurse -Filter *.java | Select-String "compradireta.adapter|compradireta.application" -List
Get-ChildItem adapter -Recurse -Filter *.java | Select-String "compradireta.application" -List
Get-ChildItem domain -Recurse -Filter *.java | Where-Object FullName -notmatch "entity\\entities" | Select-String "jakarta.persistence" -List
```

## Exemplo correto

`domain/usecase/compradireta/publicar/PublicarCompraDiretaUseCase.java` depende só das portas do
domínio `ICompraDiretaDataProvider` e `INotificacaoCompraDiretaIntegration`. As implementações
(`adapter/gateway/dataprovider/compradireta/CompraDiretaDataProviderImpl.java` e
`adapter/gateway/integration/notificacao/NotificacaoCompraDiretaIntegrationImpl.java`) são ligadas
a elas em `application/factory/dataprovider/DataProviderFactory.java` e
`application/factory/integration/IntegrationFactory.java`.

## Contraexemplo

```java
// domain/usecase/compradireta/publicar/PublicarCompraDiretaUseCase.java
import org.springframework.amqp.rabbit.core.RabbitTemplate; // ERRADO
```
Por quê: acopla o domínio a um framework e a uma infraestrutura específica. O domínio deve
falar com uma porta (`domain/interfaces/...`); o `RabbitTemplate` fica no adapter.

## Observações (estado atual, não regras)

- Converters compartilhados entre ações moram em `usecase/<agregado>/dto/` (como
  `CompraDiretaResumoOutputConverter` e `ItemCompraDiretaConverter`, unificado a partir das
  cópias anteriores em `criar/converter/` e `atualizar/converter/`). Não duplique converters
  entre ações.
