package br.edu.ifsp.labreserva.web.api;

import br.edu.ifsp.labreserva.listener.SessaoListener;
import br.edu.ifsp.labreserva.service.DashboardServiceImpl;
import br.edu.ifsp.labreserva.web.page.PageSupport;
import jakarta.servlet.http.*;

public class DashboardCommand implements Command {
    public void executar(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        var servico = new DashboardServiceImpl(PageSupport.getConnectionFactory(req.getServletContext()));
        ApiSupport.escreverJson(resp, 200, servico.consultar(SessaoListener.usuariosOnline(), PageSupport.getUsuarioLogado(req)));
    }
}
