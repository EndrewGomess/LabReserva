package br.edu.ifsp.labreserva.validator;

import br.edu.ifsp.labreserva.model.Reserva;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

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

        LocalDate data = reserva.getData();
        if (data == null) {
            erros.add("Data da reserva e obrigatoria.");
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
            if (!semanasValidas(semanas)) {
                erros.add("Quantidade de semanas na recorrencia deve ser entre 2 e 8.");
            }
        }

        return erros;
    }
    public static boolean semanasValidas(Integer semanas) {
        return semanas != null && semanas >= 2 && semanas <= 8;
    }
}
