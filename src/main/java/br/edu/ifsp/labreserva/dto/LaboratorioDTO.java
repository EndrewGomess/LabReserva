package br.edu.ifsp.labreserva.dto;

public record LaboratorioDTO(long id, String codigo, String nome, int capacidade, String recursos, boolean ativo) {}
