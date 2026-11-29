package br.edu.ifsp.labreserva.web.page;

import java.io.IOException;
import java.util.List;

import br.edu.ifsp.labreserva.dao.ConnectionFactory;
import br.edu.ifsp.labreserva.model.UsuarioSessao;
import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/**
 * Utilitario simples para os Page Controllers (PRG, flash messages e acesso a sessao).
 */
public final class PageSupport {

    public static final String ATRIBUTO_USUARIO_SESSAO = "usuarioLogado";
    public static final String ATRIBUTO_CF = "connectionFactory";
    public static final String FLASH_SUCESSO = "flashSucesso";
    public static final String FLASH_ERRO = "flashErro";

    private PageSupport() {
    }

    public static ConnectionFactory getConnectionFactory(ServletContext ctx) {
        Object attr = ctx.getAttribute(ATRIBUTO_CF);
        if (attr instanceof ConnectionFactory cf) {
            return cf;
        }
        ConnectionFactory cf = ConnectionFactory.aPartirDaConfiguracao();
        ctx.setAttribute(ATRIBUTO_CF, cf);
        return cf;
    }

    public static UsuarioSessao getUsuarioLogado(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        if (session == null) {
            return null;
        }
        Object obj = session.getAttribute(ATRIBUTO_USUARIO_SESSAO);
        return obj instanceof UsuarioSessao u ? u : null;
    }

    public static void forward(HttpServletRequest req, HttpServletResponse resp, String jsp)
            throws ServletException, IOException {
        moverFlashParaRequest(req);
        req.getRequestDispatcher("/WEB-INF/jsp/" + jsp).forward(req, resp);
    }

    public static void redirectComSucesso(HttpServletRequest req, HttpServletResponse resp,
                                          String caminhoRelativo, String mensagem) throws IOException {
        req.getSession(true).setAttribute(FLASH_SUCESSO, mensagem);
        resp.sendRedirect(req.getContextPath() + caminhoRelativo);
    }

    public static void redirectComErro(HttpServletRequest req, HttpServletResponse resp,
                                       String caminhoRelativo, String mensagem) throws IOException {
        req.getSession(true).setAttribute(FLASH_ERRO, mensagem);
        resp.sendRedirect(req.getContextPath() + caminhoRelativo);
    }

    public static void forwardComErros(HttpServletRequest req, HttpServletResponse resp,
                                       String jsp, List<String> erros) throws ServletException, IOException {
        req.setAttribute("erros", erros);
        forward(req, resp, jsp);
    }

    public static void moverFlashParaRequest(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        if (session == null) {
            return;
        }
        Object sucesso = session.getAttribute(FLASH_SUCESSO);
        if (sucesso != null) {
            req.setAttribute(FLASH_SUCESSO, sucesso);
            session.removeAttribute(FLASH_SUCESSO);
        }
        Object erro = session.getAttribute(FLASH_ERRO);
        if (erro != null) {
            req.setAttribute(FLASH_ERRO, erro);
            session.removeAttribute(FLASH_ERRO);
        }
    }

    public static Integer parseIntSeguro(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        try {
            return Integer.valueOf(valor.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public static Long parseLongSeguro(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        try {
            return Long.valueOf(valor.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
