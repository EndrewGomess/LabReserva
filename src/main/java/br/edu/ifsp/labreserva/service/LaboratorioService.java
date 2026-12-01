package br.edu.ifsp.labreserva.service;

import br.edu.ifsp.labreserva.model.Laboratorio;
import br.edu.ifsp.labreserva.model.UsuarioSessao;
import java.util.List;

public interface LaboratorioService {
    List<Laboratorio> listarAtivos(UsuarioSessao ator);
    List<Laboratorio> listarTodos(UsuarioSessao ator);
    Laboratorio buscarPorCodigo(String codigo);
    Laboratorio buscarPorId(long id, UsuarioSessao ator);
    Laboratorio salvar(Laboratorio lab, UsuarioSessao ator);
    void alterarAtivo(long id, boolean ativo, UsuarioSessao ator);
}
