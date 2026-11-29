# Contexto e Planejamento do Projeto — LabReserva

Este documento centraliza o contexto técnico, as regras de negócio, a stack acordada pelo trio e o planejamento sequencial em **5 commits exatos por integrante (15 commits no total)**.

---

## 1. Visão Geral e Stack Escolhida

* **Disciplina:** Desenvolvimento Web 2.0 — IFSP Campus Araraquara (Prof. Junior Fernandes Marques)
* **Sistema:** **LabReserva** — reserva de laboratórios do campus com interface web (JSP), API REST, importador CLI e coleção Postman.
* **Stack oficial definida pelo trio:**
  * **Linguagem / Build:** Java `17` + **Maven** (`pom.xml`, empacotamento `.war`)
  * **Servidor Web:** **Apache Tomcat 11** (`jakarta.servlet` 6.1 + JSTL 3.0)
  * **Banco de Dados:** **MySQL 8** (`mysql-connector-j`)
  * **JSON e Segurança:** **Gson 2.11** + **jBCrypt 0.4** (hash de senha)
  * **Testes locais:** **JUnit 5** + **H2** (`MODE=MySQL`)
* **Entregas:**
  * **Entrega Parcial (`01/12`) — 50 pontos:** Temas **J**, **W**, **F** e **S** na `main`, com tag `entrega-parcial`.
  * **Entrega Final (`08/12`) — 50 pontos:** Temas **L**, **D**, **N**, **A** e **G** + `README.md` + `postman/` na `main`, com tag `entrega-final`.

> [!IMPORTANT]
> **Nota sobre o plano de 5 commits por integrante:**
> O trio optou por organizar o trabalho de forma sequencial com **exatamente 5 commits por pessoa** (cada commit consolidando uma parte fechada com seus respectivos códigos de requisito na mensagem, ex.: `feat(J02-J07): ...`).
> **Atenção:** o edital menciona *"no mínimo um commit por requisito"* (`-5 pts` caso o avaliador cobre 1 commit isolado por código). Caso queiram evitar qualquer risco nessa regra antes da entrega final, basta desdobrar os commits mantendo a mesma divisão de arquivos. Nunca incluir `.class`, `.jar`, `target/`, `build/` ou senhas reais no Git.

---

## 2. Regras de Negócio e Perfis (Resumo Rápido)

| Perfil | Pode fazer | Limites |
| :--- | :--- | :--- |
| **`ALUNO`** | Consultar agendas, solicitar reservas avulsas, cancelar suas reservas | Nasce `PENDENTE`; até **2h** por reserva; máximo **2 reservas futuras ativas** |
| **`PROFESSOR`** | Tudo do aluno + reserva recorrente | Nasce `CONFIRMADA`; até **4h** por reserva |
| **`ADMIN`** | Tudo + aprovar/recusar pendentes, cadastrar/editar/ativar labs, dashboard | Cancela qualquer reserva a qualquer momento |

**Regras das Reservas:**
1. **Horário:** Segunda a sexta, das **07:00 às 23:00**, horas cheias, `hora_fim > hora_inicio`.
2. **Antecedência:** Data futura (`> hoje`) e no máximo **30 dias** à frente.
3. **Capacidade:** `1 <= participantes <= capacidade` do laboratório; laboratório inativo não recebe reservas.
4. **Conflito:** Duas reservas ativas (`PENDENTE` ou `CONFIRMADA`) no mesmo laboratório e data não se sobrepõem (`inicioA < fimB && fimA > inicioB`). Término às 10h e início às 10h **não conflita**.
5. **Recorrência (`PROFESSOR` / `ADMIN`):** Mesma faixa semanal por **2 a 8 semanas**; operação **tudo-ou-nada** (qualquer falha cancela tudo e lista as datas com erro).
6. **Cancelamento:** Dono cancela até **1h antes** do início; depois disso, somente `ADMIN`.
7. **Aprovação:** `ADMIN` aprova (`CONFIRMADA`) ou recusa (`RECUSADA`) pendentes. Aprovar exige revalidar conflito na mesma transação.
8. **Finalidade:** Obrigatória, **5 a 200 caracteres**.

---

## 3. Planejamento Sequencial: 5 Partes Exatas por Integrante

O fluxo é **sequencial**: a Pessoa 1 entrega toda a **Entrega Parcial** em 5 commits; a Pessoa 2 parte desse estado e entrega os primeiros 5 commits da **Entrega Final**; a Pessoa 3 finaliza o projeto nos últimos 5 commits.

---

### Pessoa 1 — Endrew (Entrega Parcial completa · até `01/12` · 5 commits)

