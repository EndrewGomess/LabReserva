package br.edu.ifsp.labreserva.web.api;

import java.util.LinkedHashMap;
import java.util.Map;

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
        Map<String, Object> dados = new LinkedHashMap<>();
        dados.put("id", usuario.getId());
        dados.put("nome", usuario.getNome());
        dados.put("perfil", usuario.getPerfil().name());
        ApiSupport.escreverJson(resp, HttpServletResponse.SC_OK, dados);
    }
}
