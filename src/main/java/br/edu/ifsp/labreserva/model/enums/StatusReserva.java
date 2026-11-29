package br.edu.ifsp.labreserva.model.enums;

public enum StatusReserva {
    PENDENTE,
    CONFIRMADA,
    RECUSADA,
    CANCELADA;

    public boolean isAtiva() {
        return this == PENDENTE || this == CONFIRMADA;
    }
}
