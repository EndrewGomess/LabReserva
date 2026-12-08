package br.edu.ifsp.labreserva.dao;

import br.edu.ifsp.labreserva.model.Reserva;
import br.edu.ifsp.labreserva.model.enums.StatusReserva;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class ReservaDAO {

    private static final String SELECT_BASE =
            "SELECT r.id, r.laboratorio_id, r.usuario_id, r.data, r.hora_inicio, r.hora_fim, " +
            "r.participantes, r.finalidade, r.status, r.criada_em, r.grupo_recorrencia, " +
            "l.codigo AS lab_codigo, l.nome AS lab_nome, u.nome AS usuario_nome " +
            "FROM reservas r " +
            "JOIN laboratorios l ON l.id = r.laboratorio_id " +
            "JOIN usuarios u ON u.id = r.usuario_id ";

    private final Connection conn;

    public ReservaDAO(Connection conn) {
        this.conn = conn;
    }

    public Reserva inserir(Reserva reserva) {
        String sql = "INSERT INTO reservas (laboratorio_id, usuario_id, data, hora_inicio, hora_fim, " +
                "participantes, finalidade, status, grupo_recorrencia) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, reserva.getLaboratorioId());
            ps.setLong(2, reserva.getUsuarioId());
            ps.setDate(3, Date.valueOf(reserva.getData()));
            ps.setInt(4, reserva.getHoraInicio());
            ps.setInt(5, reserva.getHoraFim());
            ps.setInt(6, reserva.getParticipantes());
            ps.setString(7, reserva.getFinalidade().trim());
            ps.setString(8, reserva.getStatus().name());
            if (reserva.getGrupoRecorrencia() == null || reserva.getGrupoRecorrencia().isBlank()) {
                ps.setNull(9, Types.VARCHAR);
            } else {
                ps.setString(9, reserva.getGrupoRecorrencia());
            }
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    reserva.setId(rs.getLong(1));
                }
            }
            return reserva;
        } catch (SQLException e) {
            throw new DAOException("Erro ao inserir reserva", e);
        }
    }

    public Optional<Reserva> buscarPorId(long id) {
        String sql = SELECT_BASE + "WHERE r.id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapear(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new DAOException("Erro ao buscar reserva por id", e);
        }
    }

    public Optional<Reserva> buscarPorIdParaAtualizacao(long id) {
        String sql = SELECT_BASE + "WHERE r.id = ? FOR UPDATE";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapear(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new DAOException("Erro ao travar reserva por id", e);
        }
    }

    public List<Reserva> buscarAgendaLabPeriodo(long laboratorioId, LocalDate inicio, LocalDate fim) {
        String sql = SELECT_BASE +
                "WHERE r.laboratorio_id = ? AND r.data BETWEEN ? AND ? " +
                "AND r.status IN ('PENDENTE', 'CONFIRMADA') " +
                "ORDER BY r.data ASC, r.hora_inicio ASC";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, laboratorioId);
            ps.setDate(2, Date.valueOf(inicio));
            ps.setDate(3, Date.valueOf(fim));
            try (ResultSet rs = ps.executeQuery()) {
                return mapearLista(rs);
            }
        } catch (SQLException e) {
            throw new DAOException("Erro ao consultar agenda do laboratorio", e);
        }
    }

    public List<Reserva> listarPorUsuario(long usuarioId) {
        String sql = SELECT_BASE + "WHERE r.usuario_id = ? ORDER BY r.data DESC, r.hora_inicio DESC";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, usuarioId);
            try (ResultSet rs = ps.executeQuery()) {
                return mapearLista(rs);
            }
        } catch (SQLException e) {
            throw new DAOException("Erro ao listar reservas do usuario", e);
        }
    }

    public List<Reserva> listarPendentes() {
        String sql = SELECT_BASE + "WHERE r.status = 'PENDENTE' ORDER BY r.data ASC, r.hora_inicio ASC";
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return mapearLista(rs);
        } catch (SQLException e) {
            throw new DAOException("Erro ao listar reservas pendentes", e);
        }
    }

    public List<Reserva> buscarSobrepostas(long laboratorioId, LocalDate data, int horaInicio, int horaFim) {
        String sql = SELECT_BASE +
                "WHERE r.laboratorio_id = ? AND r.data = ? " +
                "AND r.status IN ('PENDENTE', 'CONFIRMADA') " +
                "AND r.hora_inicio < ? AND r.hora_fim > ? " +
                "ORDER BY r.hora_inicio ASC";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, laboratorioId);
            ps.setDate(2, Date.valueOf(data));
            ps.setInt(3, horaFim);
            ps.setInt(4, horaInicio);
            try (ResultSet rs = ps.executeQuery()) {
                return mapearLista(rs);
            }
        } catch (SQLException e) {
            throw new DAOException("Erro ao buscar reservas sobrepostas", e);
        }
    }

    public List<Reserva> buscarConfirmadasSobrepostas(long laboratorioId, LocalDate data, int horaInicio, int horaFim, long ignorarReservaId) {
        String sql = SELECT_BASE +
                "WHERE r.laboratorio_id = ? AND r.data = ? AND r.id <> ? " +
                "AND r.status = 'CONFIRMADA' " +
                "AND r.hora_inicio < ? AND r.hora_fim > ? " +
                "ORDER BY r.hora_inicio ASC";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, laboratorioId);
            ps.setDate(2, Date.valueOf(data));
            ps.setLong(3, ignorarReservaId);
            ps.setInt(4, horaFim);
            ps.setInt(5, horaInicio);
            try (ResultSet rs = ps.executeQuery()) {
                return mapearLista(rs);
            }
        } catch (SQLException e) {
            throw new DAOException("Erro ao buscar reservas confirmadas sobrepostas", e);
        }
    }

    public int contarFuturasAtivasDoUsuario(long usuarioId, java.time.LocalDateTime instante) {
        String sql = "SELECT COUNT(*) FROM reservas WHERE usuario_id = ? AND (data > ? OR (data = ? AND hora_inicio > ?)) AND status IN ('PENDENTE', 'CONFIRMADA')";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, usuarioId);
            ps.setDate(2, Date.valueOf(instante.toLocalDate()));
            ps.setDate(3, Date.valueOf(instante.toLocalDate()));
            ps.setInt(4, instante.getHour());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException e) {
            throw new DAOException("Erro ao contar reservas futuras do usuario", e);
        }
    }

    public List<Reserva> consultar(StatusReserva status, String laboratorio) {
        boolean filtrarLab = laboratorio != null && !laboratorio.isBlank();
        String sql = SELECT_BASE + " WHERE 1 = 1"
                + (status == null ? "" : " AND r.status = ?")
                + (filtrarLab ? " AND UPPER(l.codigo) = UPPER(?)" : "")
                + " ORDER BY r.data DESC, r.hora_inicio DESC, r.id";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            int indice = 1;
            if (status != null) ps.setString(indice++, status.name());
            if (filtrarLab) ps.setString(indice, laboratorio.trim());
            try (ResultSet rs = ps.executeQuery()) {
                return mapearLista(rs);
            }
        } catch (SQLException e) {
            throw new DAOException("Erro ao consultar reservas.", e);
        }
    }

    public boolean atualizarStatus(long id, StatusReserva novoStatus) {
        String sql = "UPDATE reservas SET status = ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, novoStatus.name());
            ps.setLong(2, id);
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new DAOException("Erro ao atualizar status da reserva", e);
        }
    }

    private List<Reserva> mapearLista(ResultSet rs) throws SQLException {
        List<Reserva> lista = new ArrayList<>();
        while (rs.next()) {
            lista.add(mapear(rs));
        }
        return lista;
    }

    private Reserva mapear(ResultSet rs) throws SQLException {
        Reserva r = new Reserva();
        r.setId(rs.getLong("id"));
        r.setLaboratorioId(rs.getLong("laboratorio_id"));
        r.setUsuarioId(rs.getLong("usuario_id"));
        r.setData(rs.getDate("data").toLocalDate());
        r.setHoraInicio(rs.getInt("hora_inicio"));
        r.setHoraFim(rs.getInt("hora_fim"));
        r.setParticipantes(rs.getInt("participantes"));
        r.setFinalidade(rs.getString("finalidade"));
        r.setStatus(StatusReserva.valueOf(rs.getString("status")));
        Timestamp ts = rs.getTimestamp("criada_em");
        if (ts != null) {
            r.setCriadaEm(ts.toLocalDateTime());
        }
        r.setGrupoRecorrencia(rs.getString("grupo_recorrencia"));
        r.setLaboratorioCodigo(rs.getString("lab_codigo"));
        r.setLaboratorioNome(rs.getString("lab_nome"));
        r.setUsuarioNome(rs.getString("usuario_nome"));
        return r;
    }
}
