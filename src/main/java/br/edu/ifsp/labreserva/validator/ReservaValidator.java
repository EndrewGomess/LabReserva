package br.edu.ifsp.labreserva.validator;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import br.edu.ifsp.labreserva.model.Reserva;

/**
 * Validator de Reserva (W02): devolve todas as mensagens de erro de formato e regras basicas de uma vez.
 */
public class ReservaValidator {

    public List<String> validar(Reserva reserva, boolean recorrente, Integer semanas) {
        List<String> erros = new ArrayList<>();
        if (reserva == null) {
            erros.add("Dados da reserva nao informados.");
            return erros;
        }

        if (reserva.getLaboratorioId() == null || reserva.getLaboratorioId() <= 0) {
            erros.add("Selecione um laboratorio valido.");
        }

        LocalDate hoje = LocalDate.now();
        LocalDate data = reserva.getData();
        if (data == null) {
            erros.add("Data da reserva e obrigatoria.");
        } else {
            DayOfWeek dia = data.getDayOfWeek();
            if (dia == DayOfWeek.SATURDAY || dia == DayOfWeek.SUNDAY) {
                erros.add("Reservas sao permitidas apenas de segunda a sexta-feira.");
            }
            if (!data.isAfter(hoje)) {
                erros.add("A data da reserva deve ser futura (a partir de amanha).");
            } else if (data.isAfter(hoje.plusDays(30))) {
                erros.add("A data da reserva deve estar no maximo 30 dias a frente.");
            }
        }

        int inicio = reserva.getHoraInicio();
        int fim = reserva.getHoraFim();
        if (inicio < 7 || inicio > 22) {
            erros.add("Hora de inicio deve estar entre 07:00 e 22:00.");
        }
        if (fim < 8 || fim > 23) {
            erros.add("Hora de fim deve estar entre 08:00 e 23:00.");
        }
        if (inicio >= 7 && fim <= 23 && fim <= inicio) {
            erros.add("Hora de fim deve ser maior que a hora de inicio.");
        }

        if (reserva.getParticipantes() < 1) {
            erros.add("Numero de participantes deve ser pelo menos 1.");
        }

        String finalidade = reserva.getFinalidade() == null ? "" : reserva.getFinalidade().trim();
        if (finalidade.length() < 5 || finalidade.length() > 200) {
            erros.add("Finalidade deve ter entre 5 e 200 caracteres.");
        }

        if (recorrente) {
            if (semanas == null || semanas < 2 || semanas > 8) {
                erros.add("Quantidade de semanas na recorrencia deve ser entre 2 e 8.");
            }
        }

        return erros;
    }
}
