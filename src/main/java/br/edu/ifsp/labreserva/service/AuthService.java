package br.edu.ifsp.labreserva.service;

import br.edu.ifsp.labreserva.model.UsuarioSessao;

public interface AuthService {
    String MSG_CREDENCIAIS_INVALIDAS = "E-mail ou senha invalidos.";

    UsuarioSessao autenticar(String email, String senha);
}
