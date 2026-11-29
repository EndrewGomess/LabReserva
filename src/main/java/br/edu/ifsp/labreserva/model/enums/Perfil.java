package br.edu.ifsp.labreserva.model.enums;

public enum Perfil {
    ALUNO,
    PROFESSOR,
    ADMIN;

    public boolean podeSolicitarRecorrente() {
        return this == PROFESSOR || this == ADMIN;
    }

    public boolean isAdmin() {
        return this == ADMIN;
    }
}
