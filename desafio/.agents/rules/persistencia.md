# Persistência (JPA + Liquibase)

**Escopo:** `<pkg>/domain/entity/entities/**`, `<pkg>/adapter/gateway/dataprovider/**`,
`backend/src/main/resources/migration/database/**`, `backend/src/main/resources/application.yml`

## Liquibase

- Changelogs ficam em `backend/src/main/resources/migration/database/`, incluídos em ordem por
  `master.xml` (`<include file="..." relativeToChangelogFile="true"/>`).
- Toda mudança de banco DEVE ser um **arquivo novo** `changelog-NNN-<descricao>.xml` (próximo
  número: `005`) incluído no **final** de `master.xml`.
- NÃO DEVE editar `changelog-001-estrutura.xml`, `changelog-002-carga-dados.xml`,
  `changelog-003-unique-notificacao-fornecedor.xml` nem `changelog-004-carga-demonstracao.xml`:
  já foram aplicados e o checksum quebraria a subida.
- Cada `changeSet` DEVE ter `id="NNN-<verbo>-<objeto>"` (sequencial dentro do arquivo, ex.:
  `001-criar-unique-notificacao-fornecedor`) e `author="desafio"`.
- Nomes: tabelas e colunas em `snake_case`; FK `fk_<tabela>_<referencia>`; unique
  `uk_<tabela>_<colunas>` (como `uk_fornecedor_cpf_cnpj`).
- Carga de dados para demonstração DEVE ir em changeset de carga próprio
  (como `changelog-004-carga-demonstracao.xml`), nunca em `changelog-002`.

## JPA

- `spring.jpa.hibernate.ddl-auto` é `validate`: a entidade DEVE bater exatamente com o schema do
  Liquibase. Toda coluna nova em entidade exige changeset; NÃO DEVE trocar para `update`/`create`.
- Entidades ficam em `domain/entity/entities/`, com `@Entity @Table(name = "...")` e Lombok
  `@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor`; listas com `@Builder.Default`.
- Enums persistidos com `@Enumerated(EnumType.STRING)`.
- `id` com `@GeneratedValue(strategy = GenerationType.IDENTITY)`.
- Consultas novas DEVEM ser métodos derivados (`findBy…`, `existsBy…`) ou `@Query` JPQL no
  `<Entidade>JpaRepository`, expostas ao domínio por um método em português na porta.
- `open-in-view` está `false`: não conte com lazy loading fora do use case. As coleções de
  `CompraDireta` (`itens`, `fornecedoresConvidados`) já são `EAGER`.

## Exemplo correto

- Entidade: `domain/entity/entities/NotificacaoFornecedor.java`
- Changeset: `changelog-001-estrutura.xml`, `changeSet id="008-criar-tabela-notificacao-fornecedor"`;
  unique constraint em `changelog-003-unique-notificacao-fornecedor.xml`
- Consulta: `NotificacaoFornecedorJpaRepository#existsByCompraDiretaIdAndFornecedorId`

## Contraexemplo

Adicionar `<addUniqueConstraint .../>` dentro do changeSet `008-criar-tabela-notificacao-fornecedor`
em `changelog-001-estrutura.xml`.
Por quê: o changeset já foi executado nos bancos existentes; Liquibase acusa checksum diferente e
a aplicação não sobe. Crie `changelog-003-...xml`.
