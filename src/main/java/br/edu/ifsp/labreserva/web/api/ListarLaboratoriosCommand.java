package br.edu.ifsp.labreserva.web.api;

import java.sql.Connection;
import java.util.List;

import br.edu.ifsp.labreserva.dao.ConnectionFactory;
import br.edu.ifsp.labreserva.dao.LaboratorioDAO;
import br.edu.ifsp.labreserva.model.Laboratorio;
import br.edu.ifsp.labreserva.web.page.PageSupport;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

public class ListarLaboratoriosCommand implements Command {

    @Override
    public void executar(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        ConnectionFactory cf = PageSupport.getConnectionFactory(req.getServletContext());
        try (Connection conn = cf.abrirConexao()) {
            List<Laboratorio> labs = new LaboratorioDAO(conn).listarTodos();
            ApiSupport.escreverJson(resp, HttpServletResponse.SC_OK, labs);
        }
    }
}
