package br.edu.ifsp.labreserva.service;

public class AutenticacaoException extends RegraNegocioException {
    private static final long serialVersionUID = 1L;

    public AutenticacaoException(String mensagem) {
        super(401, mensagem);
    }
}
