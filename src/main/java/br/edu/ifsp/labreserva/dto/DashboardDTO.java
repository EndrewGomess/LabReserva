package br.edu.ifsp.labreserva.dto;

import java.util.Map;

public record DashboardDTO(int totalLabs, long labsAtivos, Map<String, Double> ocupacaoSemanal,
        Map<String, Integer> reservasPorStatus, Map<String, Integer> laboratoriosMaisUsados,
        Integer horaMaiorProcura, int usuariosOnline) {}
