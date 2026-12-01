package br.edu.ifsp.labreserva.service;

import br.edu.ifsp.labreserva.model.Reserva;
import br.edu.ifsp.labreserva.model.Usuario;
import java.time.LocalDate;
import java.util.List;

public interface ReservaService {

    List<Reserva> buscarAgendaSemana(long laboratorioId, LocalDate segundaFeira);

    List<Reserva> listarDoUsuario(long usuarioId);

    List<Reserva> listarPendentes();

    Reserva criarReserva(Reserva reserva, Usuario usuario);

    List<Reserva> criarReservaRecorrente(Reserva base, int semanas, Usuario usuario);

    void aprovarReserva(long reservaId, Usuario admin);

    void recusarReserva(long reservaId, Usuario admin);

    void cancelarReserva(long reservaId, Usuario ator);
}
