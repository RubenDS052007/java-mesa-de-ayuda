import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Scanner;

public class Pruebas {
    public static void main(String[] args) throws IOException {
        Path directorio = Files.createTempDirectory("pruebas-java-");
        Path archivo = directorio.resolve("tickets.tsv");
        try {
            contiene(mesa("1\nImpresora sin conexión\nALTA\n0\n", archivo), "Ticket #1 creado.");
            contiene(mesa("4\n1\nRESUELTO\n0\n", archivo), "Solo se puede avanzar un estado");
            contiene(mesa("4\n1\nEN_PROGRESO\n3\nEN_PROGRESO\n0\n", archivo),
                    "ALTA | EN_PROGRESO | Impresora sin conexión");
            contiene(mesa("4\n1\nRESUELTO\n3\nRESUELTO\n0\n", archivo),
                    "ALTA | RESUELTO | Impresora sin conexión");
            contiene(mesa("3\nABIERTO\n0\n", archivo), "No hay tickets.");
            contiene(mesa("1\nOtro caso\nBAJA\n0\n", archivo), "Ticket #2 creado.");
            Files.writeString(archivo, "fila dañada");
            try {
                mesa("0\n", archivo);
                throw new AssertionError("Debía rechazar un archivo dañado.");
            } catch (IOException e) {
                contiene(e.getMessage(), "Fila 1 inválida");
                contiene(Files.readString(archivo), "fila dañada");
            }
        } finally {
            Files.deleteIfExists(archivo);
            Files.deleteIfExists(directorio);
        }
        System.out.println("OK: pruebas de MesaDeAyuda.");
    }

    private static String mesa(String s, Path archivo) throws IOException {
        return capturar(out -> MesaDeAyuda.ejecutar(new Scanner(s), out, archivo));
    }

    private interface Consola { void ejecutar(PrintStream salida) throws IOException; }

    private static String capturar(Consola consola) throws IOException {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        try (PrintStream salida = new PrintStream(buffer, true, StandardCharsets.UTF_8)) {
            consola.ejecutar(salida);
        }
        return buffer.toString(StandardCharsets.UTF_8);
    }

    private static void contiene(String actual, String esperado) {
        if (!actual.contains(esperado)) {
            throw new AssertionError("Se esperaba: " + esperado + "\nSe obtuvo: " + actual);
        }
    }
}
