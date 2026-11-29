package br.edu.ifsp.labreserva.service;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Optional;

import org.mindrot.jbcrypt.BCrypt;

import br.edu.ifsp.labreserva.dao.ConnectionFactory;
import br.edu.ifsp.labreserva.dao.DAOException;
import br.edu.ifsp.labreserva.dao.UsuarioDAO;
import br.edu.ifsp.labreserva.model.Usuario;
import br.edu.ifsp.labreserva.model.UsuarioSessao;

/**
 * S01: autenticacao por e-mail e senha com hash BCrypt e mensagem unica de erro.
 */
public class AuthService {

    public static final String MSG_CREDENCIAIS_INVALIDAS = "E-mail ou senha invalidos.";

    private final ConnectionFactory connectionFactory;

    public AuthService(ConnectionFactory connectionFactory) {
        this.connectionFactory = connectionFactory;
    }

    public UsuarioSessao autenticar(String email, String senha) {
        if (email == null || email.isBlank() || senha == null || senha.isEmpty()) {
            throw new RegraNegocioException(401, MSG_CREDENCIAIS_INVALIDAS);
        }

        try (Connection conn = connectionFactory.abrirConexao()) {
            Optional<Usuario> opt = new UsuarioDAO(conn).buscarPorEmail(email.trim());
            if (opt.isEmpty()) {
                throw new RegraNegocioException(401, MSG_CREDENCIAIS_INVALIDAS);
            }
            Usuario u = opt.get();
            if (!BCrypt.checkpw(senha, u.getSenhaHash())) {
                throw new RegraNegocioException(401, MSG_CREDENCIAIS_INVALIDAS);
            }
            return new UsuarioSessao(u.getId(), u.getNome(), u.getPerfil());
        } catch (SQLException e) {
            throw new DAOException("Erro ao autenticar usuario", e);
        }
    }
}
