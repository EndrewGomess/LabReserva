package br.edu.ifsp.labreserva.web.page;

import br.edu.ifsp.labreserva.dao.ConnectionFactory;
import br.edu.ifsp.labreserva.model.Reserva;
import br.edu.ifsp.labreserva.model.UsuarioSessao;
import br.edu.ifsp.labreserva.service.LaboratorioServiceImpl;
import br.edu.ifsp.labreserva.service.RegraNegocioException;
import br.edu.ifsp.labreserva.service.ReservaService;
import br.edu.ifsp.labreserva.service.ReservaServiceImpl;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import br.edu.ifsp.labreserva.validator.ReservaValidator;
import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

public class NovaReservaPageServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        carregarLaboratorios(req);

        String labIdParam = req.getParameter("labId");
        String dataParam = req.getParameter("data");
        String iniParam = req.getParameter("horaInicio");
        String fimParam = req.getParameter("horaFim");

        if (labIdParam != null) {
            req.setAttribute("formLabId", labIdParam);
        }
        if (dataParam != null) {
            req.setAttribute("formData", dataParam);
        }
        if (iniParam != null) {
            req.setAttribute("formHoraInicio", iniParam);
        }
        if (fimParam != null) {
            req.setAttribute("formHoraFim", fimParam);
        }

        PageSupport.forward(req, resp, "nova-reserva.jsp");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        UsuarioSessao usuario = PageSupport.getUsuarioLogado(req);
        if (usuario == null) {
            resp.sendRedirect(req.getContextPath() + "/login");
            return;
        }

        String labIdStr = req.getParameter("laboratorioId");
        String dataStr = req.getParameter("data");
        String horaInicioStr = req.getParameter("horaInicio");
        String horaFimStr = req.getParameter("horaFim");
        String participantesStr = req.getParameter("participantes");
        String finalidade = req.getParameter("finalidade");
        boolean recorrente = "on".equalsIgnoreCase(req.getParameter("recorrente"))
                || "true".equalsIgnoreCase(req.getParameter("recorrente"));
        String semanasStr = req.getParameter("semanas");

        req.setAttribute("formLabId", labIdStr);
        req.setAttribute("formData", dataStr);
        req.setAttribute("formHoraInicio", horaInicioStr);
        req.setAttribute("formHoraFim", horaFimStr);
        req.setAttribute("formParticipantes", participantesStr);
        req.setAttribute("formFinalidade", finalidade);
        req.setAttribute("formRecorrente", recorrente);
        req.setAttribute("formSemanas", semanasStr);

        List<String> erros = new ArrayList<>();
        Reserva reserva = new Reserva();

        Long labId = PageSupport.parseLongSeguro(labIdStr);
        if (labId != null) {
            reserva.setLaboratorioId(labId);
        }

        if (dataStr != null && !dataStr.isBlank()) {
            try {
                reserva.setData(LocalDate.parse(dataStr.trim()));
            } catch (DateTimeParseException e) {
                reserva.setData(null);
            }
        }

        Integer horaInicio = PageSupport.parseIntSeguro(horaInicioStr);
        Integer horaFim = PageSupport.parseIntSeguro(horaFimStr);
        Integer participantes = PageSupport.parseIntSeguro(participantesStr);
        Integer semanas = PageSupport.parseIntSeguro(semanasStr);

        if (horaInicio != null) {
            reserva.setHoraInicio(horaInicio);
        }
        if (horaFim != null) {
            reserva.setHoraFim(horaFim);
        }
        if (participantes != null) {
            reserva.setParticipantes(participantes);
        }
        reserva.setFinalidade(finalidade);

        if (recorrente && semanas == null) {
            erros.add("Informe a quantidade de semanas.");
        }
        if (reserva.getData() == null || !erros.isEmpty()) {
            erros.addAll(new ReservaValidator().validar(reserva, false, null));
            resp.setStatus(400);
            carregarLaboratorios(req);
            PageSupport.forwardComErros(req, resp, "nova-reserva.jsp", erros);
            return;
        }

        ConnectionFactory cf = PageSupport.getConnectionFactory(getServletContext());
        ReservaService service = new ReservaServiceImpl(cf);
        try {
            if (recorrente) {
                List<Reserva> criadas = service.criarReservaRecorrente(reserva, semanas, usuario);
                PageSupport.redirectComSucesso(req, resp, "/minhas-reservas",
                        "Reserva recorrente criada com sucesso (" + criadas.size() + " ocorrencias).");
            } else {
                Reserva criada = service.criarReserva(reserva, usuario);
                PageSupport.redirectComSucesso(req, resp, "/minhas-reservas",
                        "Reserva #" + criada.getId() + " registrada (" + criada.getStatus() + ").");
            }
        } catch (RegraNegocioException e) {
            resp.setStatus(e.getStatusHttp());
            carregarLaboratorios(req);
            PageSupport.forwardComErros(req, resp, "nova-reserva.jsp",
                    e.getDetalhes().isEmpty() ? List.of(e.getMessage()) : e.getDetalhes());
        }
    }

    private void carregarLaboratorios(HttpServletRequest req) throws ServletException {
        ConnectionFactory cf = PageSupport.getConnectionFactory(getServletContext());
        req.setAttribute("laboratorios", new LaboratorioServiceImpl(cf).listarAtivos(PageSupport.getUsuarioLogado(req)));
    }
}
