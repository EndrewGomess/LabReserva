package br.edu.ifsp.labreserva.filter;

import java.io.IOException;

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
 * F02: protege paginas e API sem criar sessao.
 * Login, recursos estaticos e API publica ficam liberados.
 */
public class FiltroAutenticacao implements Filter {

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;

        String caminho = extrairCaminho(req);
        if (ehRotaPublica(caminho)) {
            chain.doFilter(request, response);
            return;
        }

        if (PageSupport.getUsuarioLogado(req) == null) {
            if (caminho.startsWith("/api/") || "/api".equals(caminho)) {
                ApiSupport.escreverErro(resp, HttpServletResponse.SC_UNAUTHORIZED, "Autenticacao necessaria.");
            } else {
                resp.sendRedirect(req.getContextPath() + "/login");
            }
            return;
        }

        chain.doFilter(request, response);
    }

    private boolean ehRotaPublica(String caminho) {
        return "/login".equals(caminho)
                || "/logout".equals(caminho)
                || caminho.startsWith("/css/")
                || "/api/auth/login".equals(caminho)
                || caminho.startsWith("/api/publico/");
    }

    private String extrairCaminho(HttpServletRequest req) {
        String ctx = req.getContextPath();
        String uri = req.getRequestURI();
        return uri.startsWith(ctx) ? uri.substring(ctx.length()) : uri;
    }
}
