package br.edu.ifsp.labreserva.web.api;

import br.edu.ifsp.labreserva.dao.ConnectionFactory;
import br.edu.ifsp.labreserva.model.Laboratorio;
import br.edu.ifsp.labreserva.model.Reserva;
import br.edu.ifsp.labreserva.service.LaboratorioServiceImpl;
import br.edu.ifsp.labreserva.service.ReservaServiceImpl;
import br.edu.ifsp.labreserva.web.page.PageSupport;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class AgendaPublicaCommand implements Command {

    @Override
    public void executar(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        String codigo = req.getParameter("lab");
        if (codigo == null || codigo.isBlank()) {
            ApiSupport.escreverErro(resp, HttpServletResponse.SC_NOT_FOUND, "Laboratorio nao encontrado.");
            return;
        }

        ConnectionFactory cf = PageSupport.getConnectionFactory(req.getServletContext());
        Laboratorio lab = new LaboratorioServiceImpl(cf).buscarPorCodigo(codigo.trim());

        LocalDate ref = LocalDate.now();
        String dataParam = req.getParameter("data");
        if (dataParam != null && !dataParam.isBlank()) {
            try {
                ref = LocalDate.parse(dataParam.trim());
            } catch (DateTimeParseException e) {
                ApiSupport.escreverErro(resp, HttpServletResponse.SC_BAD_REQUEST, "Parametro data invalido.");
                return;
            }
        }

        LocalDate segunda = ref.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        List<Reserva> reservas = new ReservaServiceImpl(cf).buscarAgendaSemana(lab.getId(), segunda);

        List<Map<String, Object>> faixas = new ArrayList<>();
        for (Reserva r : reservas) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("data", r.getData().toString());
            item.put("horaInicio", r.getHoraInicio());
            item.put("horaFim", r.getHoraFim());
            item.put("status", r.getStatus().name());
            faixas.add(item);
        }

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("laboratorio", lab.getCodigo());
        payload.put("inicioSemana", segunda.toString());
        payload.put("fimSemana", segunda.plusDays(4).toString());
        payload.put("faixasOcupadas", faixas);
        ApiSupport.escreverJson(resp, HttpServletResponse.SC_OK, payload);
    }
}