| Commit | Branch | Requisitos | O que entregar exatamente |
| :---: | :--- | :---: | :--- |
| **1** | `main` | `J01` | `.gitignore`, `pom.xml`, `CONTEXTO.md`, `README.md` inicial, `db.properties` (sem senha) e `schema.sql` (tabelas `usuarios`, `laboratorios`, `reservas` + 4 labs [1 inativo], 1 admin, 2 profs, 3 alunos e reservas passadas/futuras nos 4 status). |
| **2** | `feature/jdbc` *(merge na `main`)* | `J02–J07` | Pacotes `model/` + `enums/`, `dao/` (`ConnectionFactory`, `DAOException`, `UsuarioDAO`, `LaboratorioDAO`, `ReservaDAO` 100% com `PreparedStatement` e retorno de `id` gerado) e `ReservaService` transacional (`FOR UPDATE`, recorrência tudo-ou-nada, aprovação revalidando conflitos) + testes H2 `MODE=MySQL`. |
| **3** | `feature/padroes-web` *(merge na `main`)* | `W01–W06` | `validator/` (`ReservaValidator`, `LaboratorioValidator`), 7 Page Controllers (`web/page/`), PRG (forward em erro com campos preenchidos + redirect com flash message), `FrontControllerServlet` + `Command` iniciais (`web/api/`), JSPs em `WEB-INF/jsp/` (só EL + JSTL, zero scriptlets) e páginas de erro `403/404/500` no `web.xml`. |
| **4** | `feature/filtros-listeners` *(merge na `main`)* | `F01–F06` | `FiltroEncoding`, `FiltroAuditoria`, `FiltroAutenticacao` (sem criar sessão; `/login` -> redirect; `/api/*` -> 401 JSON), `FiltroAutorizacao` (403 para não-ADMIN em `/admin/*` e rotas admin da API), `AplicacaoListener`, `SessaoListener` e declaração ordenada no `web.xml`. |
| **5** | `feature/sessao` *(merge na `main`)* + tag `entrega-parcial` | `S01–S05` | `UsuarioSessao` (só `id`, `nome`, `perfil`), `AuthService` (BCrypt + mensagem única de erro), rotação de ID de sessão no login (`changeSessionId`), `invalidate` no logout, timeout de 30 min no `web.xml`, cookies `HttpOnly` (`lembrarEmail` por 30 dias e `ultimoLab` na agenda) e tag `entrega-parcial`. |

---

### Pessoa 2 — Integrante 2 (Entrega Final Parte 1 · até `08/12` · 5 commits)

> **Como começar:** fazer `git clone` / `git pull origin main` a partir da tag `entrega-parcial`, configurar seu `git config user.name` e `user.email` com sua própria conta do GitHub e executar as 5 partes abaixo na ordem.

| Commit | Branch | Requisitos | O que entregar exatamente |
| :---: | :--- | :---: | :--- |
| **1** | `feature/service-layer` | `L01–L02` | Extrair interfaces (contratos) e implementações no pacote `service/`: `AuthService`, `LaboratorioService`, `ReservaService`, `DashboardService`. Garantir que **100% das regras da seção 2** fiquem nos serviços/domínio e os Page Controllers/Commands apenas traduzam entrada e saída. |
| **2** | `feature/service-layer` | `L03–L04` | Garantir zero `import jakarta.servlet.*` em `service/` (operações recebem `UsuarioSessao` como parâmetro) e criar exceções da aplicação (`DadosInvalidosException` → 400, `AcessoNegadoException` → 403, `RecursoNaoEncontradoException` → 404, `ConflitoHorarioException` → 409, `RegraNegocioException` → 422). |
| **3** | `feature/service-layer` *(merge na `main`)* | `L05` | Implementar `cli.ImportadorReservas` (`main` fora do Tomcat): recebe caminho de CSV + e-mail e senha de um `ADMIN`, autentica via `AuthService`, importa cada linha chamando a **mesma `ReservaService`** da web, imprime o resultado de cada linha e continua após erros. |
| **4** | `feature/jndi` *(merge na `main`)* | `N01–N03` | Criar `src/main/webapp/META-INF/context.xml` declarando o `DataSource` `jdbc/LabReservaDB` com pool (`maxTotal`, `maxIdle`, `maxWaitMillis`). Alterar a aplicação web para obter conexões exclusivamente por **lookup JNDI** (zero `DriverManager` no fluxo Tomcat; manter `DriverManager` apenas para o CLI `ImportadorReservas`) e garantir devolução de todas as conexões ao pool com `try-with-resources`, inclusive em exceções. |
| **5** | `main` | `G` (`README`) | Atualizar o `README.md` com as seções `## Tecnologias` (MySQL 8, Java 17, Tomcat 11, `mysql-connector-j`, JSTL, Gson, jBCrypt), `## Como executar` (MySQL, `context.xml`, deploy no Tomcat, execução do `ImportadorReservas` e usuários de teste) e documentar a conexão do importador (`N02`) + onde ficam as transações. |

