package br.edu.ifsp.labreserva.dto;

public record ReservaEntrada(Long laboratorioId, String data, Integer horaInicio, Integer horaFim, Integer participantes, String finalidade, Integer semanas) {}
