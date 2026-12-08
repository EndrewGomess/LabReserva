package br.edu.ifsp.labreserva.service;

import br.edu.ifsp.labreserva.model.Reserva;
import br.edu.ifsp.labreserva.model.UsuarioSessao;
import java.time.LocalDate;
import java.util.List;

public interface ReservaService {

    List<Reserva> buscarAgendaSemana(long laboratorioId, LocalDate segundaFeira);

    List<Reserva> listarDoUsuario(UsuarioSessao ator);

    List<Reserva> consultar(UsuarioSessao ator, String status, String laboratorio);

    List<Reserva> listarPendentes(UsuarioSessao ator);

    Reserva criarReserva(Reserva reserva, UsuarioSessao usuario);

    List<Reserva> criarReservaRecorrente(Reserva base, int semanas, UsuarioSessao usuario);

    void aprovarReserva(long reservaId, UsuarioSessao admin);

    void recusarReserva(long reservaId, UsuarioSessao admin);

    void cancelarReserva(long reservaId, UsuarioSessao ator);
}
