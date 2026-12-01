package br.edu.ifsp.labreserva;

import br.edu.ifsp.labreserva.cli.ConexaoDireta;
import br.edu.ifsp.labreserva.dao.ConnectionFactory;
import br.edu.ifsp.labreserva.dao.DAOException;
import br.edu.ifsp.labreserva.dao.LaboratorioDAO;
import br.edu.ifsp.labreserva.dao.ReservaDAO;
import br.edu.ifsp.labreserva.dao.UsuarioDAO;
import br.edu.ifsp.labreserva.model.Laboratorio;
import br.edu.ifsp.labreserva.model.Reserva;
import br.edu.ifsp.labreserva.model.Usuario;
import br.edu.ifsp.labreserva.model.UsuarioSessao;
import br.edu.ifsp.labreserva.model.enums.Perfil;
import br.edu.ifsp.labreserva.model.enums.StatusReserva;
import br.edu.ifsp.labreserva.service.RegraNegocioException;
import br.edu.ifsp.labreserva.service.ReservaService;
import br.edu.ifsp.labreserva.service.ReservaServiceImpl;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.Statement;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JdbcTransacoesTest {

    private ConnectionFactory cf;
    private ReservaService reservaService;

    @BeforeEach
    void setup() throws Exception {
        cf = new ConexaoDireta(
                "jdbc:h2:mem:labreserva_test;MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1",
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
        reservaService = new ReservaServiceImpl(cf);
    }

    @Test
    void deveRetornarIdGeradoAoInserirEntidades() throws Exception {
        try (Connection conn = cf.abrirConexao()) {
            Usuario u = new Usuario(null, "Novo Aluno", "novo@ifsp.edu.br", "hash", Perfil.ALUNO);
            new UsuarioDAO(conn).inserir(u);
            assertNotNull(u.getId());

            Laboratorio lab = new Laboratorio(null, "LAB99", "Lab Teste", 15, "Projetor", true);
            new LaboratorioDAO(conn).inserir(lab);
            assertNotNull(lab.getId());
        }
    }

    @Test
    void deveImpedirDuasReservasSimultaneasNaMesmaFaixa() throws Exception {
        UsuarioSessao prof1 = buscarUsuario("ana.prof@ifsp.edu.br");
        UsuarioSessao prof2 = buscarUsuario("marcos.prof@ifsp.edu.br");
        LocalDate dataLivre = proximoDiaUtilSemReserva(18);

        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch pronto = new CountDownLatch(1);

        Future<Boolean> f1 = pool.submit(() -> {
            pronto.await();
            return tentarReservar(prof1, 3L, dataLivre, 14, 16);
        });
        Future<Boolean> f2 = pool.submit(() -> {
            pronto.await();
            return tentarReservar(prof2, 3L, dataLivre, 14, 16);
        });

        pronto.countDown();
        int sucessos = (f1.get() ? 1 : 0) + (f2.get() ? 1 : 0);
        pool.shutdown();

        assertEquals(1, sucessos);
    }

    @Test
    void recorrenciaDeveSerTudoOuNadaInformandoDatasComFalha() throws Exception {
        UsuarioSessao prof = buscarUsuario("ana.prof@ifsp.edu.br");
        LocalDate semana1 = proximoDiaUtilSemReserva(10);
        LocalDate semana2 = semana1.plusWeeks(1);

        Reserva conflito = novaReserva(3L, semana2, 10, 12, "Bloqueio na semana 2");
        reservaService.criarReserva(conflito, prof);

        Reserva base = novaReserva(3L, semana1, 10, 12, "Aula recorrente semanal");
        RegraNegocioException ex = assertThrows(RegraNegocioException.class,
                () -> reservaService.criarReservaRecorrente(base, 3, prof));

        assertEquals(409, ex.getStatusHttp());
        assertTrue(ex.getMessage().contains(
                semana2.format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy"))));

        try (Connection conn = cf.abrirConexao()) {
            List<Reserva> semana1Reservas = new ReservaDAO(conn).buscarSobrepostas(3L, semana1, 10, 12);
            assertEquals(0, semana1Reservas.size());
        }
    }

    @Test
    void aprovacaoDeveRevalidarConflitoComConfirmadaNaMesmaTransacao() throws Exception {
        UsuarioSessao aluno = buscarUsuario("iago.aluno@ifsp.edu.br");
        UsuarioSessao admin = buscarUsuario("admin@ifsp.edu.br");
        LocalDate data = proximoDiaUtilSemReserva(12);

        Reserva pendente = novaReserva(3L, data, 15, 17, "Estudo monitorado");
        reservaService.criarReserva(pendente, aluno);

        try (Connection conn = cf.abrirConexao()) {
            Reserva confirmada = novaReserva(3L, data, 15, 17, "Aula confirmada concorrente");
            confirmada.setUsuarioId(admin.getId());
            confirmada.setStatus(StatusReserva.CONFIRMADA);
            new ReservaDAO(conn).inserir(confirmada);
        }

        RegraNegocioException ex = assertThrows(RegraNegocioException.class,
                () -> reservaService.aprovarReserva(pendente.getId(), admin));
        assertEquals(409, ex.getStatusHttp());
    }

    @Test
    void consultasJ03EHorarioAdjacenteSemConflitoDevemFuncionar() throws Exception {
        UsuarioSessao prof = buscarUsuario("ana.prof@ifsp.edu.br");
        LocalDate data = proximoDiaUtilSemReserva(14);

        Reserva primeira = novaReserva(3L, data, 8, 10, "Primeira aula da manha");
        reservaService.criarReserva(primeira, prof);

        Reserva adjacente = novaReserva(3L, data, 10, 12, "Segunda aula da manha");
        reservaService.criarReserva(adjacente, prof);
        assertNotNull(adjacente.getId());

        try (Connection conn = cf.abrirConexao()) {
            ReservaDAO dao = new ReservaDAO(conn);
            assertEquals(2, dao.buscarAgendaLabPeriodo(3L, data, data).size());
            assertTrue(dao.listarPorUsuario(prof.getId()).size() >= 2);
            assertTrue(dao.listarPendentes().size() >= 1);
            assertEquals(0, dao.buscarSobrepostas(3L, data, 12, 14).size());
        }
    }

    @Test
    void deveSerializarCotaDoAlunoEmLaboratoriosDiferentes() throws Exception {
        UsuarioSessao aluno = buscarUsuario("endrew.aluno@ifsp.edu.br");
        LocalDate data = proximoDiaUtilSemReserva(17);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch inicio = new CountDownLatch(1);
        try {
            var primeira = pool.submit(() -> {
                inicio.await();
                return tentarReservar(aluno, 1L, data, 19, 20);
            });
            var segunda = pool.submit(() -> {
                inicio.await();
                return tentarReservar(aluno, 2L, data, 19, 20);
            });
            inicio.countDown();
            assertTrue(primeira.get() != segunda.get());
            try (Connection conn = cf.abrirConexao()) {
                assertEquals(2, new ReservaDAO(conn).contarFuturasAtivasDoUsuario(
                        aluno.getId(), java.time.LocalDateTime.now()));
            }
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void poolDeUmaConexaoDeveReverterFalhaNaSegundaInsercao() throws Exception {
        UsuarioSessao professor = buscarUsuario("ana.prof@ifsp.edu.br");
        LocalDate data = proximoDiaUtilSemReserva(13);
        String url;
        try (Connection conn = cf.abrirConexao(); Statement st = conn.createStatement()) {
            url = conn.getMetaData().getURL();
            st.execute("ALTER TABLE reservas ADD CONSTRAINT falha_segunda CHECK "
                    + "(finalidade <> 'Serie de teste' OR data <> DATE '" + data.plusWeeks(1) + "')");
        }
        var pool = org.h2.jdbcx.JdbcConnectionPool.create(url, "sa", "");
        pool.setMaxConnections(1);
        try {
            ReservaService servico = new ReservaServiceImpl(pool::getConnection);
            Reserva base = novaReserva(3L, data, 9, 10, "Serie de teste");
            assertThrows(DAOException.class, () -> servico.criarReservaRecorrente(base, 2, professor));
            assertEquals(0, pool.getActiveConnections());
            assertTrue(servico.buscarAgendaSemana(3L, data).stream()
                    .noneMatch(r -> "Serie de teste".equals(r.getFinalidade())));
            servico.criarReserva(base, professor);
            assertThrows(RegraNegocioException.class, () -> servico.criarReserva(base, professor));
            assertEquals(0, pool.getActiveConnections());
        } finally {
            pool.dispose();
        }
    }

    @Test
    void adminPodeDecidirPendenciasECancelarAposPrazo() throws Exception {
        UsuarioSessao admin = buscarUsuario("admin@ifsp.edu.br");
        UsuarioSessao aluno = buscarUsuario("felipe.aluno@ifsp.edu.br");
        LocalDate data = proximoDiaUtilSemReserva(16);
        Reserva a = reservaService.criarReserva(novaReserva(3L, data, 7, 8, "Estudo supervisionado"), aluno);
        Reserva b = reservaService.criarReserva(novaReserva(3L, data, 8, 9, "Outra atividade"), aluno);
        reservaService.aprovarReserva(a.getId(), admin);
        reservaService.recusarReserva(b.getId(), admin);
        try (Connection conn = cf.abrirConexao()) {
            var dao = new ReservaDAO(conn);
            assertEquals(StatusReserva.CONFIRMADA, dao.buscarPorId(a.getId()).orElseThrow().getStatus());
            assertEquals(StatusReserva.RECUSADA, dao.buscarPorId(b.getId()).orElseThrow().getStatus());
            try (var ps = conn.prepareStatement("UPDATE reservas SET data = ? WHERE id = ?")) {
                ps.setDate(1, java.sql.Date.valueOf(LocalDate.now().minusDays(1)));
                ps.setLong(2, a.getId());
                ps.executeUpdate();
            }
        }
        assertEquals(422, assertThrows(RegraNegocioException.class,
                () -> reservaService.cancelarReserva(a.getId(), aluno)).getStatusHttp());
        reservaService.cancelarReserva(a.getId(), admin);
        assertTrue(reservaService.listarDoUsuario(aluno).stream()
                .anyMatch(r -> r.getId().equals(a.getId()) && r.getStatus() == StatusReserva.CANCELADA));
    }

    @Test
    void serieDeOitoSemanasPermiteUltimaAposTrintaDiasEListaTodasAsFalhas() throws Exception {
        UsuarioSessao professor = buscarUsuario("ana.prof@ifsp.edu.br");
        LocalDate inicio = proximoDiaUtilSemReserva(9);
        Reserva base = novaReserva(3L, inicio, 22, 23, "Aula semanal");
        var serie = reservaService.criarReservaRecorrente(base, 8, professor);
        assertEquals(8, serie.size());
        assertEquals(inicio.plusWeeks(7), serie.get(7).getData());
        assertTrue(serie.stream().allMatch(r -> r.getGrupoRecorrencia().equals(serie.get(0).getGrupoRecorrencia())));
        RegraNegocioException conflito = assertThrows(RegraNegocioException.class,
                () -> reservaService.criarReservaRecorrente(base, 8, professor));
        assertEquals(409, conflito.getStatusHttp());
        assertEquals(8, conflito.getDetalhes().size());
        base.setLaboratorioId(4L);
        RegraNegocioException inativo = assertThrows(RegraNegocioException.class,
                () -> reservaService.criarReservaRecorrente(base, 3, professor));
        assertEquals(3, inativo.getDetalhes().size());
    }

    @Test
    void deveValidarLimitesDeCapacidadeDataDuracaoEFinalidade() throws Exception {
        UsuarioSessao professor = buscarUsuario("ana.prof@ifsp.edu.br");
        LocalDate data = proximoDiaUtilSemReserva(10);
        Reserva r = novaReserva(3L, data, 7, 11, "12345");
        r.setParticipantes(40);
        assertTrue(reservaService.criarReserva(r, professor).getId() > 0);
        r.setHoraInicio(12);
        r.setHoraFim(17);
        assertEquals(422, assertThrows(RegraNegocioException.class,
                () -> reservaService.criarReserva(r, professor)).getStatusHttp());
        r.setHoraFim(16);
        r.setParticipantes(41);
        assertEquals(422, assertThrows(RegraNegocioException.class,
                () -> reservaService.criarReserva(r, professor)).getStatusHttp());
        r.setParticipantes(1);
        r.setData(LocalDate.now().plusDays(31));
        assertEquals(422, assertThrows(RegraNegocioException.class,
                () -> reservaService.criarReserva(r, professor)).getStatusHttp());
        r.setData(data);
        r.setFinalidade("x".repeat(201));
        assertEquals(400, assertThrows(RegraNegocioException.class,
                () -> reservaService.criarReserva(r, professor)).getStatusHttp());
        r.setFinalidade("x".repeat(200));
        assertTrue(reservaService.criarReserva(r, professor).getId() > 0);
    }

    private boolean tentarReservar(UsuarioSessao u, long labId, LocalDate data, int ini, int fim) {
        try {
            reservaService.criarReserva(novaReserva(labId, data, ini, fim, "Teste concorrencia"), u);
            return true;
        } catch (RegraNegocioException e) {
            return false;
        }
    }

    private UsuarioSessao buscarUsuario(String email) throws Exception {
        try (Connection conn = cf.abrirConexao()) {
            Usuario usuario = new UsuarioDAO(conn).buscarPorEmail(email).orElseThrow();
            return new UsuarioSessao(usuario.getId(), usuario.getNome(), usuario.getPerfil());
        }
    }

    private Reserva novaReserva(long labId, LocalDate data, int ini, int fim, String finalidade) {
        Reserva r = new Reserva();
        r.setLaboratorioId(labId);
        r.setData(data);
        r.setHoraInicio(ini);
        r.setHoraFim(fim);
        r.setParticipantes(10);
        r.setFinalidade(finalidade);
        return r;
    }

    private LocalDate proximoDiaUtilSemReserva(int diasFrente) {
        LocalDate d = LocalDate.now().plusDays(diasFrente);
        while (d.getDayOfWeek() == DayOfWeek.SATURDAY || d.getDayOfWeek() == DayOfWeek.SUNDAY) {
            d = d.plusDays(1);
        }
        return d;
    }
}
