package br.edu.ifsp.labreserva;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.Statement;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import br.edu.ifsp.labreserva.dao.ConnectionFactory;
import br.edu.ifsp.labreserva.dao.LaboratorioDAO;
import br.edu.ifsp.labreserva.dao.ReservaDAO;
import br.edu.ifsp.labreserva.dao.UsuarioDAO;
import br.edu.ifsp.labreserva.model.Laboratorio;
import br.edu.ifsp.labreserva.model.Reserva;
import br.edu.ifsp.labreserva.model.Usuario;
import br.edu.ifsp.labreserva.model.enums.Perfil;
import br.edu.ifsp.labreserva.model.enums.StatusReserva;
import br.edu.ifsp.labreserva.service.RegraNegocioException;
import br.edu.ifsp.labreserva.service.ReservaService;

class JdbcTransacoesTest {

    private ConnectionFactory cf;
    private ReservaService reservaService;

    @BeforeEach
    void setup() throws Exception {
        cf = new ConnectionFactory(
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
        reservaService = new ReservaService(cf);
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
        Usuario prof1 = buscarUsuario("ana.prof@ifsp.edu.br");
        Usuario prof2 = buscarUsuario("marcos.prof@ifsp.edu.br");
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
        Usuario prof = buscarUsuario("ana.prof@ifsp.edu.br");
        LocalDate semana1 = proximoDiaUtilSemReserva(10);
        LocalDate semana2 = semana1.plusWeeks(1);

        // Ocupa apenas a segunda semana antes da recorrencia
        Reserva conflito = novaReserva(3L, semana2, 10, 12, "Bloqueio na semana 2");
        reservaService.criarReserva(conflito, prof);

        Reserva base = novaReserva(3L, semana1, 10, 12, "Aula recorrente semanal");
        RegraNegocioException ex = assertThrows(RegraNegocioException.class,
                () -> reservaService.criarReservaRecorrente(base, 3, prof));

        assertEquals(409, ex.getStatusHttp());
        assertTrue(ex.getMessage().contains(
                semana2.format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy"))));

        // Garante que nenhuma das 3 semanas foi gravada pela recorrencia
        try (Connection conn = cf.abrirConexao()) {
            List<Reserva> semana1Reservas = new ReservaDAO(conn).buscarSobrepostas(3L, semana1, 10, 12);
            assertEquals(0, semana1Reservas.size());
        }
    }

    @Test
    void aprovacaoDeveRevalidarConflitoComConfirmadaNaMesmaTransacao() throws Exception {
        Usuario aluno = buscarUsuario("iago.aluno@ifsp.edu.br");
        Usuario admin = buscarUsuario("admin@ifsp.edu.br");
        LocalDate data = proximoDiaUtilSemReserva(12);

        Reserva pendente = novaReserva(3L, data, 15, 17, "Estudo monitorado");
        reservaService.criarReserva(pendente, aluno);

        // Simula conflito ja confirmado no banco no mesmo horario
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
        Usuario prof = buscarUsuario("ana.prof@ifsp.edu.br");
        LocalDate data = proximoDiaUtilSemReserva(14);

        Reserva primeira = novaReserva(3L, data, 8, 10, "Primeira aula da manha");
        reservaService.criarReserva(primeira, prof);

        // Termina as 10:00 e outra comeca as 10:00 -> nao ha conflito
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

    private boolean tentarReservar(Usuario u, long labId, LocalDate data, int ini, int fim) {
        try {
            reservaService.criarReserva(novaReserva(labId, data, ini, fim, "Teste concorrencia"), u);
            return true;
        } catch (RegraNegocioException e) {
            return false;
        }
    }

    private Usuario buscarUsuario(String email) throws Exception {
        try (Connection conn = cf.abrirConexao()) {
            return new UsuarioDAO(conn).buscarPorEmail(email).orElseThrow();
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
