package br.edu.ifsp.labreserva.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

import br.edu.ifsp.labreserva.model.enums.StatusReserva;

public class Reserva {

    private Long id;
    private Long laboratorioId;
    private Long usuarioId;
    private LocalDate data;
    private int horaInicio;
    private int horaFim;
    private int participantes;
    private String finalidade;
    private StatusReserva status;
    private LocalDateTime criadaEm;
    private String grupoRecorrencia;

    // Campos auxiliares para exibicao em JSPs sem consultas na camada de visao
    private String laboratorioCodigo;
    private String laboratorioNome;
    private String usuarioNome;

    public Reserva() {
    }

    public int getDuracaoHoras() {
        return horaFim - horaInicio;
    }

    public boolean isPodeCancelar(Long usuarioLogadoId, boolean isAdmin) {
        if (status == null || !status.isAtiva()) {
            return false;
        }
        if (isAdmin) {
            return true;
        }
        if (usuarioLogadoId == null || !usuarioLogadoId.equals(usuarioId) || data == null) {
            return false;
        }
        LocalDateTime inicio = data.atTime(horaInicio, 0);
        return !LocalDateTime.now().isAfter(inicio.minusHours(1));
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getLaboratorioId() {
        return laboratorioId;
    }

    public void setLaboratorioId(Long laboratorioId) {
        this.laboratorioId = laboratorioId;
    }

    public Long getUsuarioId() {
        return usuarioId;
    }

    public void setUsuarioId(Long usuarioId) {
        this.usuarioId = usuarioId;
    }

    public LocalDate getData() {
        return data;
    }

    public void setData(LocalDate data) {
        this.data = data;
    }

    public int getHoraInicio() {
        return horaInicio;
    }

    public void setHoraInicio(int horaInicio) {
        this.horaInicio = horaInicio;
    }

    public int getHoraFim() {
        return horaFim;
    }

    public void setHoraFim(int horaFim) {
        this.horaFim = horaFim;
    }

    public int getParticipantes() {
        return participantes;
    }

    public void setParticipantes(int participantes) {
        this.participantes = participantes;
    }

    public String getFinalidade() {
        return finalidade;
    }

    public void setFinalidade(String finalidade) {
        this.finalidade = finalidade;
    }

    public StatusReserva getStatus() {
        return status;
    }

    public void setStatus(StatusReserva status) {
        this.status = status;
    }

    public LocalDateTime getCriadaEm() {
        return criadaEm;
    }

    public void setCriadaEm(LocalDateTime criadaEm) {
        this.criadaEm = criadaEm;
    }

    public String getGrupoRecorrencia() {
        return grupoRecorrencia;
    }

    public void setGrupoRecorrencia(String grupoRecorrencia) {
        this.grupoRecorrencia = grupoRecorrencia;
    }

    public String getLaboratorioCodigo() {
        return laboratorioCodigo;
    }

    public void setLaboratorioCodigo(String laboratorioCodigo) {
        this.laboratorioCodigo = laboratorioCodigo;
    }

    public String getLaboratorioNome() {
        return laboratorioNome;
    }

    public void setLaboratorioNome(String laboratorioNome) {
        this.laboratorioNome = laboratorioNome;
    }

    public String getUsuarioNome() {
        return usuarioNome;
    }

    public void setUsuarioNome(String usuarioNome) {
        this.usuarioNome = usuarioNome;
    }
}
