import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import java.security.SecureRandom;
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
      System.out.println("2. DES");
      System.out.println("3. Hill");
      int opcionCifrador = elegir(entrada, "Cifrador de bloque", 3);

      System.out.println("1. ECB");
      System.out.println("2. CBC");
      System.out.println("3. CFB");
      int modo = elegir(entrada, "Modo de operación", 3);

      CifradorBloque cifrador = pedirCifrador(entrada, opcionCifrador);
      byte[] iv = modo == 1 ? null : pedirIV(entrada, cifrador.tamanoBloque(), cifrar);
      Path origen = Path.of(pedir(entrada, "Imagen de entrada (BMP, PNG o JPG)"));
      Path destino = pedirSalida(entrada);
      if (origen.toAbsolutePath().normalize().equals(destino.toAbsolutePath().normalize())) {
        throw new IllegalArgumentException("La imagen de salida no puede ser la misma que la de entrada.");
      }

      BufferedImage imagen = Imagenes.leer(origen);
      byte[] datos = Imagenes.extraerRGB(imagen);
      byte[] resultado = switch (modo) {
        case 1 -> cifrar ? ECB.cifrar(datos, cifrador) : ECB.descifrar(datos, cifrador);
        case 2 -> cifrar ? CBC.cifrar(datos, cifrador, iv) : CBC.descifrar(datos, cifrador, iv);
        case 3 -> cifrar ? CFB.cifrar(datos, cifrador, iv) : CFB.descifrar(datos, cifrador, iv);
        default -> throw new IllegalArgumentException("Modo de operación inválido.");
      };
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

  private static CifradorBloque pedirCifrador(Scanner entrada, int opcion) {
    return switch (opcion) {
      case 1 -> new AES(pedirHex(entrada, "Llave de AES", 32));
      case 2 -> new DES(pedirHex(entrada, "Llave de DES", 16));
      case 3 -> pedirHill(entrada);
      default -> throw new IllegalArgumentException("Cifrador de bloque inválido.");
    };
  }

  private static Hill pedirHill(Scanner entrada) {
    while (true) {
      int[][] matriz = new int[3][];
      for (int r = 0; r < matriz.length; r++) {
        matriz[r] = pedirRenglonHill(entrada, r + 1);
      }
      try {
        return new Hill(matriz);
      } catch (IllegalArgumentException error) {
        System.out.println(error.getMessage());
      }
    }
  }

  private static int[] pedirRenglonHill(Scanner entrada, int numero) {
    String mensaje = "Renglón " + numero + " (3 enteros de 0 a 255 separados por espacios)";
    while (true) {
      String[] valores = pedir(entrada, mensaje).split("\\s+");
      if (valores.length == 3) {
        try {
          int[] renglon = new int[3];
          for (int c = 0; c < renglon.length; c++) {
            renglon[c] = Integer.parseInt(valores[c]);
          }
          if (0 <= renglon[0] && renglon[0] <= 255
              && 0 <= renglon[1] && renglon[1] <= 255
              && 0 <= renglon[2] && renglon[2] <= 255) {
            return renglon;
          }
        } catch (NumberFormatException error) {
          // El mensaje es el mismo para un entero inválido o fuera de rango.
        }
      }
      System.out.println("Renglón inválido. Escribe 3 enteros de 0 a 255 separados por espacios.");
    }
  }

  private static byte[] pedirIV(Scanner entrada, int tamano, boolean cifrar) {
    if (!cifrar) {
      return pedirHex(entrada, "IV", 2 * tamano);
    }

    System.out.println("1. Generar IV");
    System.out.println("2. Capturar IV");
    byte[] iv;
    if (elegir(entrada, "Origen del IV", 2) == 1) {
      iv = new byte[tamano];
      new SecureRandom().nextBytes(iv);
    } else {
      iv = pedirHex(entrada, "IV", 2 * tamano);
    }
    System.out.println("IV usado: " + HexFormat.of().formatHex(iv));
    return iv;
  }

  private static byte[] pedirHex(Scanner entrada, String mensaje, int digitos) {
    while (true) {
      String valor = pedir(entrada, mensaje + " (" + digitos + " dígitos hexadecimales)");
      if (valor.matches("[0-9a-fA-F]{" + digitos + "}")) {
        return HexFormat.of().parseHex(valor);
      }
      System.out.println(mensaje + ": valor inválido. Escribe " + digitos + " dígitos hexadecimales.");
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
