package br.edu.ifsp.labreserva.service;

import br.edu.ifsp.labreserva.dao.ConnectionFactory;
import br.edu.ifsp.labreserva.dao.DAOException;
import br.edu.ifsp.labreserva.dao.UsuarioDAO;
import br.edu.ifsp.labreserva.model.Usuario;
import br.edu.ifsp.labreserva.model.UsuarioSessao;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Optional;
import org.mindrot.jbcrypt.BCrypt;

public class AuthServiceImpl implements AuthService {

    private final ConnectionFactory connectionFactory;

    public AuthServiceImpl(ConnectionFactory connectionFactory) {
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
