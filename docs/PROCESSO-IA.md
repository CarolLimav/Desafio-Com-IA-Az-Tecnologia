# Processo de Desenvolvimento com IA — Compra Direta

Registro do processo de desenvolvimento do desafio com apoio de IA: ferramenta e modelo utilizados,
construção e evolução do contexto (`AGENTS.md`, `.agents/rules/` e `.agents/skills/`), principais
prompts enviados, erros e lacunas identificados, correções aplicadas e oportunidades de melhoria
mapeadas.

---

## 1. Ferramenta e estratégia de trabalho

- **Ferramenta e modelo utilizados:** Antigravity com o modelo **Gemini 4 Neon (Extra High)**.
  O Antigravity carrega nativamente `AGENTS.md`, `.agents/rules/*.md` e `.agents/skills/*/SKILL.md`;
  por isso não foi necessário criar arquivos espelho como `CLAUDE.md` ou `.cursor/rules`, mantendo
  uma única fonte da verdade em `AGENTS.md` na raiz do repositório (acompanhado de um `README.md`
  padrão com visão geral e instruções de execução).
- **Ordem de trabalho no Git (Context-First):**
  1. Versionar a base original e validar o ambiente local de ponta a ponta.
  2. Mapear o código existente (camadas, use cases, factories, migrations e testes) e commitar
     `AGENTS.md`, 9 rules e 1 skill **antes** de qualquer código de feature.
  3. Revisar e fechar ambiguidades das rules contra o código real antes de pedir a primeira feature.
  4. Implementar Feature 1 e Feature 2 com prompts curtos apoiados nas rules, revisando cada arquivo
     gerado, rodando a suíte JUnit localmente, validando no frontend e no painel do RabbitMQ e
     atualizando o contexto junto com o código.
  5. Fazer revisão final de coerência entre código e rules, além das melhorias extras e da carga de
     demonstração.

---

## 2. Setup inicial do ambiente (resumo)

Antes de trabalhar nas features, foram feitos três ajustes pontuais para rodar a base original no
Windows 11 sem alterar portas nem contratos do projeto:

- **JDK 17:** configurado Eclipse Temurin JDK 17 (`JAVA_HOME`, SDK do IntelliJ e Annotation
  Processing do Lombok) para alinhar ao `pom.xml`.
- **Porta `5432`:** parado o serviço PostgreSQL local do Windows que respondia antes do container
  Docker, mantendo o `docker-compose.yml` intacto.
- **`frontend/package-lock.json`:** substituídas as URLs `"resolved"` que apontavam para o Nexus
  interno (`http://registry.nexus.azi.srv.br/...`, causando `E401` fora da rede corporativa) por
  `https://registry.npmjs.org/`, preservando exatamente as mesmas versões e hashes `integrity`.

---

## 3. Onde a IA errou (ou deixou lacunas) e o que mudou

Consolidado dos problemas reais encontrados durante a criação do contexto, a implementação das duas
features e a auditoria final:

