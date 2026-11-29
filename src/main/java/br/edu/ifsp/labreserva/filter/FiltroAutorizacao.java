package br.edu.ifsp.labreserva.filter;

import java.io.IOException;

import br.edu.ifsp.labreserva.model.UsuarioSessao;
import br.edu.ifsp.labreserva.web.api.ApiSupport;
import br.edu.ifsp.labreserva.web.page.PageSupport;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * F03: exige perfil ADMIN nas paginas /admin/* e nas rotas administrativas da API.
 */
public class FiltroAutorizacao implements Filter {

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;

        String caminho = extrairCaminho(req);
        String metodo = req.getMethod().toUpperCase();

        if (!exigeAdmin(caminho, metodo)) {
            chain.doFilter(request, response);
            return;
        }

        UsuarioSessao usuario = PageSupport.getUsuarioLogado(req);
        if (usuario == null || !usuario.getPerfil().isAdmin()) {
            if (caminho.startsWith("/api/")) {
                ApiSupport.escreverErro(resp, HttpServletResponse.SC_FORBIDDEN,
                        "Acesso negado: operacao restrita ao administrador.");
            } else {
                resp.sendError(HttpServletResponse.SC_FORBIDDEN);
            }
            return;
        }

        chain.doFilter(request, response);
    }

    private boolean exigeAdmin(String caminho, String metodo) {
        if (caminho.startsWith("/admin/")) {
            return true;
        }
        if ("/api/dashboard".equals(caminho)) {
            return true;
        }
        if (caminho.startsWith("/api/laboratorios") && !"GET".equals(metodo)) {
            return true;
        }
        return caminho.matches("^/api/reservas/[^/]+/(aprovar|recusar)$");
    }

    private String extrairCaminho(HttpServletRequest req) {
        String ctx = req.getContextPath();
        String uri = req.getRequestURI();
        return uri.startsWith(ctx) ? uri.substring(ctx.length()) : uri;
    }
}
