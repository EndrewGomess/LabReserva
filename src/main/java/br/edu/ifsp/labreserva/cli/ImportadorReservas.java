package br.edu.ifsp.labreserva.cli;

import br.edu.ifsp.labreserva.dao.ConnectionFactory;
import br.edu.ifsp.labreserva.dao.DAOException;
import br.edu.ifsp.labreserva.model.Reserva;
import br.edu.ifsp.labreserva.service.AcessoNegadoException;
import br.edu.ifsp.labreserva.service.AuthService;
import br.edu.ifsp.labreserva.service.AuthServiceImpl;
import br.edu.ifsp.labreserva.service.DadosInvalidosException;
import br.edu.ifsp.labreserva.service.LaboratorioService;
import br.edu.ifsp.labreserva.service.LaboratorioServiceImpl;
import br.edu.ifsp.labreserva.service.RegraNegocioException;
import br.edu.ifsp.labreserva.service.ReservaService;
import br.edu.ifsp.labreserva.service.ReservaServiceImpl;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class ImportadorReservas {
    private static final String CABECALHO = "laboratorio;data;horaInicio;horaFim;participantes;finalidade";
    private final AuthService auth;
    private final ReservaService reservas;
    private final LaboratorioService labs;

    public ImportadorReservas(ConnectionFactory factory) {
        auth = new AuthServiceImpl(factory);
        reservas = new ReservaServiceImpl(factory);
        labs = new LaboratorioServiceImpl(factory);
    }

    public static void main(String[] args) {
        if (args.length != 2) {
            System.err.println("Uso: ImportadorReservas <arquivo.csv> <email-admin>");
            System.exit(2);
        }
        String senha = System.getenv("LABRESERVA_IMPORTADOR_SENHA");
        if (senha == null && System.console() != null) {
            char[] entrada = System.console().readPassword("Senha do administrador: ");
            if (entrada != null) {
                senha = new String(entrada);
                Arrays.fill(entrada, (char) 0);
            }
        }
        try {
            var cli = new ImportadorReservas(ConnectionFactory.aPartirDaConfiguracao());
            System.exit(cli.importar(Path.of(args[0]), args[1], senha, System.out));
        } catch (InvalidPathException e) {
            System.err.println("Caminho do arquivo invalido.");
            System.exit(2);
        }
    }

    public int importar(Path arquivo, String email, String senha, PrintStream saida) {
        int importados = 0;
        int rejeitados = 0;
        try {
            var admin = auth.autenticar(email, senha);
            if (!admin.getPerfil().isAdmin()) {
                throw new AcessoNegadoException("Importacao restrita ao administrador.");
            }
            try (BufferedReader leitor = Files.newBufferedReader(arquivo, StandardCharsets.UTF_8)) {
                String cabecalho = leitor.readLine();
                if (!(CABECALHO.equals(cabecalho) || ("\uFEFF" + CABECALHO).equals(cabecalho))) {
                    throw new DadosInvalidosException("Cabecalho CSV invalido.");
                }
                String linha;
                int numero = 1;
                while ((linha = leitor.readLine()) != null) {
                    numero++;
                    try {
                        Reserva criada = reservas.criarReserva(lerReserva(linha), admin);
                        importados++;
                        saida.printf("Linha %d: importada (reserva %d).%n", numero, criada.getId());
                    } catch (RegraNegocioException | DAOException e) {
                        rejeitados++;
                        saida.printf("Linha %d: rejeitada. %s%n", numero, e.getMessage());
                    }
                }
            }
        } catch (IOException e) {
            saida.println("Falha ao ler o arquivo CSV em UTF-8.");
            return 2;
        } catch (RegraNegocioException | DAOException e) {
            saida.println(e.getMessage());
            return 2;
        } finally {
            saida.printf("Importados: %d. Rejeitados: %d.%n", importados, rejeitados);
        }
        return rejeitados == 0 ? 0 : 1;
    }

    private Reserva lerReserva(String linha) {
        List<String> campos = separar(linha);
        if (campos.size() != 6) {
            throw new DadosInvalidosException("Esperadas seis colunas.");
        }
        Reserva reserva = new Reserva();
        try {
            reserva.setData(LocalDate.parse(campos.get(1).trim()));
            reserva.setHoraInicio(Integer.parseInt(campos.get(2).trim()));
            reserva.setHoraFim(Integer.parseInt(campos.get(3).trim()));
            reserva.setParticipantes(Integer.parseInt(campos.get(4).trim()));
        } catch (DateTimeParseException | NumberFormatException e) {
            throw new DadosInvalidosException("Data ou numero invalido.");
        }
        reserva.setFinalidade(campos.get(5));
        reserva.setLaboratorioId(labs.buscarPorCodigo(campos.get(0).trim()).getId());
        return reserva;
    }

    private List<String> separar(String linha) {
        List<String> campos = new ArrayList<>();
        StringBuilder campo = new StringBuilder();
        boolean entreAspas = false;
        boolean fechado = false;
        for (int i = 0; i < linha.length(); i++) {
            char c = linha.charAt(i);
            if (entreAspas) {
                if (c != '"') {
                    campo.append(c);
                } else if (i + 1 < linha.length() && linha.charAt(i + 1) == '"') {
                    campo.append('"');
                    i++;
                } else {
                    entreAspas = false;
                    fechado = true;
                }
            } else if (c == ';') {
                campos.add(campo.toString());
                campo.setLength(0);
                fechado = false;
            } else if (c == '"' && campo.length() == 0 && !fechado) {
                entreAspas = true;
            } else if (fechado || c == '"') {
                throw new DadosInvalidosException("Aspas invalidas.");
            } else {
                campo.append(c);
            }
        }
        if (entreAspas) {
            throw new DadosInvalidosException("Campo com aspas sem fechamento.");
        }
        campos.add(campo.toString());
        return campos;
    }
}
