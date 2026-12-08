package br.edu.ifsp.labreserva.dto;

import br.edu.ifsp.labreserva.model.*;
import java.time.LocalDate;
import br.edu.ifsp.labreserva.service.DadosInvalidosException;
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
    public static ReservaDTO reserva(Reserva r) {
        return new ReservaDTO(r.getId(), r.getLaboratorioId(), r.getUsuarioId(), r.getData().toString(),
                r.getHoraInicio(), r.getHoraFim(), r.getParticipantes(), r.getFinalidade(),
                r.getStatus().name(), r.getGrupoRecorrencia());
    }

    public static Reserva reserva(ReservaEntrada e) {
        if (e.data() == null || e.horaInicio() == null || e.horaFim() == null || e.participantes() == null) {
            throw new DadosInvalidosException("Informe data, horario e participantes.");
        }
        Reserva r = new Reserva();
        try {
            r.setData(LocalDate.parse(e.data()));
        } catch (java.time.format.DateTimeParseException ex) {
            throw new DadosInvalidosException("Data invalida.");
        }
        r.setLaboratorioId(e.laboratorioId());
        r.setHoraInicio(e.horaInicio());
        r.setHoraFim(e.horaFim());
        r.setParticipantes(e.participantes());
        r.setFinalidade(e.finalidade());
        return r;
    }

    public static Laboratorio laboratorio(Long id, LaboratorioEntrada e) {
        if (e.capacidade() == null || e.ativo() == null) throw new DadosInvalidosException("Informe capacidade e ativo.");
        return new Laboratorio(id, e.codigo(), e.nome(), e.capacidade(), e.recursos(), e.ativo());
    }
}