| Etapa / solicitação | O que a IA fez de errado ou incompleto | Como foi identificado | O que mudou (código / rule) |
|---|---|---|---|
| Geração inicial do contexto | Criou `.agents/rules/` e a skill (que já referenciava `AGENTS.md`), mas não criou o próprio `AGENTS.md`. | Revisão dos arquivos gerados comparando com os entregáveis pedidos no enunciado antes do commit. | Criação do `AGENTS.md` com os 7 blocos exigidos e conferência dos caminhos relativos (`aa2a95f`). |
| Revisão de `use-case.md` × `mensageria.md` | `use-case.md` exigia que *todo* use case retornasse um `Output`, conflitando com o use case interno do consumidor RabbitMQ. | Auditoria cruzada entre as rules antes da Feature 1. | Exceção explícita adicionada em `use-case.md` (use case acionado só por mensageria retorna `void`) e referenciada em `mensageria.md` (`aa2a95f`). |
| Revisão de `strategy.md` | Escreveu regra vaga: `valorProposto` nulo em `MENOR_PRECO` seria *"ignorado/erro conforme a implementação documentar"*. | Checagem de verificabilidade das rules antes de codar. | Regra fechada em `strategy.md`: `MENOR_PRECO` e `MAIOR_DESCONTO` **devem** lançar `NegocioException` via `Validator.notNull`, nunca ignorar silenciosamente (`aa2a95f`). |
| Checagem de camadas em `arquitetura.md` | Incluiu apenas comandos `grep -rln` (Bash/Linux), que não rodam diretamente no PowerShell do Windows. | Tentativa de executar a verificação localmente no Windows 11. | Inclusão dos comandos equivalentes em PowerShell (`Select-String`), validados com 0 falsos positivos (`aa2a95f`). |
| Feature 1 (RabbitMQ) — pós-implementação | Implementou o código, mas deixou `AGENTS.md` citando a Feature 1 como *"em aberto com `// TODO`"* e não registrou a decisão do `RabbitRetryTemplateCustomizer` em `mensageria.md`. | Revisão do `git status` e do diff contra o enunciado antes de commitar. | Atualização de `AGENTS.md`, `mensageria.md`, `portas-e-adapters.md`, `injecao-dependencia.md` e `persistencia.md` no mesmo commit (`b96e532`). |
| Feature 2 (Strategy) — teste unitário | Ao gerar `ApurarVencedorCompraDiretaUseCaseTest`, assumiu um getter `output.getFornecedorVencedorNome()` sem abrir `CompraDiretaResumoOutput`. | Leitura direta de `CompraDiretaResumoOutput.java` durante a revisão do teste. | Asserções corrigidas no teste para validar vencedor e homologação na entidade `CompraDireta` (`589b309`) e, na revisão final, adicionada regra explícita em `testes.md` proibindo inferir getters sem consultar a classe real. |
| Auditoria final (regras × código entregue) | `ApuracaoVencedorStrategyResolverImpl` lançava `IllegalStateException` na subida enquanto `use-case.md` proibia exceções genéricas sem registrar exceção; exemplos em `arquitetura.md`, `injecao-dependencia.md` e `testes.md` ainda refletiam o estado anterior às features; e o projeto + `AGENTS.md` estavam aninhados em `desafio/` em vez da raiz do repositório (dificultando descoberta automática por agentes de IA). | Revisão completa cruzando cada regra de `.agents/rules/` com os arquivos Java e a estrutura do repositório Git. | Documentada a exceção fail-fast (`IllegalStateException`) em `strategy.md` e `use-case.md`; atualizados os exemplos reais em `arquitetura.md`, `injecao-dependencia.md` e `testes.md`; regra genérica de changesets no `AGENTS.md`; projeto e contexto de IA movidos para a raiz do repositório com `README.md` padrão. |

---

## 4. Feature 1 — Notificação de fornecedores via RabbitMQ

### Prompt principal enviado à IA

> *"Leia o `AGENTS.md` e todas as rules relevantes em `.agents/rules/` antes de alterar qualquer arquivo. Implemente a Feature 1 do desafio (`DESAFIO.md`): notificação dos fornecedores convidados via RabbitMQ quando uma compra direta é publicada (`PublicarCompraDiretaUseCase`). Requisitos essenciais: seguir estritamente a arquitetura, nomenclatura, injeção de dependência via factories, mensageria (topologia com exchange, fila, retry e DLQ, JSON, consumidor idempotente) e persistência (changeset novo no Liquibase) definidas nas rules; escrever e atualizar os testes unitários no padrão do projeto, cobrindo sucesso, falha de regra de negócio e idempotência no reprocessamento; ao final, rode `mvn test` e os comandos de verificação de arquitetura de `.agents/rules/arquitetura.md`, e me apresente um resumo dos arquivos criados/alterados e de qualquer ponto que precisou de decisão."*

### Decisões técnicas e validação prática

