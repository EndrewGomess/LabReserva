package br.edu.ifsp.labreserva.web.page;

import br.edu.ifsp.labreserva.dao.ConnectionFactory;
import br.edu.ifsp.labreserva.model.Reserva;
import br.edu.ifsp.labreserva.model.UsuarioSessao;
import br.edu.ifsp.labreserva.service.RegraNegocioException;
import br.edu.ifsp.labreserva.service.ReservaService;
import br.edu.ifsp.labreserva.service.ReservaServiceImpl;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;

public class AdminPendentesPageServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        ConnectionFactory cf = PageSupport.getConnectionFactory(getServletContext());
        List<Reserva> pendentes = new ReservaServiceImpl(cf).listarPendentes(PageSupport.getUsuarioLogado(req));
        req.setAttribute("pendentes", pendentes);
        PageSupport.forward(req, resp, "admin-pendentes.jsp");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        UsuarioSessao admin = PageSupport.getUsuarioLogado(req);
        if (admin == null) {
            resp.sendRedirect(req.getContextPath() + "/login");
            return;
        }

        Long reservaId = PageSupport.parseLongSeguro(req.getParameter("reservaId"));
        String acao = req.getParameter("acao");
        if (reservaId == null || acao == null) {
            resp.setStatus(400);
            req.setAttribute("erros", java.util.List.of("Acao ou reserva invalida."));
            doGet(req, resp);
            return;
        }

        ConnectionFactory cf = PageSupport.getConnectionFactory(getServletContext());
        ReservaService service = new ReservaServiceImpl(cf);
        try {
            if ("aprovar".equals(acao)) {
                service.aprovarReserva(reservaId, admin);
                PageSupport.redirectComSucesso(req, resp, "/admin/pendentes",
                        "Reserva #" + reservaId + " aprovada.");
            } else if ("recusar".equals(acao)) {
                service.recusarReserva(reservaId, admin);
                PageSupport.redirectComSucesso(req, resp, "/admin/pendentes",
                        "Reserva #" + reservaId + " recusada.");
            } else {
                resp.setStatus(400);
                req.setAttribute("erros", java.util.List.of("Acao desconhecida."));
                doGet(req, resp);
            }
        } catch (RegraNegocioException e) {
            resp.setStatus(e.getStatusHttp());
            req.setAttribute("erros", java.util.List.of(e.getMessage()));
            doGet(req, resp);
        }
    }
}
