package br.edu.ifsp.labreserva.service;

import br.edu.ifsp.labreserva.model.UsuarioSessao;
import br.edu.ifsp.labreserva.dto.DashboardDTO;

public interface DashboardService {
    DashboardDTO consultar(int usuariosOnline, UsuarioSessao ator);
}
