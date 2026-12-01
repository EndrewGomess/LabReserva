package br.edu.ifsp.labreserva.service;

import br.edu.ifsp.labreserva.dao.ConnectionFactory;
import br.edu.ifsp.labreserva.dao.DAOException;
import br.edu.ifsp.labreserva.dao.LaboratorioDAO;
import br.edu.ifsp.labreserva.dao.ReservaDAO;
import br.edu.ifsp.labreserva.dao.UsuarioDAO;
import br.edu.ifsp.labreserva.model.Laboratorio;
import br.edu.ifsp.labreserva.model.Reserva;
import br.edu.ifsp.labreserva.model.UsuarioSessao;
import br.edu.ifsp.labreserva.model.enums.Perfil;
import br.edu.ifsp.labreserva.model.enums.StatusReserva;
import br.edu.ifsp.labreserva.validator.ReservaValidator;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class ReservaServiceImpl implements ReservaService {

    private static final DateTimeFormatter FMT_DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final ConnectionFactory connectionFactory;

    public ReservaServiceImpl(ConnectionFactory connectionFactory) {
        this.connectionFactory = connectionFactory;
    }

    public List<Reserva> buscarAgendaSemana(long laboratorioId, LocalDate segundaFeira) {
        LocalDate sexta = segundaFeira.plusDays(4);
        try (Connection conn = connectionFactory.abrirConexao()) {
            return new ReservaDAO(conn).buscarAgendaLabPeriodo(laboratorioId, segundaFeira, sexta);
        } catch (SQLException e) {
            throw new DAOException("Erro ao buscar agenda semanal", e);
        }
    }

    public List<Reserva> listarDoUsuario(UsuarioSessao ator) {
        Permissoes.exigirUsuario(ator);
        try (Connection conn = connectionFactory.abrirConexao()) {
            return new ReservaDAO(conn).listarPorUsuario(ator.getId());
        } catch (SQLException e) {
            throw new DAOException("Erro ao listar reservas do usuario", e);
        }
    }

    public List<Reserva> listarPendentes(UsuarioSessao ator) {
        Permissoes.exigirAdmin(ator);
        try (Connection conn = connectionFactory.abrirConexao()) {
            return new ReservaDAO(conn).listarPendentes();
        } catch (SQLException e) {
            throw new DAOException("Erro ao listar reservas pendentes", e);
        }
    }

    public Reserva criarReserva(Reserva reserva, UsuarioSessao usuario) {
        Permissoes.exigirUsuario(usuario);
        validarCamposComuns(reserva, usuario);
        LocalDate hoje = LocalDate.now();
        validarData(reserva.getData(), hoje, true);

        try (Connection conn = connectionFactory.abrirConexao()) {
            conn.setAutoCommit(false);
            try {
                LaboratorioDAO labDao = new LaboratorioDAO(conn);
                ReservaDAO reservaDao = new ReservaDAO(conn);

                if (usuario.getPerfil() == Perfil.ALUNO && !new UsuarioDAO(conn).travar(usuario.getId())) {
                    throw new RegraNegocioException(404, "Usuario nao encontrado.");
                }
                Laboratorio lab = labDao.travarParaAtualizacao(reserva.getLaboratorioId())
                        .orElseThrow(() -> new RegraNegocioException(404, "Laboratorio nao encontrado."));
                validarLaboratorioECapacidade(lab, reserva.getParticipantes());

                if (usuario.getPerfil() == Perfil.ALUNO) {
                    int futuras = reservaDao.contarFuturasAtivasDoUsuario(usuario.getId(), java.time.LocalDateTime.now());
                    if (futuras >= 2) {
                        throw new RegraNegocioException(422, "Aluno pode ter no maximo 2 reservas futuras ativas.");
                    }
                }

                List<Reserva> conflitos = reservaDao.buscarSobrepostas(
                        lab.getId(), reserva.getData(), reserva.getHoraInicio(), reserva.getHoraFim());
                if (!conflitos.isEmpty()) {
                    throw new RegraNegocioException(409,
                            "Horario indisponivel em " + reserva.getData().format(FMT_DATA) + ".");
                }

                reserva.setUsuarioId(usuario.getId());
                reserva.setGrupoRecorrencia(null);
                reserva.setStatus(usuario.getPerfil() == Perfil.ALUNO
                        ? StatusReserva.PENDENTE
                        : StatusReserva.CONFIRMADA);

                reservaDao.inserir(reserva);
                conn.commit();
                return reserva;
            } catch (RuntimeException e) {
                rollbackSilencioso(conn);
                throw e;
            }
        } catch (SQLException e) {
            throw new DAOException("Erro na transacao ao criar reserva", e);
        }
    }

    public List<Reserva> criarReservaRecorrente(Reserva base, int semanas, UsuarioSessao usuario) {
        Permissoes.exigirUsuario(usuario);
        if (!usuario.getPerfil().podeSolicitarRecorrente()) {
            throw new RegraNegocioException(403, "Apenas professores e administradores podem criar reservas recorrentes.");
        }
        if (!ReservaValidator.semanasValidas(semanas)) {
            throw new RegraNegocioException(422, "A recorrencia deve ter entre 2 e 8 semanas.");
        }
        validarCamposComuns(base, usuario);
        LocalDate hoje = LocalDate.now();

        try (Connection conn = connectionFactory.abrirConexao()) {
            conn.setAutoCommit(false);
            try {
                LaboratorioDAO labDao = new LaboratorioDAO(conn);
                ReservaDAO reservaDao = new ReservaDAO(conn);

                Laboratorio lab = labDao.travarParaAtualizacao(base.getLaboratorioId())
                        .orElseThrow(() -> new RegraNegocioException(404, "Laboratorio nao encontrado."));

                List<String> falhas = new ArrayList<>();
                List<LocalDate> datas = new ArrayList<>();
                boolean houveConflito = false;

                for (int i = 0; i < semanas; i++) {
                    LocalDate dataSemana = base.getData().plusWeeks(i);
                    datas.add(dataSemana);
                    try {
                        validarData(dataSemana, hoje, i == 0);
                        validarLaboratorioECapacidade(lab, base.getParticipantes());
                    } catch (RegraNegocioException e) {
                        falhas.add(dataSemana.format(FMT_DATA) + ": " + e.getMessage());
                        continue;
                    }
                    List<Reserva> conflitos = reservaDao.buscarSobrepostas(
                            lab.getId(), dataSemana, base.getHoraInicio(), base.getHoraFim());
                    if (!conflitos.isEmpty()) {
                        houveConflito = true;
                        falhas.add(dataSemana.format(FMT_DATA) + " (conflito de horario)");
                    }
                }

                if (!falhas.isEmpty()) {
                    String msg = "Recorrencia nao gravada. Datas que falharam: " + String.join(", ", falhas);
                    throw new RegraNegocioException(houveConflito ? 409 : 422, msg, falhas);
                }

                String grupo = "REC-" + UUID.randomUUID();
                List<Reserva> criadas = new ArrayList<>();
                for (LocalDate dataSemana : datas) {
                    Reserva ocorrencia = new Reserva();
                    ocorrencia.setLaboratorioId(lab.getId());
                    ocorrencia.setUsuarioId(usuario.getId());
                    ocorrencia.setData(dataSemana);
                    ocorrencia.setHoraInicio(base.getHoraInicio());
                    ocorrencia.setHoraFim(base.getHoraFim());
                    ocorrencia.setParticipantes(base.getParticipantes());
                    ocorrencia.setFinalidade(base.getFinalidade());
                    ocorrencia.setStatus(StatusReserva.CONFIRMADA);
                    ocorrencia.setGrupoRecorrencia(grupo);
                    reservaDao.inserir(ocorrencia);
                    criadas.add(ocorrencia);
                }

                conn.commit();
                return criadas;
            } catch (RuntimeException e) {
                rollbackSilencioso(conn);
                throw e;
            }
        } catch (SQLException e) {
            throw new DAOException("Erro na transacao de reserva recorrente", e);
        }
    }

    public void aprovarReserva(long reservaId, UsuarioSessao admin) {
        Permissoes.exigirAdmin(admin);
        try (Connection conn = connectionFactory.abrirConexao()) {
            conn.setAutoCommit(false);
            try {
                ReservaDAO reservaDao = new ReservaDAO(conn);
                LaboratorioDAO labDao = new LaboratorioDAO(conn);

                Reserva reserva = reservaDao.buscarPorIdParaAtualizacao(reservaId)
                        .orElseThrow(() -> new RegraNegocioException(404, "Reserva nao encontrada."));
                labDao.travarParaAtualizacao(reserva.getLaboratorioId());

                if (reserva.getStatus() != StatusReserva.PENDENTE) {
                    throw new RegraNegocioException(422, "Somente reservas pendentes podem ser aprovadas.");
                }

                List<Reserva> conflitos = reservaDao.buscarConfirmadasSobrepostas(
                        reserva.getLaboratorioId(),
                        reserva.getData(),
                        reserva.getHoraInicio(),
                        reserva.getHoraFim(),
                        reserva.getId());
                if (!conflitos.isEmpty()) {
                    throw new RegraNegocioException(409,
                            "Nao e possivel aprovar: horario passou a conflitar com reserva confirmada.");
                }

                reservaDao.atualizarStatus(reserva.getId(), StatusReserva.CONFIRMADA);
                conn.commit();
            } catch (RuntimeException e) {
                rollbackSilencioso(conn);
                throw e;
            }
        } catch (SQLException e) {
            throw new DAOException("Erro na transacao ao aprovar reserva", e);
        }
    }

    public void recusarReserva(long reservaId, UsuarioSessao admin) {
        Permissoes.exigirAdmin(admin);
        try (Connection conn = connectionFactory.abrirConexao()) {
            conn.setAutoCommit(false);
            try {
                ReservaDAO reservaDao = new ReservaDAO(conn);
                Reserva reserva = reservaDao.buscarPorIdParaAtualizacao(reservaId)
                        .orElseThrow(() -> new RegraNegocioException(404, "Reserva nao encontrada."));
                if (reserva.getStatus() != StatusReserva.PENDENTE) {
                    throw new RegraNegocioException(422, "Somente reservas pendentes podem ser recusadas.");
                }
                reservaDao.atualizarStatus(reserva.getId(), StatusReserva.RECUSADA);
                conn.commit();
            } catch (RuntimeException e) {
                rollbackSilencioso(conn);
                throw e;
            }
        } catch (SQLException e) {
            throw new DAOException("Erro ao recusar reserva", e);
        }
    }

    public void cancelarReserva(long reservaId, UsuarioSessao ator) {
        Permissoes.exigirUsuario(ator);
        try (Connection conn = connectionFactory.abrirConexao()) {
            conn.setAutoCommit(false);
            try {
                ReservaDAO reservaDao = new ReservaDAO(conn);
                Reserva reserva = reservaDao.buscarPorIdParaAtualizacao(reservaId)
                        .orElseThrow(() -> new RegraNegocioException(404, "Reserva nao encontrada."));

                boolean ehAdmin = ator.getPerfil().isAdmin();
                boolean ehDono = ator.getId().equals(reserva.getUsuarioId());
                if (!ehAdmin && !ehDono) {
                    throw new RegraNegocioException(403, "Sem permissao para cancelar esta reserva.");
                }
                if (!reserva.getStatus().isAtiva()) {
                    throw new RegraNegocioException(422, "Esta reserva ja nao esta ativa.");
                }
                if (!reserva.isPodeCancelar(ator.getId(), ehAdmin)) {
                        throw new RegraNegocioException(422,
                                "Cancelamento pelo dono so e permitido ate 1 hora antes do inicio.");
                }

                reservaDao.atualizarStatus(reserva.getId(), StatusReserva.CANCELADA);
                conn.commit();
            } catch (RuntimeException e) {
                rollbackSilencioso(conn);
                throw e;
            }
        } catch (SQLException e) {
            throw new DAOException("Erro ao cancelar reserva", e);
        }
    }

    private void validarCamposComuns(Reserva reserva, UsuarioSessao usuario) {
        List<String> erros = new ReservaValidator().validar(reserva, false, null);
        if (!erros.isEmpty()) {
            throw new RegraNegocioException(400, String.join(" ", erros), erros);
        }
        int duracao = reserva.getDuracaoHoras();
        if (usuario.getPerfil() == Perfil.ALUNO && duracao > 2) {
            throw new RegraNegocioException(422, "Aluno pode reservar no maximo 2 horas por reserva.");
        }
        if (usuario.getPerfil() == Perfil.PROFESSOR && duracao > 4) {
            throw new RegraNegocioException(422, "Professor pode reservar no maximo 4 horas por reserva.");
        }
    }

    private void validarData(LocalDate data, LocalDate hoje, boolean limitarAntecedencia) {
        if (!data.isAfter(hoje)) {
            throw new RegraNegocioException(422, "A data da reserva deve ser futura.");
        }
        if (limitarAntecedencia && data.isAfter(hoje.plusDays(30))) {
            throw new RegraNegocioException(422, "A data da reserva deve estar no maximo 30 dias a frente.");
        }
        if (!ehDiaUtil(data)) {
            throw new RegraNegocioException(422, "Reservas sao permitidas apenas de segunda a sexta.");
        }
    }

    private void validarLaboratorioECapacidade(Laboratorio lab, int participantes) {
        if (!lab.isAtivo()) {
            throw new RegraNegocioException(422, "Laboratorio inativo nao recebe reservas.");
        }
        if (participantes < 1 || participantes > lab.getCapacidade()) {
            throw new RegraNegocioException(422,
                    "Numero de participantes deve estar entre 1 e " + lab.getCapacidade() + ".");
        }
    }

    private boolean ehDiaUtil(LocalDate data) {
        DayOfWeek dia = data.getDayOfWeek();
        return dia != DayOfWeek.SATURDAY && dia != DayOfWeek.SUNDAY;
    }

    private void rollbackSilencioso(Connection conn) {
        try {
            conn.rollback();
        } catch (SQLException ignored) {
        }
    }
}