---

### Pessoa 3 — Integrante 3 (Entrega Final Parte 2 · até `08/12` · 5 commits)

> **Como começar:** fazer `git pull origin main` após os 5 commits da Pessoa 2, configurar seu `git config user.name` e `user.email` com sua própria conta do GitHub e executar as 5 partes abaixo na ordem.

| Commit | Branch | Requisitos | O que entregar exatamente |
| :---: | :--- | :---: | :--- |
| **1** | `feature/dto` | `D01`, `D04` | Criar os DTOs de entrada e saída no pacote `dto/` (nenhuma entidade serializada pela API; nenhum DTO contém `senha_hash`) e criar classe conversora dedicada (`DtoMapper`) para converter Entidade ↔ DTO em ponto único (nunca dentro dos Commands ou JSPs). |
| **2** | `feature/dto` *(merge na `main`)* | `D02`, `D03` | Implementar `DashboardService` + consultas agregadas `GROUP BY` no MySQL alimentando um único `DashboardDTO` (ocupação % por lab na semana, reservas por status, top 3 labs, horário de maior procura e usuários on-line do `SessaoListener`), atualizar `/admin/dashboard` + `GET /api/dashboard`, e implementar `AgendaPublicaDTO` em `GET /api/publico/agenda?lab=&data=` (sem login e sem nome, e-mail ou finalidade). |
| **3** | `feature/api-postman` | `A01` | Completar todos os **14 endpoints da Tabela 5.2** como `Command`s no `FrontControllerServlet`: `/api/auth/*`, `/api/laboratorios*`, `/api/reservas*`, `/api/dashboard` e `/api/publico/agenda`, usando `Service Layer` + `DTOs` e retornando os status HTTP exatos (`200`, `201`, `204`, `400`, `401`, `403`, `404`, `409`, `422`) com `{"erro": "..."}`. |
| **4** | `feature/api-postman` *(merge na `main`)* | `A02–A04` | Criar e exportar `postman/LabReserva.postman_collection.json` (uma pasta por recurso, todos os endpoints) e `postman/LabReserva.postman_environment.json` (`baseUrl` e usuários de teste sem senha real), com **mínimo 15 testes automatizados** (`pm.test`) cobrindo `400`, `401`, `403`, `404`, `409`, `422` e passando em sequência no *Collection Runner* a partir do banco recém-criado. |
| **5** | `main` + tag `entrega-final` | `G` (`README`) | Completar o `README.md` com `## Arquitetura` (camadas, justificativa da ordem dos filtros e cookie × sessão `S05`), `## API e Postman` (instruções + print do *Collection Runner*), `## Telas` (prints das 7 páginas da Tabela 5.1) e `## Autores` (nomes completos, prontuários e temas de cada um). Validar todo o checklist e criar a tag `entrega-final`. |

---

## 4. Ordem dos Filtros (`web.xml`) e Justificativa

1. **`FiltroEncoding`** (`/*`): garante `UTF-8` em requisição e resposta antes de qualquer leitura de parâmetros.
2. **`FiltroAuditoria`** (`/*`): envolve toda a execução da cadeia para registrar data/hora, usuário (ou anônimo), método, URI, status HTTP final (inclusive `401`/`403`) e duração em `ms`.
3. **`FiltroAutenticacao`** (`/*`): valida sessão existente (`getSession(false)`, **sem criar sessão**) para rotas protegidas; redireciona páginas para `/login` e responde `401` JSON em `/api/*`. Libera `/login`, `/css/*`, `/api/auth/login` e `/api/publico/*`.
4. **`FiltroAutorizacao`** (`/admin/*` e rotas administrativas de `/api/*`): garante perfil `ADMIN` e responde `403` para `ALUNO` ou `PROFESSOR`.

---

## 5. Checklist de Arguição (Todos devem saber explicar)

* Por que `SELECT ... FOR UPDATE` na linha do laboratório impede duas reservas simultâneas no mesmo horário (`J05`)?
* Como funciona o PRG (forward em erro mantendo campos vs redirect com mensagem flash exibida uma única vez) (`W03`)?
* Por que `FiltroAuditoria` vem antes de `FiltroAutenticacao` e por que `FiltroAutenticacao` usa `getSession(false)` (`F02`, `F05`)?
* Por que `ultimoLab` fica em **cookie** e não na **sessão** (`S05`), e por que o `JSESSIONID` muda após o login (`S02`)?
* Como `ImportadorReservas` reaproveita a mesma regra de negócio da web/API sem depender de `jakarta.servlet` (`L03`, `L05`)?
