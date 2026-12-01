package br.edu.ifsp.labreserva.service;

import br.edu.ifsp.labreserva.model.Laboratorio;
import java.util.List;

public interface LaboratorioService {
    List<Laboratorio> listarAtivos();
    List<Laboratorio> listarTodos();
    Laboratorio buscarPorCodigo(String codigo);
    Laboratorio buscarPorId(long id);
    Laboratorio salvar(Laboratorio lab);
    void alterarAtivo(long id, boolean ativo);
}
