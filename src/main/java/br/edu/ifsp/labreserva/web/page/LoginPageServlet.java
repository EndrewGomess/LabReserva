package br.edu.ifsp.labreserva.web.page;

import java.io.IOException;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

import org.mindrot.jbcrypt.BCrypt;

import br.edu.ifsp.labreserva.dao.ConnectionFactory;
import br.edu.ifsp.labreserva.dao.UsuarioDAO;
import br.edu.ifsp.labreserva.model.Usuario;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

public class LoginPageServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        if (PageSupport.getUsuarioLogado(req) != null) {
            resp.sendRedirect(req.getContextPath() + "/agenda");
            return;
        }
        PageSupport.forward(req, resp, "login.jsp");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        String email = req.getParameter("email") == null ? "" : req.getParameter("email").trim();
        String senha = req.getParameter("senha") == null ? "" : req.getParameter("senha");

        req.setAttribute("formEmail", email);

        if (email.isEmpty() || senha.isEmpty()) {
            PageSupport.forwardComErros(req, resp, "login.jsp", List.of("Informe e-mail e senha."));
            return;
        }

        ConnectionFactory cf = PageSupport.getConnectionFactory(getServletContext());
        try (Connection conn = cf.abrirConexao()) {
            Optional<Usuario> opt = new UsuarioDAO(conn).buscarPorEmail(email);
            if (opt.isEmpty() || !BCrypt.checkpw(senha, opt.get().getSenhaHash())) {
                PageSupport.forwardComErros(req, resp, "login.jsp", List.of("E-mail ou senha invalidos."));
                return;
            }
            Usuario encontrado = opt.get();
            Usuario sessaoUser = new Usuario(encontrado.getId(), encontrado.getNome(),
                    encontrado.getEmail(), null, encontrado.getPerfil());
            HttpSession session = req.getSession(true);
            session.setAttribute(PageSupport.ATRIBUTO_USUARIO_SESSAO, sessaoUser);
            PageSupport.redirectComSucesso(req, resp, "/agenda", "Bem-vindo, " + encontrado.getNome() + "!");
        } catch (SQLException e) {
            throw new ServletException("Erro ao autenticar usuario", e);
        }
    }
}
