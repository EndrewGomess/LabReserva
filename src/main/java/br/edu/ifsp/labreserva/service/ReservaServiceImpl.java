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

    public List<Reserva> consultar(UsuarioSessao ator, String status, String laboratorio) {
        Permissoes.exigirUsuario(ator);
        if (!ator.getPerfil().isAdmin()) return listarDoUsuario(ator);
        StatusReserva filtro = null;
        if (status != null && !status.isBlank()) {
            try {
                filtro = StatusReserva.valueOf(status.trim().toUpperCase(java.util.Locale.ROOT));
            } catch (IllegalArgumentException e) {
                throw new DadosInvalidosException("Status invalido.");
            }
        }
        try (Connection conn = connectionFactory.abrirConexao()) {
            return new ReservaDAO(conn).consultar(filtro, laboratorio);
        } catch (SQLException e) {
            throw new DAOException("Erro ao consultar reservas.", e);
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

        return emTransacao("Erro na transacao ao criar reserva", conn -> {
            LaboratorioDAO labDao = new LaboratorioDAO(conn);
            ReservaDAO reservaDao = new ReservaDAO(conn);

            if (usuario.getPerfil() == Perfil.ALUNO && !new UsuarioDAO(conn).travar(usuario.getId())) {
                throw new RecursoNaoEncontradoException("Usuario nao encontrado.");
            }
            Laboratorio lab = labDao.travarParaAtualizacao(reserva.getLaboratorioId())
                    .orElseThrow(() -> new RecursoNaoEncontradoException("Laboratorio nao encontrado."));
            validarLaboratorioECapacidade(lab, reserva.getParticipantes());

            if (usuario.getPerfil() == Perfil.ALUNO) {
                int futuras = reservaDao.contarFuturasAtivasDoUsuario(usuario.getId(), java.time.LocalDateTime.now());
                if (futuras >= 2) {
                    throw new RegraNegocioException("Aluno pode ter no maximo 2 reservas futuras ativas.");
                }
            }

            List<Reserva> conflitos = reservaDao.buscarSobrepostas(
                    lab.getId(), reserva.getData(), reserva.getHoraInicio(), reserva.getHoraFim());
            if (!conflitos.isEmpty()) {
                throw new ConflitoHorarioException("Horario indisponivel em " + reserva.getData().format(FMT_DATA) + ".");
            }

            reserva.setUsuarioId(usuario.getId());
            reserva.setGrupoRecorrencia(null);
            reserva.setStatus(usuario.getPerfil() == Perfil.ALUNO
                    ? StatusReserva.PENDENTE
                    : StatusReserva.CONFIRMADA);

            reservaDao.inserir(reserva);
            return reserva;
        });
    }

    public List<Reserva> criarReservaRecorrente(Reserva base, int semanas, UsuarioSessao usuario) {
        Permissoes.exigirUsuario(usuario);
        if (!usuario.getPerfil().podeSolicitarRecorrente()) {
            throw new AcessoNegadoException("Apenas professores e administradores podem criar reservas recorrentes.");
        }
        if (!ReservaValidator.semanasValidas(semanas)) {
            throw new RegraNegocioException("A recorrencia deve ter entre 2 e 8 semanas.");
        }
        validarCamposComuns(base, usuario);
        LocalDate hoje = LocalDate.now();

        return emTransacao("Erro na transacao de reserva recorrente", conn -> {
            LaboratorioDAO labDao = new LaboratorioDAO(conn);
            ReservaDAO reservaDao = new ReservaDAO(conn);

            Laboratorio lab = labDao.travarParaAtualizacao(base.getLaboratorioId())
                    .orElseThrow(() -> new RecursoNaoEncontradoException("Laboratorio nao encontrado."));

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
                throw houveConflito ? new ConflitoHorarioException(msg, falhas) : new RegraNegocioException(msg, falhas);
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

            return criadas;
        });
    }

    public void aprovarReserva(long reservaId, UsuarioSessao admin) {
        Permissoes.exigirAdmin(admin);
        emTransacao("Erro na transacao ao aprovar reserva", conn -> {
            ReservaDAO reservaDao = new ReservaDAO(conn);
            LaboratorioDAO labDao = new LaboratorioDAO(conn);

            Reserva reserva = reservaDao.buscarPorIdParaAtualizacao(reservaId)
                    .orElseThrow(() -> new RecursoNaoEncontradoException("Reserva nao encontrada."));
            labDao.travarParaAtualizacao(reserva.getLaboratorioId());

            if (reserva.getStatus() != StatusReserva.PENDENTE) {
                throw new RegraNegocioException("Somente reservas pendentes podem ser aprovadas.");
            }

            List<Reserva> conflitos = reservaDao.buscarConfirmadasSobrepostas(
                    reserva.getLaboratorioId(),
                    reserva.getData(),
                    reserva.getHoraInicio(),
                    reserva.getHoraFim(),
                    reserva.getId());
            if (!conflitos.isEmpty()) {
                throw new ConflitoHorarioException("Nao e possivel aprovar: horario passou a conflitar com reserva confirmada.");
            }

            reservaDao.atualizarStatus(reserva.getId(), StatusReserva.CONFIRMADA);
            return null;
        });
    }

    public void recusarReserva(long reservaId, UsuarioSessao admin) {
        Permissoes.exigirAdmin(admin);
        emTransacao("Erro ao recusar reserva", conn -> {
            ReservaDAO reservaDao = new ReservaDAO(conn);
            Reserva reserva = reservaDao.buscarPorIdParaAtualizacao(reservaId)
                    .orElseThrow(() -> new RecursoNaoEncontradoException("Reserva nao encontrada."));
            if (reserva.getStatus() != StatusReserva.PENDENTE) {
                throw new RegraNegocioException("Somente reservas pendentes podem ser recusadas.");
            }
            reservaDao.atualizarStatus(reserva.getId(), StatusReserva.RECUSADA);
            return null;
        });
    }

    public void cancelarReserva(long reservaId, UsuarioSessao ator) {
        Permissoes.exigirUsuario(ator);
        emTransacao("Erro ao cancelar reserva", conn -> {
            ReservaDAO reservaDao = new ReservaDAO(conn);
            Reserva reserva = reservaDao.buscarPorIdParaAtualizacao(reservaId)
                    .orElseThrow(() -> new RecursoNaoEncontradoException("Reserva nao encontrada."));

            boolean ehAdmin = ator.getPerfil().isAdmin();
            boolean ehDono = ator.getId().equals(reserva.getUsuarioId());
            if (!ehAdmin && !ehDono) {
                throw new AcessoNegadoException("Sem permissao para cancelar esta reserva.");
            }
            if (!reserva.getStatus().isAtiva()) {
                throw new RegraNegocioException("Esta reserva ja nao esta ativa.");
            }
            if (!reserva.isPodeCancelar(ator.getId(), ehAdmin)) {
                throw new RegraNegocioException("Cancelamento pelo dono so e permitido ate 1 hora antes do inicio.");
            }

            reservaDao.atualizarStatus(reserva.getId(), StatusReserva.CANCELADA);
            return null;
        });
    }

    private void validarCamposComuns(Reserva reserva, UsuarioSessao usuario) {
        List<String> erros = new ReservaValidator().validar(reserva, false, null);
        if (!erros.isEmpty()) {
            throw new DadosInvalidosException(String.join(" ", erros), erros);
        }
        int duracao = reserva.getDuracaoHoras();
        if (usuario.getPerfil() == Perfil.ALUNO && duracao > 2) {
            throw new RegraNegocioException("Aluno pode reservar no maximo 2 horas por reserva.");
        }
        if (usuario.getPerfil() == Perfil.PROFESSOR && duracao > 4) {
            throw new RegraNegocioException("Professor pode reservar no maximo 4 horas por reserva.");
        }
    }

    private void validarData(LocalDate data, LocalDate hoje, boolean limitarAntecedencia) {
        if (!data.isAfter(hoje)) {
            throw new RegraNegocioException("A data da reserva deve ser futura.");
        }
        if (limitarAntecedencia && data.isAfter(hoje.plusDays(30))) {
            throw new RegraNegocioException("A data da reserva deve estar no maximo 30 dias a frente.");
        }
        if (!ehDiaUtil(data)) {
            throw new RegraNegocioException("Reservas sao permitidas apenas de segunda a sexta.");
        }
    }

    private void validarLaboratorioECapacidade(Laboratorio lab, int participantes) {
        if (!lab.isAtivo()) {
            throw new RegraNegocioException("Laboratorio inativo nao recebe reservas.");
        }
        if (participantes < 1 || participantes > lab.getCapacidade()) {
            throw new RegraNegocioException("Numero de participantes deve estar entre 1 e " + lab.getCapacidade() + ".");
        }
    }

    private boolean ehDiaUtil(LocalDate data) {
        DayOfWeek dia = data.getDayOfWeek();
        return dia != DayOfWeek.SATURDAY && dia != DayOfWeek.SUNDAY;
    }

    private <T> T emTransacao(String mensagem, java.util.function.Function<Connection, T> operacao) {
        try (Connection conn = connectionFactory.abrirConexao()) {
            conn.setAutoCommit(false);
            try {
                T resultado = operacao.apply(conn);
                conn.commit();
                return resultado;
            } catch (SQLException | RuntimeException e) {
                try {
                    conn.rollback();
                } catch (SQLException falhaRollback) {
                    e.addSuppressed(falhaRollback);
                }
                throw e;
            }
        } catch (SQLException e) {
            throw new DAOException(mensagem, e);
        }
    }
}
