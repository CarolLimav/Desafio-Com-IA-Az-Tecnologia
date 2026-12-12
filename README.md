# Compra Direta — Desafio Técnico (Trilha com IA)

Sistema de cadastro e gestão de **Compra Direta** (processo de compras públicas por dispensa ou inexigibilidade de licitação), desenvolvido em **Java 17 / Spring Boot 3**, **PostgreSQL**, **RabbitMQ** e **Vue 2 / Vuetify**.

Além do cadastro completo já entregue na base (criar, listar, editar, cancelar, convidar fornecedores e registrar propostas), esta solução implementa as duas features do desafio — **notificação assíncrona de fornecedores via RabbitMQ** e **apuração de vencedor com padrão Strategy** — junto do contexto de IA (`AGENTS.md`, `.agents/rules/`, `.agents/skills/` e `docs/PROCESSO-IA.md`).

---

## Stack

- **Backend:** Java 17, Spring Boot 3.2.5 (Web, Data JPA, Validation, AMQP), Lombok, Liquibase, springdoc OpenAPI
- **Banco de dados:** PostgreSQL 16 (via Docker, `ddl-auto: validate`)
- **Mensageria:** RabbitMQ 3.13 Management (via Docker)
- **Testes:** JUnit 5 + Mockito (56 testes unitários)
- **Frontend:** Vue 2.6, Vuetify 2.6, Vuex, Axios (Node 18+)

---

## Pré-requisitos

- **Java 17** (`JAVA_HOME` apontando para JDK 17)
- **Maven 3.8+**
- **Node 18+** e **npm**
- **Docker** e **Docker Compose**

---

## Como subir a aplicação

Todos os comandos abaixo partem da raiz do repositório.

### 1. Subir a infraestrutura (PostgreSQL + RabbitMQ)

```bash
docker compose up -d
```

Verifique se não há outro PostgreSQL ou RabbitMQ local ocupando as portas `5432`, `5672` ou `15672`.

### 2. Subir o backend

```bash
cd backend
mvn spring-boot:run
```

O backend sobe em `http://localhost:8080`. As migrations do Liquibase rodam automaticamente na inicialização, criando o schema, os dados iniciais e a massa pronta para demonstração dos 3 critérios de julgamento (`CD-DEMO-001/2026`, `CD-DEMO-002/2026` e `CD-DEMO-003/2026`).

### 3. Subir o frontend

Em outro terminal (a partir da raiz do repositório):

```bash
cd frontend
npm install
npm run serve
```

O frontend sobe em `http://localhost:8081` e consome a API em `http://localhost:8080/api`.

---

## Como rodar os testes

A partir de `backend/`:

```bash
# Todos os testes unitários
mvn test

# Uma classe de teste específica
mvn test -Dtest=ApurarVencedorCompraDiretaUseCaseTest
```

---

## Acessos úteis

| Serviço | URL / Endereço | Credenciais |
|---|---|---|
| Frontend | `http://localhost:8081` | — |
| Backend API | `http://localhost:8080/api` | — |
| Swagger UI | `http://localhost:8080/swagger-ui.html` | — |
| RabbitMQ Management | `http://localhost:15672` | `guest` / `guest` |
| PostgreSQL | `localhost:5432` (banco `compra_direta`) | `compra_direta` / `compra_direta` |

### Resetar banco e filas (para repetir a demonstração)

Como o `docker-compose.yml` não usa volumes nomeados, basta recriar os containers a partir da raiz do repositório e subir o backend novamente para reaplicar o Liquibase do zero:

```bash
docker compose down -v
docker compose up -d
```

---

## Documentação e contexto de IA

- **Contexto de IA (fonte única da verdade):** [`AGENTS.md`](./AGENTS.md)
- **Regras de projeto para IA:** [`.agents/rules/`](./.agents/rules/)
- **Skill reutilizável:** [`.agents/skills/criar-use-case/SKILL.md`](./.agents/skills/criar-use-case/SKILL.md)
- **Registro do processo com IA e melhorias:** [`docs/PROCESSO-IA.md`](./docs/PROCESSO-IA.md)
- **Guia original e enunciado:** [`GUIDELINE.md`](./GUIDELINE.md), [`DESAFIO.md`](./DESAFIO.md) e [`DESAFIO-IA.html`](./DESAFIO-IA.html)
