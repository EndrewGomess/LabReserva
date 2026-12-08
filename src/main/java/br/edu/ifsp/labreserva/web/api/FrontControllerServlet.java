package br.edu.ifsp.labreserva.web.api;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import br.edu.ifsp.labreserva.service.RegraNegocioException;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;


public class FrontControllerServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private final List<Rota> rotas = new ArrayList<>();

    @Override
    public void init() throws ServletException {
        registrar("POST", "/auth/login", OperacoesApi::login);
        registrar("POST", "/auth/logout", OperacoesApi::logout);
        registrar("POST", "/laboratorios", OperacoesApi::salvarLaboratorio);
        registrar("PUT", "/laboratorios/{id}", OperacoesApi::salvarLaboratorio);
        registrar("GET", "/reservas", OperacoesApi::listar);
        registrar("POST", "/reservas", OperacoesApi::criar);
        registrar("POST", "/reservas/recorrentes", OperacoesApi::recorrentes);
        registrar("DELETE", "/reservas/{id}", OperacoesApi::cancelar);
        registrar("PATCH", "/reservas/{id}/aprovar", OperacoesApi::aprovar);
        registrar("PATCH", "/reservas/{id}/recusar", OperacoesApi::recusar);
        registrar("GET", "/dashboard", new DashboardCommand());
        registrar("GET", "/auth/me", new AuthMeCommand());
        registrar("GET", "/laboratorios", new ListarLaboratoriosCommand());
        registrar("GET", "/publico/agenda", new AgendaPublicaCommand());
    }

    protected final void registrar(String metodo, String padrao, Command command) {
        String regex = "^" + padrao.replaceAll("\\{[^/]+\\}", "([^/]+)") + "$";
        rotas.add(new Rota(metodo.toUpperCase(), Pattern.compile(regex), command));
    }

    @Override
    protected void service(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        String metodo = req.getMethod().toUpperCase();
        String caminho = normalizarCaminho(req.getPathInfo());

        try {
            for (Rota rota : rotas) {
                if (!rota.metodo.equals(metodo)) {
                    continue;
                }
                Matcher matcher = rota.regex.matcher(caminho);
                if (matcher.matches()) {
                    if (matcher.groupCount() >= 1) {
                        req.setAttribute("pathId", matcher.group(1));
                    }
                    rota.command.executar(req, resp);
                    return;
                }
            }
            ApiSupport.escreverErro(resp, HttpServletResponse.SC_NOT_FOUND, "Endpoint nao encontrado.");
        } catch (RegraNegocioException e) {
            ApiSupport.escreverErro(resp, e.getStatusHttp(), e.getMessage());
        } catch (IllegalArgumentException e) {
            ApiSupport.escreverErro(resp, HttpServletResponse.SC_BAD_REQUEST, e.getMessage());
        } catch (Exception e) {
            ApiSupport.escreverErro(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Erro interno no servidor.");
        }
    }

    private String normalizarCaminho(String pathInfo) {
        if (pathInfo == null || pathInfo.isBlank()) {
            return "/";
        }
        if (pathInfo.length() > 1 && pathInfo.endsWith("/")) {
            return pathInfo.substring(0, pathInfo.length() - 1);
        }
        return pathInfo;
    }

    private record Rota(String metodo, Pattern regex, Command command) {
    }
}
