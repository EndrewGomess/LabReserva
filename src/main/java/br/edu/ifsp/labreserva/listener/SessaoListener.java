package br.edu.ifsp.labreserva.listener;

import java.util.concurrent.atomic.AtomicInteger;

import jakarta.servlet.http.HttpSessionEvent;
import jakarta.servlet.http.HttpSessionListener;

/**
 * F06: mantem a contagem de usuarios/sessoes on-line exibida no dashboard.
 */
public class SessaoListener implements HttpSessionListener {

    private static final AtomicInteger SESSOES_ATIVAS = new AtomicInteger(0);

    @Override
    public void sessionCreated(HttpSessionEvent se) {
        int total = SESSOES_ATIVAS.incrementAndGet();
        se.getSession().getServletContext().setAttribute("sessoesAtivas", total);
        System.out.println("[LabReserva] Sessao criada. Ativas: " + total);
    }

    @Override
    public void sessionDestroyed(HttpSessionEvent se) {
        int total = SESSOES_ATIVAS.updateAndGet(v -> Math.max(0, v - 1));
        se.getSession().getServletContext().setAttribute("sessoesAtivas", total);
        System.out.println("[LabReserva] Sessao encerrada. Ativas: " + total);
    }

    public static int getSessoesAtivas() {
        return SESSOES_ATIVAS.get();
    }
}
