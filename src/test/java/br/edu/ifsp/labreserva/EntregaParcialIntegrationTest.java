package br.edu.ifsp.labreserva;

import br.edu.ifsp.labreserva.cli.ConexaoDireta;
import br.edu.ifsp.labreserva.cli.ImportadorReservas;
import br.edu.ifsp.labreserva.dao.ConnectionFactory;
import br.edu.ifsp.labreserva.model.Laboratorio;
import br.edu.ifsp.labreserva.model.Reserva;
import br.edu.ifsp.labreserva.model.UsuarioSessao;
import br.edu.ifsp.labreserva.model.enums.Perfil;
import br.edu.ifsp.labreserva.model.enums.StatusReserva;
import br.edu.ifsp.labreserva.service.AcessoNegadoException;
import br.edu.ifsp.labreserva.service.AuthService;
import br.edu.ifsp.labreserva.service.AuthServiceImpl;
import br.edu.ifsp.labreserva.service.DadosInvalidosException;
import br.edu.ifsp.labreserva.service.DashboardServiceImpl;
import br.edu.ifsp.labreserva.service.LaboratorioServiceImpl;
import br.edu.ifsp.labreserva.service.RecursoNaoEncontradoException;
import br.edu.ifsp.labreserva.service.RegraNegocioException;
import br.edu.ifsp.labreserva.service.ReservaService;
import br.edu.ifsp.labreserva.service.ReservaServiceImpl;
import br.edu.ifsp.labreserva.validator.LaboratorioValidator;
import br.edu.ifsp.labreserva.validator.ReservaValidator;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.Statement;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EntregaParcialIntegrationTest {

    private ConnectionFactory cf;
    private AuthService authService;
    private ReservaService reservaService;

    @BeforeEach
    void setup() throws Exception {
        cf = new ConexaoDireta(
                "jdbc:h2:mem:labreserva_parcial;MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1",
                "sa", "");
        String ddl = Files.readString(Path.of("schema.sql"))
                .replaceAll("(?m)^--.*$", "")
                .replaceAll("DATE_ADD\\(CURRENT_DATE,\\s*INTERVAL\\s*(.+?)\\s*DAY\\)", "DATEADD('DAY', $1, CURRENT_DATE)");
        try (Connection conn = cf.abrirConexao(); Statement st = conn.createStatement()) {
            for (String cmd : ddl.split(";")) {
                String sql = cmd.trim();
                if (!sql.isEmpty()) {
                    st.execute(sql);
                }
            }
        }
        authService = new AuthServiceImpl(cf);
        reservaService = new ReservaServiceImpl(cf);
    }

    @Test
    void authServiceDeveUsarMesmaMensagemParaEmailInexistenteESenhaErrada() {
        RegraNegocioException exEmail = assertThrows(RegraNegocioException.class,
                () -> authService.autenticar("naoexiste@ifsp.edu.br", "senha123"));
        RegraNegocioException exSenha = assertThrows(RegraNegocioException.class,
                () -> authService.autenticar("admin@ifsp.edu.br", "errada"));

        assertEquals(401, exEmail.getStatusHttp());
        assertEquals(401, exSenha.getStatusHttp());
        assertEquals(exEmail.getMessage(), exSenha.getMessage());

        UsuarioSessao logado = authService.autenticar("admin@ifsp.edu.br", "senha123");
        assertEquals(Perfil.ADMIN, logado.getPerfil());
    }

    @Test
    void validatorsDevemRetornarTodasAsMensagensDeErroDeUmaVez() {
        Reserva r = new Reserva();
        r.setHoraInicio(22);
        r.setHoraFim(20);
        r.setParticipantes(0);
        r.setFinalidade("oi");
        List<String> errosReserva = new ReservaValidator().validar(r, true, 1);
        assertTrue(errosReserva.size() >= 5);

        Laboratorio lab = new Laboratorio(null, "", "ab", 0, "", true);
        List<String> errosLab = new LaboratorioValidator().validar(lab);
        assertEquals(4, errosLab.size());
    }

    @Test
    void alunoDeveRespeitarLimiteDe2HorasE2ReservasFuturasAtivas() {
        UsuarioSessao aluno = authService.autenticar("endrew.aluno@ifsp.edu.br", "senha123");
        LocalDate dataLivre = proximoDiaUtil(15);

        Reserva longa = new Reserva();
        longa.setLaboratorioId(3L);
        longa.setData(dataLivre);
        longa.setHoraInicio(8);
        longa.setHoraFim(11);
        longa.setParticipantes(5);
        longa.setFinalidade("Tentativa acima de 2 horas");
        assertThrows(RegraNegocioException.class, () -> reservaService.criarReserva(longa, aluno));

        Reserva segunda = new Reserva();
        segunda.setLaboratorioId(3L);
        segunda.setData(dataLivre);
        segunda.setHoraInicio(8);
        segunda.setHoraFim(10);
        segunda.setParticipantes(5);
        segunda.setFinalidade("Segunda reserva futura do aluno");
        Reserva criada = reservaService.criarReserva(segunda, aluno);
        assertEquals(StatusReserva.PENDENTE, criada.getStatus());

        Reserva terceira = new Reserva();
        terceira.setLaboratorioId(3L);
        terceira.setData(dataLivre);
        terceira.setHoraInicio(10);
        terceira.setHoraFim(12);
        terceira.setParticipantes(5);
        terceira.setFinalidade("Terceira reserva futura excedente");
        assertThrows(RegraNegocioException.class, () -> reservaService.criarReserva(terceira, aluno));
    }

    @Test
    void laboratorioInativoNaoDeveReceberReservas() {
        UsuarioSessao prof = authService.autenticar("ana.prof@ifsp.edu.br", "senha123");
        Reserva r = new Reserva();
        r.setLaboratorioId(4L);
        r.setData(proximoDiaUtil(16));
        r.setHoraInicio(8);
        r.setHoraFim(10);
        r.setParticipantes(5);
        r.setFinalidade("Tentativa em laboratorio inativo");

        assertThrows(RegraNegocioException.class, () -> reservaService.criarReserva(r, prof));
    }

    @Test
    void servicosDevemAplicarPerfilValidacaoENaoEncontrado() {
        var admin = authService.autenticar("admin@ifsp.edu.br", "senha123");
        var aluno = authService.autenticar("iago.aluno@ifsp.edu.br", "senha123");
        var labs = new LaboratorioServiceImpl(cf);
        assertEquals(403, assertThrows(AcessoNegadoException.class,
                () -> reservaService.listarPendentes(aluno)).getStatusHttp());
        assertEquals(403, assertThrows(AcessoNegadoException.class,
                () -> labs.salvar(new Laboratorio(), aluno)).getStatusHttp());
        assertEquals(400, assertThrows(DadosInvalidosException.class,
                () -> labs.salvar(new Laboratorio(), admin)).getStatusHttp());
        assertEquals(404, assertThrows(RecursoNaoEncontradoException.class,
                () -> labs.alterarAtivo(9999, false, admin)).getStatusHttp());
        assertEquals(4, new DashboardServiceImpl(cf).consultar(1, admin).totalLabs());
    }

    @Test
    void importadorDeveContinuarAposFalhas(@org.junit.jupiter.api.io.TempDir Path pasta) throws Exception {
        Path arquivo = pasta.resolve("reservas.csv");
        var cli = new ImportadorReservas(cf);
        var bytes = new java.io.ByteArrayOutputStream();
        var saida = new java.io.PrintStream(bytes, true, java.nio.charset.StandardCharsets.UTF_8);
        assertEquals(2, cli.importar(arquivo, "admin@ifsp.edu.br", "senha123", saida));
        Files.writeString(arquivo, "cabecalho incorreto");
        assertEquals(2, cli.importar(arquivo, "admin@ifsp.edu.br", "senha123", saida));
        LocalDate data = proximoDiaUtil(16);
        String linha = "LAB03;" + data + ";8;9;4;\"Oficina; turma A\"";
        Files.writeString(arquivo, "laboratorio;data;horaInicio;horaFim;participantes;finalidade\n"
                + linha + "\nsem colunas\n" + linha + "\nLAB03;" + data + ";9;10;3;Outra oficina");
        assertEquals(2, cli.importar(arquivo, "iago.aluno@ifsp.edu.br", "senha123", saida));
        assertEquals(1, cli.importar(arquivo, "admin@ifsp.edu.br", "senha123", saida));
        String resultado = bytes.toString(java.nio.charset.StandardCharsets.UTF_8);
        assertTrue(resultado.contains("Linha 5: importada"));
        assertTrue(resultado.contains("Importados: 2. Rejeitados: 2."));
        assertTrue(!resultado.contains("senha123"));
    }

    @Test
    void codigoDuplicadoDeveSerRejeitadoSemAlterarCadastro() {
        var admin = authService.autenticar("admin@ifsp.edu.br", "senha123");
        var labs = new LaboratorioServiceImpl(cf);
        var original = labs.buscarPorCodigo("LAB01");
        var duplicado = new Laboratorio(null, "lab01", "Outro laboratorio", 15, "Projetor", true);
        var erro = assertThrows(DadosInvalidosException.class, () -> labs.salvar(duplicado, admin));
        assertEquals(400, erro.getStatusHttp());
        assertEquals(original.getNome(), labs.buscarPorCodigo("LAB01").getNome());
        assertEquals(4, labs.listarTodos(admin).size());
    }

    @Test
    void dashboardDeveAgregarBancoVazioEOcupacaoDaSemana() throws Exception {
        var admin = authService.autenticar("admin@ifsp.edu.br", "senha123");
        var aluno = authService.autenticar("iago.aluno@ifsp.edu.br", "senha123");
        var dashboard = new DashboardServiceImpl(cf);
        assertThrows(AcessoNegadoException.class, () -> dashboard.consultar(1, aluno));
        try (var conn = cf.abrirConexao(); var st = conn.createStatement()) {
            st.executeUpdate("DELETE FROM reservas");
            var vazio = dashboard.consultar(0, admin);
            assertEquals(null, vazio.horaMaiorProcura());
            assertTrue(vazio.laboratoriosMaisUsados().isEmpty());
            assertEquals(0, vazio.reservasPorStatus().get("PENDENTE"));
            LocalDate segunda = LocalDate.now().with(java.time.temporal.TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY));
            try (var ps = conn.prepareStatement("INSERT INTO reservas(laboratorio_id,usuario_id,data,hora_inicio,hora_fim,participantes,finalidade,status) VALUES(1,1,?,7,9,1,'Teste',?)")) {
                ps.setDate(1, java.sql.Date.valueOf(segunda));
                for (String status : java.util.List.of("CONFIRMADA","CANCELADA")) {
                    ps.setString(2, status);
                    ps.executeUpdate();
                }
            }
            var dto = dashboard.consultar(2, admin);
            assertEquals(2.5, dto.ocupacaoSemanal().get("LAB01"));
            assertEquals(1, dto.laboratoriosMaisUsados().get("LAB01"));
            assertEquals(1, dto.reservasPorStatus().get("CANCELADA"));
            assertEquals(7, dto.horaMaiorProcura());
            assertEquals(2, dto.usuariosOnline());
        }
    }

    @Test
    void filtrosDoAdminENenhumaReservaDeTerceirosParaAluno() {
        var admin = authService.autenticar("admin@ifsp.edu.br", "senha123");
        var aluno = authService.autenticar("iago.aluno@ifsp.edu.br", "senha123");
        var filtradas = reservaService.consultar(admin, "PENDENTE", "LAB01");
        assertTrue(!filtradas.isEmpty());
        assertTrue(filtradas.stream().allMatch(r -> "LAB01".equals(r.getLaboratorioCodigo())
                && "PENDENTE".equals(r.getStatus().name())));
        assertTrue(reservaService.consultar(aluno, null, null).stream()
                .allMatch(r -> aluno.getId().equals(r.getUsuarioId())));
    }

    private LocalDate proximoDiaUtil(int dias) {
        LocalDate d = LocalDate.now().plusDays(dias);
        while (d.getDayOfWeek() == DayOfWeek.SATURDAY || d.getDayOfWeek() == DayOfWeek.SUNDAY) {
            d = d.plusDays(1);
        }
        return d;
    }
}
