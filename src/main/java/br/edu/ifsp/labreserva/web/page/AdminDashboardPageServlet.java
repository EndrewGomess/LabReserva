package br.edu.ifsp.labreserva.web.page;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;

import br.edu.ifsp.labreserva.dao.ConnectionFactory;
import br.edu.ifsp.labreserva.dao.LaboratorioDAO;
import br.edu.ifsp.labreserva.model.Laboratorio;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

public class AdminDashboardPageServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        ConnectionFactory cf = PageSupport.getConnectionFactory(getServletContext());
        Map<String, Integer> porStatus = new LinkedHashMap<>();

        try (Connection conn = cf.abrirConexao()) {
            var labs = new LaboratorioDAO(conn).listarTodos();
            long ativos = labs.stream().filter(Laboratorio::isAtivo).count();
            req.setAttribute("totalLabs", labs.size());
            req.setAttribute("labsAtivos", ativos);

            String sql = "SELECT status, COUNT(*) AS total FROM reservas GROUP BY status";
            try (PreparedStatement ps = conn.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    porStatus.put(rs.getString("status"), rs.getInt("total"));
                }
            }
        } catch (SQLException e) {
            throw new ServletException("Erro ao carregar resumo do dashboard", e);
        }

        Object online = getServletContext().getAttribute("sessoesAtivas");
        req.setAttribute("usuariosOnline", online != null ? online : 0);
        req.setAttribute("reservasPorStatus", porStatus);
        PageSupport.forward(req, resp, "admin-dashboard.jsp");
    }
}
