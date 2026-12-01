package br.edu.ifsp.labreserva.service;

import br.edu.ifsp.labreserva.model.UsuarioSessao;
import java.util.Map;

public interface DashboardService {
    record Resumo(int totalLabs, long labsAtivos, Map<String, Integer> reservasPorStatus, int usuariosOnline) {}

    Resumo consultar(int usuariosOnline, UsuarioSessao ator);
}
