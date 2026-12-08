package br.edu.ifsp.labreserva.service;

import br.edu.ifsp.labreserva.dao.ConnectionFactory;
import br.edu.ifsp.labreserva.dao.DAOException;
import br.edu.ifsp.labreserva.dto.DashboardDTO;
import br.edu.ifsp.labreserva.model.UsuarioSessao;
import br.edu.ifsp.labreserva.model.enums.StatusReserva;
import java.sql.*;
import java.time.*;
import java.time.temporal.TemporalAdjusters;
import java.util.LinkedHashMap;
import java.util.Map;

public class DashboardServiceImpl implements DashboardService {
    private final ConnectionFactory conexoes;

    public DashboardServiceImpl(ConnectionFactory conexoes) {
        this.conexoes = conexoes;
    }

    public DashboardDTO consultar(int usuariosOnline, UsuarioSessao ator) {
        Permissoes.exigirAdmin(ator);
        LocalDate segunda = LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        try (Connection conn = conexoes.abrirConexao()) {
            int isolamento = conn.getTransactionIsolation();
            conn.setTransactionIsolation(Connection.TRANSACTION_REPEATABLE_READ);
            try {
                conn.setAutoCommit(false);
                try {
                    var dto = consultarIndicadores(conn, segunda, usuariosOnline);
                    conn.commit();
                    return dto;
                } catch (SQLException | RuntimeException e) {
                    try {
                        conn.rollback();
                    } catch (SQLException falha) {
                        e.addSuppressed(falha);
                    }
                    throw e;
                }
            } finally {
                conn.setTransactionIsolation(isolamento);
            }
        } catch (SQLException e) {
            throw new DAOException("Erro ao consultar indicadores.", e);
        }
    }

    private DashboardDTO consultarIndicadores(Connection conn, LocalDate segunda, int usuariosOnline) throws SQLException {
        String sql = """
                SELECT l.codigo, l.ativo, COALESCE(SUM(r.hora_fim - r.hora_inicio), 0) AS horas,
                       COUNT(*) OVER () AS total_labs,
                       SUM(CASE WHEN l.ativo THEN 1 ELSE 0 END) OVER () AS ativos
                FROM laboratorios l LEFT JOIN reservas r ON r.laboratorio_id = l.id
                  AND r.data BETWEEN ? AND ? AND r.status IN ('PENDENTE','CONFIRMADA')
                GROUP BY l.id, l.codigo, l.ativo ORDER BY l.codigo
                """;
        Map<String, Double> ocupacao = new LinkedHashMap<>();
        int total = 0;
        long ativos = 0;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(segunda));
            ps.setDate(2, Date.valueOf(segunda.plusDays(4)));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ocupacao.put(rs.getString(1), Math.round(rs.getDouble(3) * 10000 / 80) / 100.0);
                    total = rs.getInt("total_labs");
                    ativos = rs.getLong("ativos");
                }
            }
        }
        Map<String, Integer> status = new LinkedHashMap<>();
        for (StatusReserva valor : StatusReserva.values()) status.put(valor.name(), 0);
        status.putAll(contagens(conn, "SELECT status, COUNT(*) FROM reservas GROUP BY status"));
        var top = contagens(conn, """
                SELECT l.codigo, COUNT(*) AS total FROM reservas r
                JOIN laboratorios l ON l.id = r.laboratorio_id
                WHERE r.status IN ('PENDENTE','CONFIRMADA') GROUP BY l.codigo
                ORDER BY total DESC, l.codigo LIMIT 3
                """);
        var horarios = contagens(conn, """
                SELECT hora_inicio, COUNT(*) AS total FROM reservas
                WHERE status IN ('PENDENTE','CONFIRMADA') GROUP BY hora_inicio
                ORDER BY total DESC, hora_inicio LIMIT 1
                """);
        Integer pico = horarios.isEmpty() ? null : Integer.valueOf(horarios.keySet().iterator().next());
        return new DashboardDTO(total, ativos, ocupacao, status, top, pico, usuariosOnline);
    }

    private Map<String, Integer> contagens(Connection conn, String sql) throws SQLException {
        Map<String, Integer> resultado = new LinkedHashMap<>();
        try (PreparedStatement ps = conn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) resultado.put(rs.getString(1), rs.getInt(2));
        }
        return resultado;
    }
}
