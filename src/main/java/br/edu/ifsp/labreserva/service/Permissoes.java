package br.edu.ifsp.labreserva.service;

import br.edu.ifsp.labreserva.model.UsuarioSessao;

final class Permissoes {
    private Permissoes() {}

    static void exigirUsuario(UsuarioSessao ator) {
        if (ator == null || ator.getId() == null || ator.getPerfil() == null) {
            throw new AutenticacaoException("Autenticacao necessaria.");
        }
    }

    static void exigirAdmin(UsuarioSessao ator) {
        exigirUsuario(ator);
        if (!ator.getPerfil().isAdmin()) {
            throw new AcessoNegadoException("Operacao restrita ao administrador.");
        }
    }
}