- **Desacoplamento via porta:** `PublicarCompraDiretaUseCase` aciona `INotificacaoCompraDiretaIntegration#notificarPublicacao(Long compraDiretaId)` **após** `compraDiretaDataProvider.salvar(...)`, sem importar Spring nem tocar em `INotificacaoFornecedorDataProvider`.
- **Payload mínimo em JSON:** `CompraDiretaPublicadaMensagem` carrega apenas `compraDiretaId`, serializado com `Jackson2JsonMessageConverter`.
- **Topologia durável + retry seletivo para DLQ:** nomes externalizados em `application.yml` (`app.rabbitmq.notificacao-publicacao.*`), lidos via `RabbitMQProperties` e declarados em `RabbitMQConfig` (`DirectExchange`, fila principal com `x-dead-letter-exchange` e `x-dead-letter-routing-key`, `DLX` e `DLQ`, todos `durable`). O `RabbitRetryTemplateCustomizer` usa `SimpleRetryPolicy(maxAttempts, Map.of(AmqpRejectAndDontRequeueException.class, false), true, true)` para enviar falhas permanentes (`NegocioException`, `RecursoNaoEncontradoException`, payload inválido) direto para a DLQ e retentar apenas falhas transitórias (`1s → 2s → 4s`).
- **Idempotência em duas camadas:** checagem `existePorCompraDiretaEFornecedor` no `NotificarFornecedoresCompraDiretaUseCase` + unique constraint `uk_notificacao_fornecedor_compra_fornecedor` via changeset novo (`changelog-003-unique-notificacao-fornecedor.xml`). O use case rejeita apenas `RASCUNHO`, permitindo reprocessamento seguro da DLQ mesmo após mudança de status.
- **Validação executada:**
  - **31 testes unitários** passando no IntelliJ (runner `CompraDiretaTests`).
  - Conferência no painel do RabbitMQ (`http://localhost:15672`): exchanges, filas duráveis (`D / DLX / DLK`) e consumidor ativo.
  - Publicação ao vivo da compra `CD-0001/2026` pelo frontend (`http://localhost:8081`) e consulta em `GET /api/compras-diretas/1/notificacoes` com status `ENVIADA`.
  - Teste manual de **idempotência** republicando o mesmo JSON na fila (zero duplicação) e teste de **DLQ** publicando `{"compraDiretaId": 99999}` (log `WARN` único, ida imediata para a `.dlq`).
  - Os 4 checks de `arquitetura.md` retornaram vazio.

---

## 5. Feature 2 — Apuração de vencedor com Strategy Pattern

### Prompt principal enviado à IA

> *"Leia o `AGENTS.md` e todas as rules relevantes em `.agents/rules/` (especialmente `strategy.md`, `arquitetura.md`, `use-case.md`, `injecao-dependencia.md` e `testes.md`) antes de alterar qualquer arquivo. Implemente a Feature 2 do desafio (`DESAFIO.md`): apuração do fornecedor vencedor em `ApurarVencedorCompraDiretaUseCase` usando o padrão Strategy. Requisitos essenciais: seguir estritamente as decisões definidas nas rules (interface e 3 estratégias puras `MENOR_PRECO`, `MAIOR_DESCONTO`, `NAO_SE_APLICA`, regra de desempate explícita, validação de campos obrigatórios nulos com `NegocioException`, resolvedor polimórfico sem `if`/`switch` no use case e montagem via `@Bean` na factory correspondente); escrever testes unitários no padrão do projeto cobrindo cada estratégia, o resolvedor e o `ApurarVencedorCompraDiretaUseCase`; atualizar `AGENTS.md` e as rules que precisarem refletir os novos arquivos/exemplos reais; ao final, rode `mvn test` e os comandos de verificação de arquitetura."*

### Decisões técnicas e validação prática

- **Contrato único para naturezas distintas:** `IApuracaoVencedorStrategy#apurar(CompraDireta, List<Proposta>)` recebe a compra e a lista completa de propostas, acomodando tanto comparação competitiva (`MenorPrecoApuracaoStrategy`, `MaiorDescontoApuracaoStrategy`) quanto validação de exclusividade (`NaoSeAplicaApuracaoStrategy`, que exige exatamente 1 proposta).
- **Desempate determinístico:** empate em `valorProposto` ou `percentualDesconto` é resolvido por menor `prazoEntregaDias` e, persistindo o empate, `dataEnvio` mais antiga.
- **Resolução polimórfica (OCP):** `CompraDiretaUseCaseFactory` registra os 3 `@Bean`s de estratégia e recebe `List<IApuracaoVencedorStrategy>` para montar `ApuracaoVencedorStrategyResolverImpl`, que indexa por `getCriterio()` em `EnumMap` imutável e falha rápido na subida (`IllegalStateException`) em caso de duplicidade ou configuração inválida. Adicionar um 4º critério não altera `ApurarVencedorCompraDiretaUseCase`.
- **Validação executada:**
  - **56 testes unitários** passando no IntelliJ e Maven (+25 novos cobrindo as 3 estratégias sem Mockito, o resolvedor e o use case).
  - Testes ao vivo no frontend nos três cenários (`MENOR_PRECO`, `MAIOR_DESCONTO` com desempate e `NAO_SE_APLICA`), incluindo `CD-0003/2026` homologada para *Beta Comércio e Serviços EIRELI* (R$ 7.900,00 entre R$ 8.500,00 e R$ 8.200,00).
  - Os 4 checks de `arquitetura.md` retornaram vazio.

---

## 6. Melhorias implementadas além das features obrigatórias

