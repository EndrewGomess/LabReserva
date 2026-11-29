package br.edu.ifsp.labreserva.validator;

import java.util.ArrayList;
import java.util.List;

import br.edu.ifsp.labreserva.model.Laboratorio;

/**
 * Validator de Laboratorio (W02): devolve todas as mensagens de erro de formato de uma vez.
 */
public class LaboratorioValidator {

    public List<String> validar(Laboratorio lab) {
        List<String> erros = new ArrayList<>();
        if (lab == null) {
            erros.add("Dados do laboratorio nao informados.");
            return erros;
        }

        String codigo = lab.getCodigo() == null ? "" : lab.getCodigo().trim();
        if (codigo.isEmpty()) {
            erros.add("Codigo do laboratorio e obrigatorio.");
        } else if (!codigo.matches("[A-Za-z0-9_-]{2,20}")) {
            erros.add("Codigo deve ter de 2 a 20 caracteres alfanumericos (sem espacos).");
        }

        String nome = lab.getNome() == null ? "" : lab.getNome().trim();
        if (nome.length() < 3 || nome.length() > 120) {
            erros.add("Nome do laboratorio deve ter entre 3 e 120 caracteres.");
        }

        if (lab.getCapacidade() < 1 || lab.getCapacidade() > 500) {
            erros.add("Capacidade deve ser um numero entre 1 e 500.");
        }

        String recursos = lab.getRecursos() == null ? "" : lab.getRecursos().trim();
        if (recursos.length() < 3 || recursos.length() > 255) {
            erros.add("Recursos devem ter entre 3 e 255 caracteres.");
        }

        return erros;
    }
}
