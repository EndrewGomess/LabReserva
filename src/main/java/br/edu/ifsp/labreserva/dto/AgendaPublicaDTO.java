package br.edu.ifsp.labreserva.dto;

import java.util.List;

public record AgendaPublicaDTO(String laboratorio, String inicioSemana, String fimSemana, List<Faixa> faixasOcupadas) {
    public record Faixa(String data, int horaInicio, int horaFim, String status) {}
}
