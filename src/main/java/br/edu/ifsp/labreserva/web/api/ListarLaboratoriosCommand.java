package br.edu.ifsp.labreserva.web.api;

import br.edu.ifsp.labreserva.dao.ConnectionFactory;
import br.edu.ifsp.labreserva.model.Laboratorio;
import br.edu.ifsp.labreserva.service.LaboratorioServiceImpl;
import br.edu.ifsp.labreserva.web.page.PageSupport;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.List;
import br.edu.ifsp.labreserva.dto.LaboratorioDTO;

public class ListarLaboratoriosCommand implements Command {

    @Override
    public void executar(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        ConnectionFactory cf = PageSupport.getConnectionFactory(req.getServletContext());
        List<Laboratorio> labs = new LaboratorioServiceImpl(cf).listarTodos(PageSupport.getUsuarioLogado(req));
        ApiSupport.escreverJson(resp, HttpServletResponse.SC_OK, labs.stream().map(l -> new LaboratorioDTO(
                l.getId(), l.getCodigo(), l.getNome(), l.getCapacidade(), l.getRecursos(), l.isAtivo())).toList());
    }
}
