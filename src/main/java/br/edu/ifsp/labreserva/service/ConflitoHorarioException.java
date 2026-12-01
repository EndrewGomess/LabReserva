package br.edu.ifsp.labreserva.service;

import java.util.List;

public class ConflitoHorarioException extends RegraNegocioException {
    private static final long serialVersionUID = 1L;

    public ConflitoHorarioException(String mensagem) {
        super(409, mensagem);
    }

    public ConflitoHorarioException(String mensagem, List<String> detalhes) {
        super(409, mensagem, detalhes);
    }
}
