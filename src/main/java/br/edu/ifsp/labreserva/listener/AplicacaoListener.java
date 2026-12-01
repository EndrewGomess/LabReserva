package br.edu.ifsp.labreserva.listener;

import br.edu.ifsp.labreserva.dao.ConnectionFactory;
import br.edu.ifsp.labreserva.web.page.PageSupport;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;

public class AplicacaoListener implements ServletContextListener {

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        ConnectionFactory cf;
        try {
            javax.sql.DataSource ds = javax.naming.InitialContext.doLookup("java:comp/env/jdbc/LabReservaDB");
            cf = ds::getConnection;
        } catch (javax.naming.NamingException e) {
            throw new IllegalStateException("DataSource jdbc/LabReservaDB indisponivel.", e);
        }
        sce.getServletContext().setAttribute(PageSupport.ATRIBUTO_CF, cf);
        boolean ok = cf.testarConexao();
        System.out.println("[LabReserva] Aplicacao iniciada. Conexao com banco: " + (ok ? "OK" : "FALHA"));
    }

    @Override
    public void contextDestroyed(ServletContextEvent sce) {
        System.out.println("[LabReserva] Aplicacao encerrada.");
    }
}
