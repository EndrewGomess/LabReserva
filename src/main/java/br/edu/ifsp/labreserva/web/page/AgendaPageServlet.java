package br.edu.ifsp.labreserva.web.page;

import java.io.IOException;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import br.edu.ifsp.labreserva.dao.ConnectionFactory;
import br.edu.ifsp.labreserva.dao.LaboratorioDAO;
import br.edu.ifsp.labreserva.model.Laboratorio;
import br.edu.ifsp.labreserva.model.Reserva;
import br.edu.ifsp.labreserva.service.ReservaService;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Pagina de agenda semanal com preferencia do ultimo laboratorio em cookie (S05).
 */
public class AgendaPageServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private static final String COOKIE_ULTIMO_LAB = "ultimoLab";
    private static final int TRINTA_DIAS_SEGUNDOS = 30 * 24 * 60 * 60;
    private static final String[] NOMES_DIAS = {"Seg", "Ter", "Qua", "Qui", "Sex"};
    private static final DateTimeFormatter FMT_DIA = DateTimeFormatter.ofPattern("dd/MM");

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        ConnectionFactory cf = PageSupport.getConnectionFactory(getServletContext());

        List<Laboratorio> labs;
        try (Connection conn = cf.abrirConexao()) {
            labs = new LaboratorioDAO(conn).listarAtivos();
        } catch (SQLException e) {
            throw new ServletException("Erro ao carregar laboratorios", e);
        }

        if (labs.isEmpty()) {
            req.setAttribute("laboratorios", labs);
            PageSupport.forward(req, resp, "agenda.jsp");
            return;
        }

        String codigoParam = req.getParameter("lab");
        String codigoCookie = lerCookie(req, COOKIE_ULTIMO_LAB);
        String codigoDesejado = (codigoParam != null && !codigoParam.isBlank()) ? codigoParam : codigoCookie;

        Laboratorio labSelecionado = escolherLaboratorio(labs, codigoDesejado);

        // S05: grava cookie ultimoLab para reabrir no ultimo laboratorio consultado
        if (codigoParam != null && !codigoParam.isBlank()) {
            Cookie cookie = new Cookie(COOKIE_ULTIMO_LAB,
                    URLEncoder.encode(labSelecionado.getCodigo(), StandardCharsets.UTF_8));
            cookie.setHttpOnly(true);
            cookie.setMaxAge(TRINTA_DIAS_SEGUNDOS);
            cookie.setPath(req.getContextPath().isEmpty() ? "/" : req.getContextPath());
            resp.addCookie(cookie);
        }

        LocalDate dataRef = parseData(req.getParameter("data"));
        LocalDate segunda = dataRef.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate sexta = segunda.plusDays(4);

        List<Map<String, String>> diasSemana = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            LocalDate dia = segunda.plusDays(i);
            Map<String, String> item = new LinkedHashMap<>();
            item.put("rotulo", NOMES_DIAS[i] + " " + dia.format(FMT_DIA));
            item.put("iso", dia.toString());
            diasSemana.add(item);
        }

        List<Reserva> reservas = new ReservaService(cf).buscarAgendaSemana(labSelecionado.getId(), segunda);
        List<Map<String, Object>> grade = montarGrade(segunda, reservas);

        req.setAttribute("laboratorios", labs);
        req.setAttribute("labSelecionado", labSelecionado);
        req.setAttribute("diasSemana", diasSemana);
        req.setAttribute("grade", grade);
        req.setAttribute("semanaInicio", segunda.format(FMT_DIA));
        req.setAttribute("semanaFim", sexta.format(FMT_DIA));
        req.setAttribute("semanaAnterior", segunda.minusWeeks(1).toString());
        req.setAttribute("semanaAtual", LocalDate.now().toString());
        req.setAttribute("semanaProxima", segunda.plusWeeks(1).toString());

        PageSupport.forward(req, resp, "agenda.jsp");
    }

    private Laboratorio escolherLaboratorio(List<Laboratorio> labs, String codigo) {
        if (codigo != null && !codigo.isBlank()) {
            for (Laboratorio lab : labs) {
                if (lab.getCodigo().equalsIgnoreCase(codigo.trim())) {
                    return lab;
                }
            }
        }
        return labs.get(0);
    }

    private String lerCookie(HttpServletRequest req, String nome) {
        Cookie[] cookies = req.getCookies();
        if (cookies == null) {
            return null;
        }
        for (Cookie c : cookies) {
            if (nome.equals(c.getName()) && c.getValue() != null) {
                return URLDecoder.decode(c.getValue(), StandardCharsets.UTF_8);
            }
        }
        return null;
    }

    private LocalDate parseData(String valor) {
        if (valor != null && !valor.isBlank()) {
            try {
                return LocalDate.parse(valor.trim());
            } catch (DateTimeParseException ignored) {
            }
        }
        LocalDate hoje = LocalDate.now();
        if (hoje.getDayOfWeek() == DayOfWeek.SATURDAY || hoje.getDayOfWeek() == DayOfWeek.SUNDAY) {
            return hoje.with(TemporalAdjusters.next(DayOfWeek.MONDAY));
        }
        return hoje;
    }

    private List<Map<String, Object>> montarGrade(LocalDate segunda, List<Reserva> reservas) {
        List<Map<String, Object>> linhas = new ArrayList<>();
        for (int hora = 7; hora < 23; hora++) {
            Map<String, Object> linha = new LinkedHashMap<>();
            linha.put("horaLabel", String.format("%02d:00 - %02d:00", hora, hora + 1));
            linha.put("hora", hora);

            List<Map<String, Object>> celulas = new ArrayList<>();
            for (int d = 0; d < 5; d++) {
                LocalDate dia = segunda.plusDays(d);
                Reserva ocupada = encontrarReservaNaFaixa(reservas, dia, hora);
                Map<String, Object> cel = new LinkedHashMap<>();
                cel.put("dataIso", dia.toString());
                cel.put("horaInicio", hora);
                cel.put("horaFim", hora + 1);
                if (ocupada == null) {
                    cel.put("status", "LIVRE");
                } else {
                    cel.put("status", ocupada.getStatus().name());
                    cel.put("finalidade", ocupada.getFinalidade());
                    cel.put("usuarioNome", ocupada.getUsuarioNome());
                }
                celulas.add(cel);
            }
            linha.put("celulas", celulas);
            linhas.add(linha);
        }
        return linhas;
    }

    private Reserva encontrarReservaNaFaixa(List<Reserva> reservas, LocalDate dia, int hora) {
        for (Reserva r : reservas) {
            if (r.getData().equals(dia) && r.getHoraInicio() <= hora && r.getHoraFim() > hora) {
                return r;
            }
        }
        return null;
    }
}
