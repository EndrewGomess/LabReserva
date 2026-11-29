# LabReserva

Sistema web para reserva de laboratórios do campus desenvolvido em **Java (Servlets, JSP/JSTL e JDBC)** para **Apache Tomcat 11** e **MySQL 8**.

> O planejamento detalhado das etapas e dos commits do trio está documentado em [`CONTEXTO.md`](./CONTEXTO.md).

## Estado Atual (Entrega Parcial)

- **Temas implementados:** `J` (JDBC, DAO e Transações), `W` (Padrões Web), `F` (Filtros e Listeners) e `S` (Sessões e Cookies).
- **Banco de Dados:** MySQL 8 (`schema.sql`).

## Como Executar (Parcial)

1. Crie o banco e execute o script `schema.sql`:
   ```sql
   CREATE DATABASE IF NOT EXISTS labreserva CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
   USE labreserva;
   SOURCE schema.sql;
   ```
2. Configure a conexão sem versionar senhas reais usando propriedades JVM ou variáveis de ambiente:
   - JVM: `-Dlabreserva.db.url=... -Dlabreserva.db.user=... -Dlabreserva.db.password=...`
   - Variáveis de ambiente: `LABRESERVA_DB_URL`, `LABRESERVA_DB_USER`, `LABRESERVA_DB_PASSWORD`
3. Compile e gere o `.war`:
   ```bash
   mvn clean package
   ```
4. Copie `target/labreserva.war` para a pasta `webapps/` do Tomcat 11 e acesse `http://localhost:8080/labreserva/login`.

### Usuários de Teste (`schema.sql`)

| Perfil | E-mail | Senha de Teste |
| :--- | :--- | :--- |
| `ADMIN` | `admin@ifsp.edu.br` | `senha123` |
| `PROFESSOR` | `ana.prof@ifsp.edu.br` | `senha123` |
| `PROFESSOR` | `marcos.prof@ifsp.edu.br` | `senha123` |
| `ALUNO` | `endrew.aluno@ifsp.edu.br` | `senha123` |
| `ALUNO` | `iago.aluno@ifsp.edu.br` | `senha123` |
| `ALUNO` | `felipe.aluno@ifsp.edu.br` | `senha123` |

## Ordem dos Filtros (`web.xml`)

1. `FiltroEncoding`: define `UTF-8` em requisições e respostas antes da leitura de qualquer parâmetro.
2. `FiltroAuditoria`: contabiliza duração e registra data/hora, usuário (ou anônimo), método, URI e status final (inclusive recusas 401/403).
3. `FiltroAutenticacao`: verifica sessão existente via `getSession(false)` sem criar sessão; redireciona páginas para `/login` e devolve `401` JSON na API.
4. `FiltroAutorizacao`: restringe `/admin/*` e rotas administrativas ao perfil `ADMIN`, respondendo `403` aos demais perfis.

## Cookie × Sessão (`S05`)

- A **sessão HTTP** guarda a identidade autenticada durante a visita (`id`, `nome`, `perfil`), expirando após 30 minutos de inatividade ou no logout.
- O último laboratório consultado na `/agenda` é salvo em **cookie** (`ultimoLab`) porque é uma preferência de navegação que deve sobreviver entre sessões diferentes do usuário, mesmo após logout ou fechamento do navegador.
