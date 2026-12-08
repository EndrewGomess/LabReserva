package br.edu.ifsp.labreserva.listener;

import br.edu.ifsp.labreserva.model.UsuarioSessao;
import br.edu.ifsp.labreserva.web.page.PageSupport;
import jakarta.servlet.http.HttpSessionAttributeListener;
import jakarta.servlet.http.HttpSessionBindingEvent;
import java.util.HashMap;
import java.util.Map;

public class SessaoListener implements HttpSessionAttributeListener {
    private static final Map<Long, Integer> sessoesPorUsuario = new HashMap<>();

    public void attributeAdded(HttpSessionBindingEvent evento) {
        if (PageSupport.ATRIBUTO_USUARIO_SESSAO.equals(evento.getName())) atualizar(null, evento.getValue());
    }

    public void attributeRemoved(HttpSessionBindingEvent evento) {
        if (PageSupport.ATRIBUTO_USUARIO_SESSAO.equals(evento.getName())) atualizar(evento.getValue(), null);
    }

    public void attributeReplaced(HttpSessionBindingEvent evento) {
        if (PageSupport.ATRIBUTO_USUARIO_SESSAO.equals(evento.getName())) {
            atualizar(evento.getValue(), evento.getSession().getAttribute(evento.getName()));
        }
    }

    private static synchronized void atualizar(Object antigo, Object novo) {
        if (antigo instanceof UsuarioSessao u) {
            sessoesPorUsuario.computeIfPresent(u.getId(), (id, n) -> n == 1 ? null : n - 1);
        }
        if (novo instanceof UsuarioSessao u) sessoesPorUsuario.merge(u.getId(), 1, Integer::sum);
    }

    public static synchronized int usuariosOnline() {
        return sessoesPorUsuario.size();
    }
}
