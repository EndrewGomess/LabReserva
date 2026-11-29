package br.edu.ifsp.labreserva.filter;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import br.edu.ifsp.labreserva.model.UsuarioSessao;
import br.edu.ifsp.labreserva.web.page.PageSupport;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * F04: registra data/hora, usuario (ou anonimo), metodo, URI, status e duracao em ms.
 */
public class FiltroAuditoria implements Filter {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;

        long inicio = System.currentTimeMillis();
        UsuarioSessao usuarioAntes = PageSupport.getUsuarioLogado(req);

        try {
            chain.doFilter(request, response);
        } finally {
            long duracaoMs = System.currentTimeMillis() - inicio;
            UsuarioSessao usuarioDepois = usuarioAntes != null ? usuarioAntes : PageSupport.getUsuarioLogado(req);
            String nomeUsuario = usuarioDepois != null ? usuarioDepois.getNome() : "anonimo";
            System.out.printf("[%s] usuario=%s metodo=%s uri=%s status=%d duracao=%dms%n",
                    LocalDateTime.now().format(FMT),
                    nomeUsuario,
                    req.getMethod(),
                    req.getRequestURI(),
                    resp.getStatus(),
                    duracaoMs);
        }
    }
}
