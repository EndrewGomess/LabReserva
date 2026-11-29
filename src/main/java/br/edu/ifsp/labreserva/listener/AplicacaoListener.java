package br.edu.ifsp.labreserva.listener;

import br.edu.ifsp.labreserva.dao.ConnectionFactory;
import br.edu.ifsp.labreserva.web.page.PageSupport;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;

/**
 * F06: testa o acesso ao banco na subida da aplicacao e registra inicio e parada.
 */
public class AplicacaoListener implements ServletContextListener {

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        ConnectionFactory cf = ConnectionFactory.aPartirDaConfiguracao();
        sce.getServletContext().setAttribute(PageSupport.ATRIBUTO_CF, cf);
        boolean ok = cf.testarConexao();
        System.out.println("[LabReserva] Aplicacao iniciada. Conexao com banco: " + (ok ? "OK" : "FALHA"));
    }

    @Override
    public void contextDestroyed(ServletContextEvent sce) {
        System.out.println("[LabReserva] Aplicacao encerrada.");
    }
}
