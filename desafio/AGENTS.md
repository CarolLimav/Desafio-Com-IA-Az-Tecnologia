# AGENTS.md — Compra Direta

Ponto de entrada para qualquer agente de IA neste repositório. Este arquivo é curto propositalmente:
os detalhes de cada assunto estão em `.agents/rules/` (ver índice abaixo). Em caso de conflito,
a rule específica vale mais que este resumo.

## 1. Sistema e domínio

Cadastro de **Compra Direta**: compra pública que dispensa ou torna inexigível a licitação.

- **Modalidade** (`domain/constant/Modalidade`) e **critério de julgamento**
  (`domain/constant/CriterioJulgamento`) são vinculados:
  - `INEXIGIBILIDADE` → só `NAO_SE_APLICA`, **exatamente 1** fornecedor convidado.
  - `DISPENSA_DE_LICITACAO` → `MENOR_PRECO` ou `MAIOR_DESCONTO`, **no mínimo 3** convidados.
  - Regra implementada em `ValidarRegrasCompraDiretaExtendedUseCaseImpl`.
- **Status** (`domain/constant/StatusCompraDireta`): `RASCUNHO` → `PUBLICADA` → `HOMOLOGADA`.
  `CANCELADA` pode ocorrer antes da homologação. Só `RASCUNHO` é editável.
- **Proposta**: `valorProposto` (`MENOR_PRECO`), `percentualDesconto` (`MAIOR_DESCONTO`) ou
  nenhum (`NAO_SE_APLICA`), sempre com `prazoEntregaDias`.
- Fluxos principais do desafio:
  1. Notificação de fornecedores via RabbitMQ ao publicar → `PublicarCompraDiretaUseCase` +
     `NotificarFornecedoresCompraDiretaUseCase` (implementado; ver `.agents/rules/mensageria.md`).
  2. Apuração de vencedor com Strategy → `ApurarVencedorCompraDiretaUseCase` +
     `domain/usecase/compradireta/apurar/estrategia/**` (implementado; ver `.agents/rules/strategy.md`).

## 2. Stack

| Parte | Tecnologia |
|---|---|
| Backend | Java 17, Spring Boot 3.2.5 (web, data-jpa, validation, amqp), Lombok 1.18.30, springdoc 2.5.0 |
| Banco | PostgreSQL 16 (Docker), Liquibase, `ddl-auto: validate` |
| Mensageria | RabbitMQ 3.13 management (Docker) |
| Testes | JUnit 5 + Mockito (`spring-boot-starter-test`) |
| Frontend | Vue 2.6 + Vuetify 2.6 + Vuex + Axios, Vue CLI 5 (Node 18+) |

## 3. Comandos (a partir da raiz do repositório)

| Ação | Comando |
|---|---|
| Subir Postgres + RabbitMQ | `docker compose up -d` |
| Rodar backend (porta 8080) | `cd backend` → `mvn spring-boot:run` |
| Rodar todos os testes | `cd backend` → `mvn test` |
| Rodar um teste isolado | `cd backend` → `mvn test -Dtest=PublicarCompraDiretaUseCaseTest` |
| Rodar um método de teste | `cd backend` → `mvn test -Dtest=PublicarCompraDiretaUseCaseTest#devePublicarCompraDiretaQuandoCompraEmRascunhoTest` |
| Rodar frontend (porta 8081) | `cd frontend` → `npm install` → `npm run serve` |

- Swagger: http://localhost:8080/swagger-ui.html — RabbitMQ: http://localhost:15672 (`guest`/`guest`).
- Postgres: `localhost:5432`, banco/usuário/senha `compra_direta`.

## 4. Camadas e dependências

Pacote base: `backend/src/main/java/br/com/desafio/compradireta/`

```
domain/        regras de negócio, sem Spring
  constant/  entity/entities/  exception/  interfaces/  usecase/  validation/
adapter/       infraestrutura (Spring permitido)
  entrypoint/controller/   (REST)      entrypoint/consumer/   (RabbitMQ)
  gateway/dataprovider/    (JPA)       gateway/integration/   (RabbitMQ produtor)
application/   montagem
  factory/  (@Configuration + @Bean)   config/  (Swagger, CORS, RabbitMQ)
```

Direção permitida: `application → adapter → domain` e `application → domain`.
`domain` não importa ninguém; `adapter` não importa `application`.
Detalhes e comandos de verificação: `.agents/rules/arquitetura.md`.

## 5. Índice das rules — leia ANTES de mexer

| Quando você for... | Leia |
|---|---|
| Criar classe nova / decidir pacote | `.agents/rules/arquitetura.md` |
| Criar ou alterar use case, Input, Output, converter, extended use case | `.agents/rules/use-case.md` |
| Criar porta (data provider / integração) ou sua implementação | `.agents/rules/portas-e-adapters.md` |
| Registrar bean, adicionar dependência a um use case | `.agents/rules/injecao-dependencia.md` |
| Escrever ou alterar testes | `.agents/rules/testes.md` |
| Mexer em RabbitMQ (topologia, produtor, consumidor, DLQ) | `.agents/rules/mensageria.md` |
| Mexer em entidade, repositório ou Liquibase | `.agents/rules/persistencia.md` |
| Criar ou alterar endpoint REST | `.agents/rules/api-rest.md` |
| Implementar a apuração de vencedor | `.agents/rules/strategy.md` |

Skills (passo a passo de tarefas repetitivas): `.agents/skills/criar-use-case/SKILL.md`.

## 6. Definição de pronto

Uma tarefa só termina quando:

- [ ] `cd backend` → `mvn test` passa sem falhas.
- [ ] Toda classe nova de `domain/` com lógica tem teste no padrão de `.agents/rules/testes.md`.
- [ ] Todo use case / estratégia / integração novo tem `@Bean` na factory correta.
- [ ] Mudança de banco tem changeset **novo** incluído no fim de `master.xml`.
- [ ] Os greps de verificação de `.agents/rules/arquitetura.md` retornam vazio.
- [ ] Nenhuma rule foi violada; se surgiu uma convenção nova, a rule foi atualizada no mesmo commit.

## 7. Limites — NÃO faça sem pedir

- Alterar regras de negócio do domínio (vínculo modalidade/critério, fluxo de status, mínimos de fornecedores).
- Editar changesets já existentes (`changelog-001-estrutura.xml`, `changelog-002-carga-dados.xml`,
  `changelog-003-unique-notificacao-fornecedor.xml`, `changelog-004-carga-demonstracao.xml`).
- Adicionar ou trocar dependências no `pom.xml` / `package.json`.
- Alterar contratos dos endpoints existentes ou o frontend.
- Colocar anotações Spring (`@Service`, `@Component`, `@Autowired`, `@Transactional`…) em `domain/`.
- Mudar `ddl-auto`, portas do `docker-compose.yml` ou credenciais.
- Apagar ou desabilitar testes para fazer o build passar.
