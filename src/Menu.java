import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import java.util.HexFormat;
import java.util.Locale;
import java.util.NoSuchElementException;
import java.util.Scanner;

public class Menu {
  public static void main(String[] args) {
    try (Scanner entrada = new Scanner(System.in)) {
      System.out.println("1. Cifrar");
      System.out.println("2. Descifrar");
      boolean cifrar = elegir(entrada, "Operación", 2) == 1;

      System.out.println("1. AES-128");
      elegir(entrada, "Cifrador de bloque", 1);

      System.out.println("1. ECB");
      elegir(entrada, "Modo de operación", 1);

      CifradorBloque cifrador = new AES(pedirLlaveAES(entrada));
      Path origen = Path.of(pedir(entrada, "Imagen de entrada (BMP, PNG o JPG)"));
      Path destino = pedirSalida(entrada);
      if (origen.toAbsolutePath().normalize().equals(destino.toAbsolutePath().normalize())) {
        throw new IllegalArgumentException("La imagen de salida no puede ser la misma que la de entrada.");
      }

      BufferedImage imagen = Imagenes.leer(origen);
      byte[] datos = Imagenes.extraerRGB(imagen);
      byte[] resultado = cifrar ? ECB.cifrar(datos, cifrador) : ECB.descifrar(datos, cifrador);
      Imagenes.guardar(destino, imagen.getWidth(), imagen.getHeight(), resultado);
      System.out.println((cifrar ? "Imagen cifrada" : "Imagen descifrada") + " guardada en " + destino);
    } catch (IOException | IllegalArgumentException error) {
      System.out.println("Error: " + error.getMessage());
    } catch (NoSuchElementException error) {
      System.out.println("Operación cancelada: se terminó la entrada.");
    }
  }

  private static int elegir(Scanner entrada, String mensaje, int maximo) {
    while (true) {
      String opcion = pedir(entrada, mensaje);
      for (int i = 1; i <= maximo; i++) {
        if (opcion.equals(Integer.toString(i))) {
          return i;
        }
      }
      System.out.println("Opción inválida. Elige un número del menú.");
    }
  }

  private static byte[] pedirLlaveAES(Scanner entrada) {
    while (true) {
      String llave = pedir(entrada, "Llave de AES (32 dígitos hexadecimales)");
      if (llave.matches("[0-9a-fA-F]{32}")) {
        return HexFormat.of().parseHex(llave);
      }
      System.out.println("Llave inválida. Escribe 32 dígitos hexadecimales.");
    }
  }

  private static Path pedirSalida(Scanner entrada) {
    while (true) {
      String ruta = pedir(entrada, "Imagen de salida (PNG o BMP)");
      String minusculas = ruta.toLowerCase(Locale.ROOT);
      if (minusculas.endsWith(".png") || minusculas.endsWith(".bmp")) {
        return Path.of(ruta);
      }
      System.out.println("La salida debe terminar en .png o .bmp.");
    }
  }

  private static String pedir(Scanner entrada, String mensaje) {
    System.out.print(mensaje + ": ");
    return entrada.nextLine().trim();
  }
}
