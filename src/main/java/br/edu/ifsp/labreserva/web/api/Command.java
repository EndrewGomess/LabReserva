package br.edu.ifsp.labreserva.web.api;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

public interface Command {
    void executar(HttpServletRequest req, HttpServletResponse resp) throws Exception;
}
