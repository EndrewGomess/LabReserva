package br.edu.ifsp.labreserva.web.page;

import java.io.IOException;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;

import br.edu.ifsp.labreserva.dao.ConnectionFactory;
import br.edu.ifsp.labreserva.model.UsuarioSessao;
import br.edu.ifsp.labreserva.service.AuthService;
import br.edu.ifsp.labreserva.service.RegraNegocioException;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/**
 * S01, S02, S03, S04: login com AuthService, rotacao de JSESSIONID e cookie HttpOnly lembrarEmail.
 */
public class LoginPageServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private static final String COOKIE_LEMBRAR_EMAIL = "lembrarEmail";
    private static final int TRINTA_DIAS_SEGUNDOS = 30 * 24 * 60 * 60;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        if (PageSupport.getUsuarioLogado(req) != null) {
            resp.sendRedirect(req.getContextPath() + "/agenda");
            return;
        }

        String emailCookie = lerCookie(req, COOKIE_LEMBRAR_EMAIL);
        if (emailCookie != null && !emailCookie.isBlank()) {
            req.setAttribute("emailLembrado", URLDecoder.decode(emailCookie, StandardCharsets.UTF_8));
        }

        PageSupport.forward(req, resp, "login.jsp");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        String email = req.getParameter("email") == null ? "" : req.getParameter("email").trim();
        String senha = req.getParameter("senha") == null ? "" : req.getParameter("senha");
        boolean lembrarEmail = "true".equalsIgnoreCase(req.getParameter("lembrarEmail"))
                || "on".equalsIgnoreCase(req.getParameter("lembrarEmail"));

        req.setAttribute("formEmail", email);
        req.setAttribute("formLembrarEmail", lembrarEmail);

        if (email.isEmpty() || senha.isEmpty()) {
            PageSupport.forwardComErros(req, resp, "login.jsp", List.of("Informe e-mail e senha."));
            return;
        }

        ConnectionFactory cf = PageSupport.getConnectionFactory(getServletContext());
        try {
            UsuarioSessao usuarioSessao = new AuthService(cf).autenticar(email, senha);

            // S02: invalida sessao anterior e rotaciona JSESSIONID apos autenticacao
            HttpSession anterior = req.getSession(false);
            if (anterior != null) {
                anterior.invalidate();
            }
            HttpSession novaSessao = req.getSession(true);
            req.changeSessionId();
            novaSessao.setAttribute(PageSupport.ATRIBUTO_USUARIO_SESSAO, usuarioSessao);

            // S04: cookie HttpOnly apenas com e-mail por 30 dias
            atualizarCookieLembrarEmail(req, resp, email, lembrarEmail);

            PageSupport.redirectComSucesso(req, resp, "/agenda", "Bem-vindo, " + usuarioSessao.getNome() + "!");
        } catch (RegraNegocioException e) {
            PageSupport.forwardComErros(req, resp, "login.jsp", List.of(e.getMessage()));
        }
    }

    private void atualizarCookieLembrarEmail(HttpServletRequest req, HttpServletResponse resp,
                                             String email, boolean lembrar) {
        String valor = lembrar ? URLEncoder.encode(email, StandardCharsets.UTF_8) : "";
        Cookie cookie = new Cookie(COOKIE_LEMBRAR_EMAIL, valor);
        cookie.setHttpOnly(true);
        cookie.setMaxAge(lembrar ? TRINTA_DIAS_SEGUNDOS : 0);
        cookie.setPath(req.getContextPath().isEmpty() ? "/" : req.getContextPath());
        resp.addCookie(cookie);
    }

    private String lerCookie(HttpServletRequest req, String nome) {
        Cookie[] cookies = req.getCookies();
        if (cookies == null) {
            return null;
        }
        for (Cookie c : cookies) {
            if (nome.equals(c.getName())) {
                return c.getValue();
            }
        }
        return null;
    }
}
