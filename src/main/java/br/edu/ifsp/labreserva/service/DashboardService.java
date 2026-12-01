package br.edu.ifsp.labreserva.service;

import java.util.Map;

public interface DashboardService {
    record Resumo(int totalLabs, long labsAtivos, Map<String, Integer> reservasPorStatus, int usuariosOnline) {}

    Resumo consultar(int usuariosOnline);
}
