package br.edu.ifsp.labreserva.dto;

import br.edu.ifsp.labreserva.model.*;
import java.time.LocalDate;
import java.util.List;

public final class DtoMapper {
    private DtoMapper() {}

    public static UsuarioDTO usuario(UsuarioSessao u) {
        return new UsuarioDTO(u.getId(), u.getNome(), u.getPerfil().name());
    }

    public static LaboratorioDTO laboratorio(Laboratorio l) {
        return new LaboratorioDTO(l.getId(), l.getCodigo(), l.getNome(), l.getCapacidade(), l.getRecursos(), l.isAtivo());
    }

    public static AgendaPublicaDTO agenda(String codigo, LocalDate segunda, List<Reserva> reservas) {
        var faixas = reservas.stream().map(r -> new AgendaPublicaDTO.Faixa(
                r.getData().toString(), r.getHoraInicio(), r.getHoraFim(), r.getStatus().name())).toList();
        return new AgendaPublicaDTO(codigo, segunda.toString(), segunda.plusDays(4).toString(), faixas);
    }
}
