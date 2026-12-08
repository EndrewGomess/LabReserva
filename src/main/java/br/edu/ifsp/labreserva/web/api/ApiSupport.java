package br.edu.ifsp.labreserva.web.api;

import java.io.IOException;
import br.edu.ifsp.labreserva.dto.ErroDTO;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import jakarta.servlet.http.HttpServletResponse;

public final class ApiSupport {

    private static final Gson GSON = new GsonBuilder().serializeNulls().create();

    private ApiSupport() {
    }

    public static void escreverJson(HttpServletResponse resp, int status, Object corpo) throws IOException {
        resp.setStatus(status);
        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");
        resp.getWriter().write(GSON.toJson(corpo));
    }

    public static void escreverErro(HttpServletResponse resp, int status, String mensagem) throws IOException {
        escreverJson(resp, status, new ErroDTO(mensagem != null ? mensagem : "Erro na requisicao."));
    }
}
