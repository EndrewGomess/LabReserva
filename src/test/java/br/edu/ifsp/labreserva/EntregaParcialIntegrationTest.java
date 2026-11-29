package br.edu.ifsp.labreserva;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.Statement;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import br.edu.ifsp.labreserva.dao.ConnectionFactory;
import br.edu.ifsp.labreserva.model.Laboratorio;
import br.edu.ifsp.labreserva.model.Reserva;
import br.edu.ifsp.labreserva.model.Usuario;
import br.edu.ifsp.labreserva.model.UsuarioSessao;
import br.edu.ifsp.labreserva.model.enums.Perfil;
import br.edu.ifsp.labreserva.model.enums.StatusReserva;
import br.edu.ifsp.labreserva.service.AuthService;
import br.edu.ifsp.labreserva.service.RegraNegocioException;
import br.edu.ifsp.labreserva.service.ReservaService;
import br.edu.ifsp.labreserva.validator.LaboratorioValidator;
import br.edu.ifsp.labreserva.validator.ReservaValidator;

class EntregaParcialIntegrationTest {

    private ConnectionFactory cf;
    private AuthService authService;
    private ReservaService reservaService;

    @BeforeEach
    void setup() throws Exception {
        cf = new ConnectionFactory(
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
        authService = new AuthService(cf);
        reservaService = new ReservaService(cf);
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
        Usuario aluno = authService.autenticar("endrew.aluno@ifsp.edu.br", "senha123").paraUsuarioDominio();
        LocalDate dataLivre = proximoDiaUtil(15);

        // Aluno ja possui 1 futura ativa no seed (id=7); tentar 3h deve falhar
        Reserva longa = new Reserva();
        longa.setLaboratorioId(3L);
        longa.setData(dataLivre);
        longa.setHoraInicio(8);
        longa.setHoraFim(11);
        longa.setParticipantes(5);
        longa.setFinalidade("Tentativa acima de 2 horas");
        assertThrows(RegraNegocioException.class, () -> reservaService.criarReserva(longa, aluno));

        // 2a reserva futura ativa nasce PENDENTE e funciona
        Reserva segunda = new Reserva();
        segunda.setLaboratorioId(3L);
        segunda.setData(dataLivre);
        segunda.setHoraInicio(8);
        segunda.setHoraFim(10);
        segunda.setParticipantes(5);
        segunda.setFinalidade("Segunda reserva futura do aluno");
        Reserva criada = reservaService.criarReserva(segunda, aluno);
        assertEquals(StatusReserva.PENDENTE, criada.getStatus());

        // 3a reserva futura ativa deve ser bloqueada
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
        Usuario prof = authService.autenticar("ana.prof@ifsp.edu.br", "senha123").paraUsuarioDominio();
        Reserva r = new Reserva();
        r.setLaboratorioId(4L); // LAB04 inativo no schema.sql
        r.setData(proximoDiaUtil(16));
        r.setHoraInicio(8);
        r.setHoraFim(10);
        r.setParticipantes(5);
        r.setFinalidade("Tentativa em laboratorio inativo");

        assertThrows(RegraNegocioException.class, () -> reservaService.criarReserva(r, prof));
    }

    private LocalDate proximoDiaUtil(int dias) {
        LocalDate d = LocalDate.now().plusDays(dias);
        while (d.getDayOfWeek() == DayOfWeek.SATURDAY || d.getDayOfWeek() == DayOfWeek.SUNDAY) {
            d = d.plusDays(1);
        }
        return d;
    }
}
