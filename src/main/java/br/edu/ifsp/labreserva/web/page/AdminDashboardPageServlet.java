package br.edu.ifsp.labreserva.web.page;

import br.edu.ifsp.labreserva.dao.ConnectionFactory;
import br.edu.ifsp.labreserva.service.DashboardServiceImpl;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

public class AdminDashboardPageServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        ConnectionFactory cf = PageSupport.getConnectionFactory(getServletContext());
        Integer online = (Integer) getServletContext().getAttribute("sessoesAtivas");
        var resumo = new DashboardServiceImpl(cf).consultar(online == null ? 0 : online, PageSupport.getUsuarioLogado(req));
        req.setAttribute("totalLabs", resumo.totalLabs());
        req.setAttribute("labsAtivos", resumo.labsAtivos());
        req.setAttribute("usuariosOnline", resumo.usuariosOnline());
        req.setAttribute("reservasPorStatus", resumo.reservasPorStatus());
        PageSupport.forward(req, resp, "admin-dashboard.jsp");
    }
}
