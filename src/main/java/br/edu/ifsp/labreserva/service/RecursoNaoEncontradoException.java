package br.edu.ifsp.labreserva.service;

public class RecursoNaoEncontradoException extends RegraNegocioException {
    private static final long serialVersionUID = 1L;

    public RecursoNaoEncontradoException(String mensagem) {
        super(404, mensagem);
    }
}
