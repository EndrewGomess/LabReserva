package br.edu.ifsp.labreserva.model;

import br.edu.ifsp.labreserva.model.enums.Perfil;
import java.io.Serializable;

public class UsuarioSessao implements Serializable {

    private static final long serialVersionUID = 1L;

    private final Long id;
    private final String nome;
    private final Perfil perfil;

    public UsuarioSessao(Long id, String nome, Perfil perfil) {
        this.id = id;
        this.nome = nome;
        this.perfil = perfil;
    }

    public Long getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public Perfil getPerfil() {
        return perfil;
    }
}
