import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Scanner;

/** Consola para registrar y dar seguimiento a solicitudes de soporte. */
public class MesaDeAyuda {
    private enum Prioridad { BAJA, MEDIA, ALTA }
    private enum Estado { ABIERTO, EN_PROGRESO, RESUELTO }

    private record Ticket(int id, LocalDate fecha, Prioridad prioridad, Estado estado, String titulo) {
        Ticket conEstado(Estado nuevo) {
            return new Ticket(id, fecha, prioridad, nuevo, titulo);
        }

        String fila() {
            return id + "\t" + fecha + "\t" + prioridad + "\t" + estado + "\t" + titulo;
        }
    }

    public static void main(String[] args) {
        try {
            Path archivo = Path.of(args.length == 0 ? "tickets.tsv" : args[0]);
            ejecutar(new Scanner(System.in), System.out, archivo);
        } catch (IOException e) {
            System.err.println("No se pudo abrir la mesa de ayuda: " + e.getMessage());
            System.exit(1);
        }
    }

    static void ejecutar(Scanner entrada, PrintStream salida, Path archivo) throws IOException {
        List<Ticket> tickets = cargar(archivo);
        salida.println("Mesa de ayuda");
        while (true) {
            salida.println("1. Crear | 2. Listar | 3. Filtrar por estado | 4. Cambiar estado | 0. Salir");
            if (!entrada.hasNextLine()) return;
            String opcion = entrada.nextLine().trim();
            try {
                switch (opcion) {
                    case "0" -> { return; }
                    case "1" -> {
                        String titulo = pedir(entrada, salida, "Título:");
                        if (!tituloValido(titulo)) {
                            throw new IllegalArgumentException("Usa un título de 1 a 100 caracteres, sin tabulaciones.");
                        }
                        Prioridad prioridad = Prioridad.valueOf(
                                pedir(entrada, salida, "Prioridad (BAJA / MEDIA / ALTA):").toUpperCase(Locale.ROOT));
                        int maximo = tickets.stream().mapToInt(Ticket::id).max().orElse(0);
                        int id = Math.addExact(maximo, 1);
                        List<Ticket> copia = new ArrayList<>(tickets);
                        copia.add(new Ticket(id, LocalDate.now(), prioridad, Estado.ABIERTO, titulo));
                        guardar(archivo, copia);
                        tickets = copia;
                        salida.println("Ticket #" + id + " creado.");
                    }
                    case "2" -> listar(tickets, salida);
                    case "3" -> {
                        Estado estado = leerEstado(entrada, salida);
                        listar(tickets.stream().filter(t -> t.estado() == estado).toList(), salida);
                    }
                    case "4" -> {
                        int id = Integer.parseInt(pedir(entrada, salida, "Número del ticket:"));
                        int indice = indice(tickets, id);
                        if (indice < 0) {
                            salida.println("Ticket no encontrado.");
                            continue;
                        }
                        Ticket ticket = tickets.get(indice);
                        Estado nuevo = leerEstado(entrada, salida);
                        if (nuevo.ordinal() != ticket.estado().ordinal() + 1) {
                            salida.println("Solo se puede avanzar un estado a la vez.");
                            continue;
                        }
                        List<Ticket> copia = new ArrayList<>(tickets);
                        copia.set(indice, ticket.conEstado(nuevo));
                        guardar(archivo, copia);
                        tickets = copia;
                        salida.println("Ticket #" + id + " actualizado: " + nuevo);
                    }
                    default -> salida.println("Opción inválida.");
                }
            } catch (FinEntrada e) {
                return;
            } catch (IllegalArgumentException e) {
                salida.println("Dato inválido. Revisa el formato que muestra el menú.");
            } catch (IOException e) {
                salida.println("No se pudo guardar el cambio. No se modificaron los tickets de la sesión.");
            } catch (ArithmeticException e) {
                salida.println("Se alcanzó el límite de identificadores.");
            }
        }
    }

    private static boolean tituloValido(String s) {
        return !s.isBlank() && s.length() <= 100 && s.chars().noneMatch(Character::isISOControl);
    }

    private static Estado leerEstado(Scanner entrada, PrintStream salida) {
        return Estado.valueOf(pedir(entrada, salida, "Estado (ABIERTO / EN_PROGRESO / RESUELTO):")
                .toUpperCase(Locale.ROOT));
    }

    private static String pedir(Scanner entrada, PrintStream salida, String mensaje) {
        salida.println(mensaje);
        if (!entrada.hasNextLine()) throw new FinEntrada();
        return entrada.nextLine().trim();
    }

    private static void listar(List<Ticket> tickets, PrintStream salida) {
        if (tickets.isEmpty()) salida.println("No hay tickets.");
        for (Ticket t : tickets) {
            salida.printf("#%d | %s | %s | %s | %s%n",
                    t.id(), t.fecha(), t.prioridad(), t.estado(), t.titulo());
        }
    }

    private static int indice(List<Ticket> tickets, int id) {
        for (int i = 0; i < tickets.size(); i++) {
            if (tickets.get(i).id() == id) return i;
        }
        return -1;
    }

    private static List<Ticket> cargar(Path archivo) throws IOException {
        List<Ticket> tickets = new ArrayList<>();
        if (Files.notExists(archivo)) return tickets;
        List<String> filas = Files.readAllLines(archivo, StandardCharsets.UTF_8);
        for (int i = 0; i < filas.size(); i++) {
            String[] campos = filas.get(i).split("\t", -1);
            try {
                if (campos.length != 5 || !tituloValido(campos[4])) throw new IllegalArgumentException();
                int id = Integer.parseInt(campos[0]);
                if (id <= 0 || indice(tickets, id) >= 0) throw new IllegalArgumentException();
                tickets.add(new Ticket(id, LocalDate.parse(campos[1]), Prioridad.valueOf(campos[2]),
                        Estado.valueOf(campos[3]), campos[4]));
            } catch (RuntimeException e) {
                throw new IOException("Fila " + (i + 1) + " inválida. El archivo original se conservó.", e);
            }
        }
        return tickets;
    }

    private static void guardar(Path archivo, List<Ticket> tickets) throws IOException {
        Path destino = archivo.toAbsolutePath();
        Path temporal = Files.createTempFile(destino.getParent(), "mesa-", ".tmp");
        try {
            Files.write(temporal, tickets.stream().map(Ticket::fila).toList(), StandardCharsets.UTF_8);
            try {
                Files.move(temporal, destino, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temporal, destino, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporal);
        }
    }

    private static final class FinEntrada extends RuntimeException {
        private static final long serialVersionUID = 1L;
    }
}
