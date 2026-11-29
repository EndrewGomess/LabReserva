package br.edu.ifsp.labreserva.web.page;

import java.io.IOException;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

import br.edu.ifsp.labreserva.dao.ConnectionFactory;
import br.edu.ifsp.labreserva.dao.LaboratorioDAO;
import br.edu.ifsp.labreserva.model.Laboratorio;
import br.edu.ifsp.labreserva.validator.LaboratorioValidator;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

public class AdminLaboratoriosPageServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private final LaboratorioValidator validator = new LaboratorioValidator();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        carregarLista(req);

        Long editId = PageSupport.parseLongSeguro(req.getParameter("editar"));
        if (editId != null) {
            ConnectionFactory cf = PageSupport.getConnectionFactory(getServletContext());
            try (Connection conn = cf.abrirConexao()) {
                Optional<Laboratorio> opt = new LaboratorioDAO(conn).buscarPorId(editId);
                if (opt.isPresent()) {
                    Laboratorio lab = opt.get();
                    req.setAttribute("formId", lab.getId());
                    req.setAttribute("formCodigo", lab.getCodigo());
                    req.setAttribute("formNome", lab.getNome());
                    req.setAttribute("formCapacidade", lab.getCapacidade());
                    req.setAttribute("formRecursos", lab.getRecursos());
                    req.setAttribute("formAtivo", lab.isAtivo());
                }
            } catch (SQLException e) {
                throw new ServletException("Erro ao carregar laboratorio", e);
            }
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
                try (Connection conn = cf.abrirConexao()) {
                    new LaboratorioDAO(conn).alterarAtivo(id, novoAtivo);
                    PageSupport.redirectComSucesso(req, resp, "/admin/laboratorios",
                            "Status do laboratorio atualizado.");
                    return;
                } catch (SQLException e) {
                    throw new ServletException("Erro ao alterar status do laboratorio", e);
                }
            }
            PageSupport.redirectComErro(req, resp, "/admin/laboratorios", "Laboratorio invalido.");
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

        List<String> erros = validator.validar(lab);
        if (!erros.isEmpty()) {
            carregarLista(req);
            PageSupport.forwardComErros(req, resp, "admin-laboratorios.jsp", erros);
            return;
        }

        try (Connection conn = cf.abrirConexao()) {
            LaboratorioDAO dao = new LaboratorioDAO(conn);
            Optional<Laboratorio> existente = dao.buscarPorCodigo(lab.getCodigo().trim());
            if (existente.isPresent() && (lab.getId() == null || !existente.get().getId().equals(lab.getId()))) {
                carregarLista(req);
                PageSupport.forwardComErros(req, resp, "admin-laboratorios.jsp",
                        List.of("Ja existe um laboratorio com o codigo " + lab.getCodigo().trim().toUpperCase() + "."));
                return;
            }
            if (lab.getId() == null) {
                dao.inserir(lab);
                PageSupport.redirectComSucesso(req, resp, "/admin/laboratorios",
                        "Laboratorio " + lab.getCodigo().toUpperCase() + " cadastrado.");
            } else {
                dao.atualizar(lab);
                PageSupport.redirectComSucesso(req, resp, "/admin/laboratorios",
                        "Laboratorio " + lab.getCodigo().toUpperCase() + " atualizado.");
            }
        } catch (SQLException e) {
            throw new ServletException("Erro ao salvar laboratorio", e);
        }
    }

    private void carregarLista(HttpServletRequest req) throws ServletException {
        ConnectionFactory cf = PageSupport.getConnectionFactory(getServletContext());
        try (Connection conn = cf.abrirConexao()) {
            req.setAttribute("laboratorios", new LaboratorioDAO(conn).listarTodos());
        } catch (SQLException e) {
            throw new ServletException("Erro ao listar laboratorios", e);
        }
    }
}
