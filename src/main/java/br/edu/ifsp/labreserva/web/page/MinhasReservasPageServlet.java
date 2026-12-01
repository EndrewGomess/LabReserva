package br.edu.ifsp.labreserva.web.page;

import br.edu.ifsp.labreserva.dao.ConnectionFactory;
import br.edu.ifsp.labreserva.model.Reserva;
import br.edu.ifsp.labreserva.model.UsuarioSessao;
import br.edu.ifsp.labreserva.service.RegraNegocioException;
import br.edu.ifsp.labreserva.service.ReservaServiceImpl;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MinhasReservasPageServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        UsuarioSessao usuario = PageSupport.getUsuarioLogado(req);
        if (usuario == null) {
            resp.sendRedirect(req.getContextPath() + "/login");
            return;
        }

        ConnectionFactory cf = PageSupport.getConnectionFactory(getServletContext());
        List<Reserva> reservas = new ReservaServiceImpl(cf).listarDoUsuario(usuario);
        Map<Long, Boolean> cancelaveis = new HashMap<>();
        boolean isAdmin = usuario.getPerfil().isAdmin();
        for (Reserva r : reservas) {
            cancelaveis.put(r.getId(), r.isPodeCancelar(usuario.getId(), isAdmin));
        }

        req.setAttribute("reservas", reservas);
        req.setAttribute("cancelaveis", cancelaveis);
        PageSupport.forward(req, resp, "minhas-reservas.jsp");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        UsuarioSessao usuario = PageSupport.getUsuarioLogado(req);
        if (usuario == null) {
            resp.sendRedirect(req.getContextPath() + "/login");
            return;
        }

        Long reservaId = PageSupport.parseLongSeguro(req.getParameter("reservaId"));
        if (reservaId == null) {
            resp.setStatus(400);
            req.setAttribute("erros", java.util.List.of("Reserva invalida para cancelamento."));
            doGet(req, resp);
            return;
        }

        ConnectionFactory cf = PageSupport.getConnectionFactory(getServletContext());
        try {
            new ReservaServiceImpl(cf).cancelarReserva(reservaId, usuario);
            PageSupport.redirectComSucesso(req, resp, "/minhas-reservas", "Reserva #" + reservaId + " cancelada.");
        } catch (RegraNegocioException e) {
            resp.setStatus(e.getStatusHttp());
            req.setAttribute("erros", java.util.List.of(e.getMessage()));
            doGet(req, resp);
        }
    }
}
