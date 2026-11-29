package br.edu.ifsp.labreserva.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import br.edu.ifsp.labreserva.model.Laboratorio;

public class LaboratorioDAO {

    private final Connection conn;

    public LaboratorioDAO(Connection conn) {
        this.conn = conn;
    }

    public List<Laboratorio> listarTodos() {
        String sql = "SELECT id, codigo, nome, capacidade, recursos, ativo FROM laboratorios ORDER BY codigo";
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<Laboratorio> lista = new ArrayList<>();
            while (rs.next()) {
                lista.add(mapear(rs));
            }
            return lista;
        } catch (SQLException e) {
            throw new DAOException("Erro ao listar laboratorios", e);
        }
    }

    public List<Laboratorio> listarAtivos() {
        String sql = "SELECT id, codigo, nome, capacidade, recursos, ativo FROM laboratorios WHERE ativo = TRUE ORDER BY codigo";
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<Laboratorio> lista = new ArrayList<>();
            while (rs.next()) {
                lista.add(mapear(rs));
            }
            return lista;
        } catch (SQLException e) {
            throw new DAOException("Erro ao listar laboratorios ativos", e);
        }
    }

    public Optional<Laboratorio> buscarPorId(long id) {
        return buscarPorId(id, false);
    }

    public Optional<Laboratorio> travarParaAtualizacao(long id) {
        return buscarPorId(id, true);
    }

    private Optional<Laboratorio> buscarPorId(long id, boolean forUpdate) {
        String sql = "SELECT id, codigo, nome, capacidade, recursos, ativo FROM laboratorios WHERE id = ?"
                + (forUpdate ? " FOR UPDATE" : "");
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapear(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new DAOException("Erro ao buscar laboratorio por id", e);
        }
    }

    public Optional<Laboratorio> buscarPorCodigo(String codigo) {
        String sql = "SELECT id, codigo, nome, capacidade, recursos, ativo FROM laboratorios WHERE UPPER(codigo) = UPPER(?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, codigo);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapear(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new DAOException("Erro ao buscar laboratorio por codigo", e);
        }
    }

    public Laboratorio inserir(Laboratorio lab) {
        String sql = "INSERT INTO laboratorios (codigo, nome, capacidade, recursos, ativo) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, lab.getCodigo().trim().toUpperCase());
            ps.setString(2, lab.getNome().trim());
            ps.setInt(3, lab.getCapacidade());
            ps.setString(4, lab.getRecursos().trim());
            ps.setBoolean(5, lab.isAtivo());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    lab.setId(rs.getLong(1));
                }
            }
            return lab;
        } catch (SQLException e) {
            throw new DAOException("Erro ao inserir laboratorio", e);
        }
    }

    public boolean atualizar(Laboratorio lab) {
        String sql = "UPDATE laboratorios SET codigo = ?, nome = ?, capacidade = ?, recursos = ?, ativo = ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, lab.getCodigo().trim().toUpperCase());
            ps.setString(2, lab.getNome().trim());
            ps.setInt(3, lab.getCapacidade());
            ps.setString(4, lab.getRecursos().trim());
            ps.setBoolean(5, lab.isAtivo());
            ps.setLong(6, lab.getId());
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new DAOException("Erro ao atualizar laboratorio", e);
        }
    }

    public boolean alterarAtivo(long id, boolean ativo) {
        String sql = "UPDATE laboratorios SET ativo = ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBoolean(1, ativo);
            ps.setLong(2, id);
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new DAOException("Erro ao alterar status do laboratorio", e);
        }
    }

    private Laboratorio mapear(ResultSet rs) throws SQLException {
        return new Laboratorio(
                rs.getLong("id"),
                rs.getString("codigo"),
                rs.getString("nome"),
                rs.getInt("capacidade"),
                rs.getString("recursos"),
                rs.getBoolean("ativo")
        );
    }
}
