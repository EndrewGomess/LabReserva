package br.edu.ifsp.labreserva.dto;

public record ReservaDTO(long id, long laboratorioId, long usuarioId, String data, int horaInicio, int horaFim, int participantes, String finalidade, String status, String grupoRecorrencia) {}
