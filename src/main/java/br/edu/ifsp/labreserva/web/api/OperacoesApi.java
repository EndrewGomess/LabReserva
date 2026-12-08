package br.edu.ifsp.labreserva.web.api;

import br.edu.ifsp.labreserva.dto.*;
import br.edu.ifsp.labreserva.service.*;
import br.edu.ifsp.labreserva.web.page.PageSupport;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

final class OperacoesApi {
    private OperacoesApi() {}

    static void login(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        var e = ApiSupport.ler(req, LoginEntrada.class);
        var auth = new AuthServiceImpl(PageSupport.getConnectionFactory(req.getServletContext()));
        var usuario = auth.autenticar(e.email(), e.senha());
        PageSupport.iniciarSessao(req, usuario);
        ApiSupport.escreverJson(resp, 200, DtoMapper.usuario(usuario));
    }

    static void logout(HttpServletRequest req, HttpServletResponse resp) {
        req.getSession(false).invalidate();
        resp.setStatus(204);
    }

    static void salvarLaboratorio(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        Long id = req.getAttribute("pathId") == null ? null : ApiSupport.id(req);
        var lab = DtoMapper.laboratorio(id, ApiSupport.ler(req, LaboratorioEntrada.class));
        var servico = new LaboratorioServiceImpl(PageSupport.getConnectionFactory(req.getServletContext()));
        var salvo = servico.salvar(lab, PageSupport.getUsuarioLogado(req));
        ApiSupport.escreverJson(resp, id == null ? 201 : 200, DtoMapper.laboratorio(salvo));
    }

    private static ReservaService reservas(HttpServletRequest req) {
        return new ReservaServiceImpl(PageSupport.getConnectionFactory(req.getServletContext()));
    }

    static void listar(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        var lista = reservas(req).consultar(PageSupport.getUsuarioLogado(req), req.getParameter("status"), req.getParameter("lab"));
        ApiSupport.escreverJson(resp, 200, lista.stream().map(DtoMapper::reserva).toList());
    }

    static void criar(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        var entrada = ApiSupport.ler(req, ReservaEntrada.class);
        var r = reservas(req).criarReserva(DtoMapper.reserva(entrada), PageSupport.getUsuarioLogado(req));
        ApiSupport.escreverJson(resp, 201, DtoMapper.reserva(r));
    }

    static void recorrentes(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        var entrada = ApiSupport.ler(req, ReservaEntrada.class);
        if (entrada.semanas() == null) throw new DadosInvalidosException("Informe a quantidade de semanas.");
        var serie = reservas(req).criarReservaRecorrente(DtoMapper.reserva(entrada), entrada.semanas(), PageSupport.getUsuarioLogado(req));
        ApiSupport.escreverJson(resp, 201, serie.stream().map(DtoMapper::reserva).toList());
    }

    static void cancelar(HttpServletRequest req, HttpServletResponse resp) {
        reservas(req).cancelarReserva(ApiSupport.id(req), PageSupport.getUsuarioLogado(req));
        resp.setStatus(204);
    }

    static void aprovar(HttpServletRequest req, HttpServletResponse resp) {
        reservas(req).aprovarReserva(ApiSupport.id(req), PageSupport.getUsuarioLogado(req));
        resp.setStatus(204);
    }

    static void recusar(HttpServletRequest req, HttpServletResponse resp) {
        reservas(req).recusarReserva(ApiSupport.id(req), PageSupport.getUsuarioLogado(req));
        resp.setStatus(204);
    }
}
