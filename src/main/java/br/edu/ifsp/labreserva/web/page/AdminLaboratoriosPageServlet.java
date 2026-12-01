package br.edu.ifsp.labreserva.web.page;

import br.edu.ifsp.labreserva.dao.ConnectionFactory;
import br.edu.ifsp.labreserva.model.Laboratorio;
import br.edu.ifsp.labreserva.service.DadosInvalidosException;
import br.edu.ifsp.labreserva.service.LaboratorioServiceImpl;
import br.edu.ifsp.labreserva.service.RegraNegocioException;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

public class AdminLaboratoriosPageServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        carregarLista(req);

        Long editId = PageSupport.parseLongSeguro(req.getParameter("editar"));
        if (editId != null) {
            ConnectionFactory cf = PageSupport.getConnectionFactory(getServletContext());
            Laboratorio lab;
            try {
                lab = new LaboratorioServiceImpl(cf).buscarPorId(editId, PageSupport.getUsuarioLogado(req));
            } catch (RegraNegocioException e) {
                resp.setStatus(e.getStatusHttp());
                PageSupport.forwardComErros(req, resp, "admin-laboratorios.jsp", e.getDetalhes());
                return;
            }
            req.setAttribute("formId", lab.getId());
            req.setAttribute("formCodigo", lab.getCodigo());
            req.setAttribute("formNome", lab.getNome());
            req.setAttribute("formCapacidade", lab.getCapacidade());
            req.setAttribute("formRecursos", lab.getRecursos());
            req.setAttribute("formAtivo", lab.isAtivo());
        }
        PageSupport.forward(req, resp, "admin-laboratorios.jsp");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        String acao = req.getParameter("acao");
        ConnectionFactory cf = PageSupport.getConnectionFactory(getServletContext());

        if ("alternarAtivo".equals(acao)) {
            Long id = PageSupport.parseLongSeguro(req.getParameter("id"));
            boolean novoAtivo = "true".equalsIgnoreCase(req.getParameter("ativo"));
            if (id != null) {
                try {
                    new LaboratorioServiceImpl(cf).alterarAtivo(id, novoAtivo, PageSupport.getUsuarioLogado(req));
                    PageSupport.redirectComSucesso(req, resp, "/admin/laboratorios", "Status atualizado.");
                } catch (RegraNegocioException e) {
                    resp.setStatus(e.getStatusHttp());
                    carregarLista(req);
                    PageSupport.forwardComErros(req, resp, "admin-laboratorios.jsp", e.getDetalhes());
                }
                return;
            }
            resp.setStatus(400);
            req.setAttribute("erros", java.util.List.of("Laboratorio invalido."));
            doGet(req, resp);
            return;
        }

        String idStr = req.getParameter("id");
        String codigo = req.getParameter("codigo");
        String nome = req.getParameter("nome");
        String capacidadeStr = req.getParameter("capacidade");
        String recursos = req.getParameter("recursos");
        boolean ativo = "on".equalsIgnoreCase(req.getParameter("ativo"))
                || "true".equalsIgnoreCase(req.getParameter("ativo"));

        req.setAttribute("formId", idStr);
        req.setAttribute("formCodigo", codigo);
        req.setAttribute("formNome", nome);
        req.setAttribute("formCapacidade", capacidadeStr);
        req.setAttribute("formRecursos", recursos);
        req.setAttribute("formAtivo", ativo);

        Laboratorio lab = new Laboratorio();
        lab.setId(PageSupport.parseLongSeguro(idStr));
        lab.setCodigo(codigo);
        lab.setNome(nome);
        Integer cap = PageSupport.parseIntSeguro(capacidadeStr);
        lab.setCapacidade(cap != null ? cap : 0);
        lab.setRecursos(recursos);
        lab.setAtivo(ativo);

        try {
            if (idStr != null && !idStr.isBlank() && lab.getId() == null) {
                throw new DadosInvalidosException("Identificador invalido.");
            }
            new LaboratorioServiceImpl(cf).salvar(lab, PageSupport.getUsuarioLogado(req));
            PageSupport.redirectComSucesso(req, resp, "/admin/laboratorios", "Laboratorio salvo.");
        } catch (RegraNegocioException e) {
            resp.setStatus(e.getStatusHttp());
            carregarLista(req);
            PageSupport.forwardComErros(req, resp, "admin-laboratorios.jsp", e.getDetalhes());
        }
    }

    private void carregarLista(HttpServletRequest req) throws ServletException {
        ConnectionFactory cf = PageSupport.getConnectionFactory(getServletContext());
        req.setAttribute("laboratorios", new LaboratorioServiceImpl(cf).listarTodos(PageSupport.getUsuarioLogado(req)));
    }
}
