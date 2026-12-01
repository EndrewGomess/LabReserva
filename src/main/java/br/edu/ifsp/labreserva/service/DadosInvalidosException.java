package br.edu.ifsp.labreserva.service;

import java.util.List;

public class DadosInvalidosException extends RegraNegocioException {
    private static final long serialVersionUID = 1L;

    public DadosInvalidosException(String mensagem) {
        super(400, mensagem);
    }

    public DadosInvalidosException(String mensagem, List<String> detalhes) {
        super(400, mensagem, detalhes);
    }
}
