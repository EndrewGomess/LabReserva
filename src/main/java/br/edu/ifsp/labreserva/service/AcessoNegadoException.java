package br.edu.ifsp.labreserva.service;

public class AcessoNegadoException extends RegraNegocioException {
    private static final long serialVersionUID = 1L;

    public AcessoNegadoException(String mensagem) {
        super(403, mensagem);
    }
}
