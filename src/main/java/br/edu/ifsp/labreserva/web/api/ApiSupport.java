package br.edu.ifsp.labreserva.web.api;

import java.io.IOException;
import jakarta.servlet.http.HttpServletRequest;
import br.edu.ifsp.labreserva.service.DadosInvalidosException;
import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.google.gson.Strictness;
import br.edu.ifsp.labreserva.dto.ErroDTO;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import jakarta.servlet.http.HttpServletResponse;

public final class ApiSupport {

    private static final Gson GSON = new GsonBuilder().setStrictness(Strictness.STRICT).serializeNulls().create();

    private ApiSupport() {
    }

    public static <T> T ler(HttpServletRequest req, Class<T> tipo) throws IOException {
        try {
            JsonElement json = GSON.fromJson(req.getReader(), JsonElement.class);
            if (json == null || !json.isJsonObject()) throw new DadosInvalidosException("Informe um objeto JSON.");
            var objeto = json.getAsJsonObject();
            for (var campo : tipo.getRecordComponents()) {
                JsonElement valor = objeto.get(campo.getName());
                if (valor == null || valor.isJsonNull()) continue;
                if (!valor.isJsonPrimitive()) throw new DadosInvalidosException("Tipo de campo invalido.");
                var primitivo = valor.getAsJsonPrimitive();
                Class<?> esperado = campo.getType();
                boolean valido = esperado == String.class ? primitivo.isString()
                        : esperado == Boolean.class ? primitivo.isBoolean() : primitivo.isNumber();
                if (!valido) throw new DadosInvalidosException("Tipo de campo invalido.");
                if (esperado == Integer.class) primitivo.getAsBigDecimal().intValueExact();
                if (esperado == Long.class) primitivo.getAsBigDecimal().longValueExact();
            }
            return GSON.fromJson(objeto, tipo);
        } catch (ArithmeticException | NumberFormatException | JsonParseException e) {
            throw new DadosInvalidosException("Corpo JSON invalido.");
        }
    }

    public static long id(HttpServletRequest req) {
        try {
            long id = Long.parseLong((String) req.getAttribute("pathId"));
            if (id > 0) return id;
        } catch (NumberFormatException e) {
            throw new DadosInvalidosException("Identificador invalido.");
        }
        throw new DadosInvalidosException("Identificador invalido.");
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
