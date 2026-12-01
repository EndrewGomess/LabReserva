# LabReserva

Sistema web para reserva de laboratórios do campus desenvolvido em **Java (Servlets, JSP/JSTL e JDBC)** para **Apache Tomcat 11** e **MySQL 8**.

> O planejamento detalhado das etapas e dos commits do trio está documentado em [`CONTEXTO.md`](./CONTEXTO.md).

## Base da entrega parcial (`entrega-parcial`)

- **Temas entregues na parcial:** `J` (JDBC, DAO e Transações), `W` (Padrões Web), `F` (Filtros e Listeners) e `S` (Sessões e Cookies).
- **Banco de Dados:** MySQL 8 (`schema.sql`).

## Tecnologias

Java 17, Maven, Tomcat 11 (Jakarta Servlet 6.1), JSP e JSTL 3.0 (API 3.0.2 e implementação 3.0.1). O acesso ao MySQL 8 usa JDBC e MySQL Connector/J 9.1.0. A aplicação usa Gson 2.11.0 para JSON e jBCrypt 0.4 para autenticação. A suíte local usa JUnit 5.10.3 e H2 2.2.224 em modo MySQL.

## Como executar

### Banco de desenvolvimento

Abra o cliente MySQL com uma conta de instalação. O script recria as três tabelas e seus dados. Execute-o em um banco de desenvolvimento dedicado.

```sql
CREATE DATABASE IF NOT EXISTS labreserva CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE labreserva;
SOURCE C:/caminho/LabReserva/schema.sql;
CREATE USER 'labreserva'@'localhost' IDENTIFIED BY '<senha-local>';
GRANT SELECT, INSERT, UPDATE ON labreserva.* TO 'labreserva'@'localhost';
```

Substitua o caminho e a senha local. Se o usuário já existe, use suas credenciais. Execute na raiz do projeto:

```shell
mvn clean test
mvn clean package dependency:copy-dependencies
```

### Tomcat, JNDI e pool

1. Use JDK 17 e Tomcat 11. Copie `target/dependency/mysql-connector-j-9.1.0.jar` para `$CATALINA_BASE/lib/` antes de iniciar o servidor. O pool do contêiner precisa enxergar o driver pelo carregador comum.
2. Em `$CATALINA_BASE/conf/catalina.properties`, defina `labreserva.db.user=labreserva` e `labreserva.db.password=<senha-local>` usando a senha da conta MySQL. Mantenha essas configurações no servidor.
3. O WAR inclui `META-INF/context.xml` com o recurso `jdbc/LabReservaDB`, URL local do MySQL, driver `com.mysql.cj.jdbc.Driver`, `maxTotal=20`, `maxIdle=8` e `maxWaitMillis=5000`. Para usar outro host, porta ou banco, copie o descritor para `$CATALINA_BASE/conf/Catalina/localhost/labreserva.xml` e ajuste o atributo `url` na cópia. O lookup web usa `java:comp/env/jdbc/LabReservaDB`.
4. Copie `target/labreserva.war` para `$CATALINA_BASE/webapps/`, inicie o Tomcat e abra `http://localhost:8080/labreserva/login`. O listener informa o resultado do teste de conexão no log.

### Importador CSV fora do Tomcat

O importador autentica uma conta ADMIN do **LabReserva**. Cada linha cria uma reserva avulsa em nome dessa conta. As credenciais de **conexão MySQL** do CLI são independentes do login do administrador. Para o JDBC, a ordem de precedência é propriedade JVM `labreserva.db.url/user/password`, variável `LABRESERVA_DB_URL/USER/PASSWORD` e `db.properties` do classpath.

Após a compilação acima, no PowerShell, defina a URL, o usuário e a senha local do banco no ambiente do processo. Exemplo com leitura da senha sem eco:

```powershell
$env:LABRESERVA_DB_URL = 'jdbc:mysql://localhost:3306/labreserva?serverTimezone=America/Sao_Paulo'
$env:LABRESERVA_DB_USER = 'labreserva'
$env:LABRESERVA_DB_PASSWORD = [System.Net.NetworkCredential]::new('', (Read-Host 'Senha MySQL' -AsSecureString)).Password
java -cp "target/classes;target/dependency/*" br.edu.ifsp.labreserva.cli.ImportadorReservas exemplos/reservas.csv admin@ifsp.edu.br
```