1. **Correção do registry no `frontend/package-lock.json`:** permite `npm install` fora da rede corporativa sem alterar versões nem integridade.
2. **Desduplicação de `ItemCompraDiretaConverter` (`7568fa7`):** a base original trazia duas cópias idênticas em `compradireta/criar/converter/` e `compradireta/atualizar/converter/`. O converter foi unificado em `domain/usecase/compradireta/dto/ItemCompraDiretaConverter.java` (seguindo `arquitetura.md` e `use-case.md`), com `arquitetura.md` sincronizado e **56/56 testes passando**.
3. **Carga pronta para demonstração (`changelog-004-carga-demonstracao.xml`):** cria 3 compras diretas em `PUBLICADA` já com propostas e notificações cobrindo os 3 critérios (`CD-DEMO-001/2026` `MENOR_PRECO`, `CD-DEMO-002/2026` `MAIOR_DESCONTO` com empate de 20% desempatado por prazo, e `CD-DEMO-003/2026` `NAO_SE_APLICA`), usando `valueComputed` por `numero` para funcionar tanto em banco zerado quanto já populado.

---

## 7. Oportunidades de melhoria mapeadas (próximos passos)

Pontos levantados durante a revisão da base e da solução para evolução futura sem descaracterizar o escopo do desafio:

1. **Consistência transacional na publicação (Transactional Outbox):** hoje `PublicarCompraDiretaUseCase` salva no banco e em seguida publica no RabbitMQ. Se o broker cair entre esses dois passos, a compra fica `PUBLICADA` sem mensagem enfileirada — e, como saiu de `RASCUNHO`, não pode ser republicada. Em produção, usar *Transactional Outbox* (ou `AFTER_COMMIT` com reenvio) garante entrega *at-least-once* com atomicidade.
2. **Validação de exclusividade mais forte em `NAO_SE_APLICA`:** hoje `NaoSeAplicaApuracaoStrategy` valida que existe exatamente 1 proposta, sem usar o parâmetro `compraDireta`. Esse parâmetro já está na interface justamente para permitir evoluir a regra e validar também que a proposta pertence ao único fornecedor convidado da compra.
3. **Isolamento de ambiente na carga de demonstração (`context="demo"`):** o `changelog-004` hoje roda em qualquer ambiente. Em produção, essa carga ficaria marcada com `context="demo"` no Liquibase e ativada apenas no perfil local via `spring.liquibase.contexts`.
4. **Desacoplamento do DTO de mensagem entre produtor e consumidor:** hoje `NotificacaoCompraDiretaConsumer` reutiliza `CompraDiretaPublicadaMensagem` do pacote `adapter/gateway/integration/notificacao` porque produtor e consumidor vivem no mesmo serviço (evitando divergência de contrato). Caso se separem em serviços independentes, cada lado teria seu próprio DTO ou um módulo de contrato compartilhado.
5. **Padronização de fim de linha (`.gitattributes`):** arquivos criados no fluxo com IA ficaram em LF enquanto a base original veio em CRLF. Adicionar um `.gitattributes` com `* text=auto` evita diffs ruidosos entre Windows e Linux.
6. **Carregamento de associações JPA (`FetchType.EAGER`):** em `CompraDireta`, `itens` e `fornecedoresConvidados` usam `EAGER`. Com maior volume (especialmente na listagem `GET /api/compras-diretas`), migrar para `LAZY` com `@EntityGraph` ou projeções evita sobrecarga de consultas.
7. **Testes de integração com Testcontainers:** complementar os 56 testes unitários com testes subindo PostgreSQL e RabbitMQ reais para validar migrations Liquibase, serialização JSON do `RabbitTemplate` e roteamento real para a DLQ em CI.

---

## 8. Lições aprendidas no trabalho com IA

- **Regras fechadas mudam o tipo de erro, não eliminam revisão:** depois de trocar orientações vagas por regras verificáveis (como `@Builder` sem `@Service` e `Validator.notNull` obrigatório), os erros da IA deixaram de ser arquiteturais e passaram a ser de detalhe — como assumir um getter inexistente em `CompraDiretaResumoOutput` ou esquecer de sincronizar um exemplo de documentação.
- **Conferir contratos reais é indispensável:** a IA pode inferir um campo que "parece existir" em um DTO sem abrir o arquivo; transformar esse erro em regra explícita no `testes.md` evita que se repita.
- **Contexto precisa de auditoria periódica:** mesmo atualizando rules nos commits das features, alguns exemplos antigos (como o snippet de `publicarCompraDiretaUseCase` em `injecao-dependencia.md`) e uma exceção não documentada (`IllegalStateException` no resolvedor) só apareceram numa revisão cruzada final entre rules e código.
