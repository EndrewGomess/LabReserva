package br.edu.ifsp.labreserva.model;

import java.io.Serializable;

import br.edu.ifsp.labreserva.model.enums.Perfil;

/**
 * S03: objeto enxuto mantido na sessao HTTP contendo apenas id, nome e perfil (nunca a senha).
 */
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

    public Usuario paraUsuarioDominio() {
        return new Usuario(id, nome, null, null, perfil);
    }
}