No Linux/macOS, use `:` para separar as duas entradas do classpath. Em terminal interativo, o programa pede a senha do administrador sem eco. Para execução sem console use `LABRESERVA_IMPORTADOR_SENHA`. O código de saída é 0 para importação completa, 1 quando há registros rejeitados e 2 para falha de autenticação, abertura, leitura ou cabeçalho. Registros já importados continuam gravados em caso de interrupção.

O [CSV fictício](exemplos/reservas.csv) usa UTF-8, uma linha física por registro e o cabeçalho abaixo. Ajuste as datas do exemplo para dias úteis futuros dentro da janela de 30 dias e escolha faixas livres. Campos entre aspas aceitam ponto e vírgula e aspas duplicadas.

```csv
laboratorio;data;horaInicio;horaFim;participantes;finalidade
LAB03;2026-12-15;8;9;10;"Oficina fictícia; turma A"
```

`laboratorio` é o código cadastrado; `data` usa AAAA-MM-DD. Horas e participantes são inteiros. Tanto a web quanto o importador chamam `ReservaService.criarReserva`.

### Usuários de Teste (`schema.sql`)

| Perfil | E-mail | Senha de Teste |
| :--- | :--- | :--- |
| `ADMIN` | `admin@ifsp.edu.br` | `senha123` |
| `PROFESSOR` | `ana.prof@ifsp.edu.br` | `senha123` |
| `PROFESSOR` | `marcos.prof@ifsp.edu.br` | `senha123` |
| `ALUNO` | `endrew.aluno@ifsp.edu.br` | `senha123` |
| `ALUNO` | `iago.aluno@ifsp.edu.br` | `senha123` |
| `ALUNO` | `felipe.aluno@ifsp.edu.br` | `senha123` |

## Arquitetura

Os Page Controllers, Commands e CLI chamam os contratos de `service/`. Os serviços recebem a identidade autenticada nas operações protegidas e usam os DAOs com conexões fornecidas por `ConnectionFactory`. No Tomcat, o listener resolve um `DataSource` por JNDI. Fora do contêiner, `cli.ConexaoDireta` abre a conexão do importador por JDBC.

`ReservaServiceImpl` controla as transações de criação, recorrência, aprovação, recusa e cancelamento. A criação bloqueia a linha do laboratório até o commit. Para aluno, bloqueia antes a linha do usuário para serializar a contagem mesmo entre laboratórios distintos. A cota considera reservas ativas com início futuro, inclusive as de hoje que ainda vão começar. Cada série usa uma conexão e um único commit; uma falha reverte o conjunto. A aprovação bloqueia a reserva e revalida conflito com confirmadas. Os recursos JDBC são fechados por try-with-resources.

Para compatibilizar a antecedência de 30 dias e as séries de até oito semanas, o limite de antecedência vale para a primeira ocorrência. Essa interpretação depende de confirmação do professor. As demais podem ultrapassar os 30 dias. O serviço verifica as datas, a capacidade, o estado do laboratório e os conflitos da série antes de inserir.

### Ordem dos Filtros (`web.xml`)

1. `FiltroEncoding`: define `UTF-8` em requisições e respostas antes da leitura de qualquer parâmetro.
2. `FiltroAuditoria`: contabiliza duração e registra data/hora, usuário (ou anônimo), método, URI e status final (inclusive recusas 401/403).
3. `FiltroAutenticacao`: verifica sessão existente via `getSession(false)` sem criar sessão; redireciona páginas para `/login` e devolve `401` JSON na API.
4. `FiltroAutorizacao`: restringe `/admin/*` e rotas administrativas ao perfil `ADMIN`, respondendo `403` aos demais perfis.

### Cookie × Sessão (`S05`)

- A **sessão HTTP** guarda a identidade autenticada durante a visita (`id`, `nome`, `perfil`), expirando após 30 minutos de inatividade ou no logout.
- O último laboratório consultado na `/agenda` é salvo em **cookie** (`ultimoLab`) porque é uma preferência de navegação que deve sobreviver entre sessões diferentes do usuário, mesmo após logout ou fechamento do navegador.
