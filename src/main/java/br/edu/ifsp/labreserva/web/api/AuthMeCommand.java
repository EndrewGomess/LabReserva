package br.edu.ifsp.labreserva.web.api;

import br.edu.ifsp.labreserva.dto.UsuarioDTO;

import br.edu.ifsp.labreserva.model.UsuarioSessao;
import br.edu.ifsp.labreserva.web.page.PageSupport;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

public class AuthMeCommand implements Command {

    @Override
    public void executar(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        UsuarioSessao usuario = PageSupport.getUsuarioLogado(req);
        if (usuario == null) {
            ApiSupport.escreverErro(resp, HttpServletResponse.SC_UNAUTHORIZED, "Autenticacao necessaria.");
            return;
        }
        var dados = new UsuarioDTO(usuario.getId(), usuario.getNome(), usuario.getPerfil().name());
        ApiSupport.escreverJson(resp, HttpServletResponse.SC_OK, dados);
    }
}
