package br.edu.ifsp.labreserva.service;

import br.edu.ifsp.labreserva.dao.ConnectionFactory;
import br.edu.ifsp.labreserva.dao.DAOException;
import br.edu.ifsp.labreserva.dao.LaboratorioDAO;
import br.edu.ifsp.labreserva.model.Laboratorio;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.function.Function;

public class LaboratorioServiceImpl implements LaboratorioService {
    private final ConnectionFactory factory;

    public LaboratorioServiceImpl(ConnectionFactory factory) {
        this.factory = factory;
    }

    private <T> T executar(Function<LaboratorioDAO, T> operacao) {
        try (Connection conn = factory.abrirConexao()) {
            return operacao.apply(new LaboratorioDAO(conn));
        } catch (SQLException e) {
            throw new DAOException("Erro ao acessar laboratorios.", e);
        }
    }

    public List<Laboratorio> listarAtivos() {
        return executar(LaboratorioDAO::listarAtivos);
    }

    public List<Laboratorio> listarTodos() {
        return executar(LaboratorioDAO::listarTodos);
    }

    public Laboratorio buscarPorCodigo(String codigo) {
        return executar(dao -> dao.buscarPorCodigo(codigo)).orElseThrow(this::ausente);
    }

    public Laboratorio buscarPorId(long id) {
        return executar(dao -> dao.buscarPorId(id)).orElseThrow(this::ausente);
    }

    public Laboratorio salvar(Laboratorio lab) {
        return executar(dao -> {
            if (lab.getId() == null) {
                return dao.inserir(lab);
            }
            if (!dao.atualizar(lab)) {
                throw ausente();
            }
            return lab;
        });
    }

    public void alterarAtivo(long id, boolean ativo) {
        if (!executar(dao -> dao.alterarAtivo(id, ativo))) {
            throw ausente();
        }
    }

    private RegraNegocioException ausente() {
        return new RegraNegocioException(404, "Laboratorio nao encontrado.");
    }
}
