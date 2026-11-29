package br.edu.ifsp.labreserva.service;

import java.util.Collections;
import java.util.List;

public class RegraNegocioException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final int statusHttp;
    private final List<String> detalhes;

    public RegraNegocioException(int statusHttp, String message) {
        this(statusHttp, message, Collections.singletonList(message));
    }

    public RegraNegocioException(int statusHttp, String message, List<String> detalhes) {
        super(message);
        this.statusHttp = statusHttp;
        this.detalhes = detalhes == null ? Collections.emptyList() : List.copyOf(detalhes);
    }

    public int getStatusHttp() {
        return statusHttp;
    }

    public List<String> getDetalhes() {
        return detalhes;
    }
}
