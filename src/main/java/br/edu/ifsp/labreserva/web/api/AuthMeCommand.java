package br.edu.ifsp.labreserva.web.api;

import br.edu.ifsp.labreserva.dto.DtoMapper;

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
        var dados = DtoMapper.usuario(usuario);
        ApiSupport.escreverJson(resp, HttpServletResponse.SC_OK, dados);
    }
}
