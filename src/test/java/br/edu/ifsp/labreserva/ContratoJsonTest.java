package br.edu.ifsp.labreserva;

import br.edu.ifsp.labreserva.dto.UsuarioDTO;
import br.edu.ifsp.labreserva.dto.ReservaDTO;
import com.google.gson.Gson;
import java.util.Set;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ContratoJsonTest {
    @Test
    void usuarioTemSomenteIdentidadeEReservaUsaDataIso() {
        Gson gson = new Gson();
        assertEquals(Set.of("id", "nome", "perfil"),
                gson.toJsonTree(new UsuarioDTO(1, "Teste", "ADMIN")).getAsJsonObject().keySet());
        var reserva = new ReservaDTO(1, 2, 3, "2026-12-08", 7, 8, 4, "Estudo", "PENDENTE", null);
        assertEquals("2026-12-08", gson.toJsonTree(reserva).getAsJsonObject().get("data").getAsString());
    }
    @Test
    void faixaPublicaTemSomenteHorarioDataEStatus() {
        var faixa = new br.edu.ifsp.labreserva.dto.AgendaPublicaDTO.Faixa("2026-12-08", 7, 8, "PENDENTE");
        assertEquals(Set.of("data", "horaInicio", "horaFim", "status"),
                new Gson().toJsonTree(faixa).getAsJsonObject().keySet());
    }
}
