package br.edu.ifsp.labreserva.service;

import br.edu.ifsp.labreserva.dao.ConnectionFactory;
import br.edu.ifsp.labreserva.dao.DAOException;
import br.edu.ifsp.labreserva.dao.LaboratorioDAO;
import br.edu.ifsp.labreserva.model.Laboratorio;
import br.edu.ifsp.labreserva.model.UsuarioSessao;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;

public class DashboardServiceImpl implements DashboardService {
    private final ConnectionFactory cf;

    public DashboardServiceImpl(ConnectionFactory cf) {
        this.cf = cf;
    }

    public Resumo consultar(int usuariosOnline, UsuarioSessao ator) {
        Permissoes.exigirAdmin(ator);
        Map<String, Integer> porStatus = new LinkedHashMap<>();

        try (Connection conn = cf.abrirConexao()) {
            var labs = new LaboratorioDAO(conn).listarTodos();
            long ativos = labs.stream().filter(Laboratorio::isAtivo).count();

            String sql = "SELECT status, COUNT(*) AS total FROM reservas GROUP BY status";
            try (PreparedStatement ps = conn.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    porStatus.put(rs.getString("status"), rs.getInt("total"));
                }
            }
            return new Resumo(labs.size(), ativos, Map.copyOf(porStatus), usuariosOnline);
        } catch (SQLException e) {
            throw new DAOException("Erro ao carregar resumo do dashboard", e);
        }

    }
}
