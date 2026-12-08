import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

public class PruebaHill {
  private static final int[][] LLAVE = {{1, 2, 3}, {0, 3, 1}, {0, 1, 2}};

  public static void main(String[] args) throws Exception {
    if (!PruebaHill.class.desiredAssertionStatus()) {
      throw new IllegalStateException("Ejecuta la prueba con java -ea.");
    }

    probarBloque();
    probarIdaYVuelta();
    probarValidaciones();
    probarImagen();
    System.out.println("Hill: ejemplo a mano, ida y vuelta de bloques, validaciones e imagen 101 × 77 en ECB, CBC y CFB.");
  }

  private static void probarBloque() {
    // det(K) = 1 × (3 × 2 - 1 × 1) = 5.
    // El inverso de 5 es 205: 5 × 205 = 1025 = 4 × 256 + 1.
    // R: (1 × 200 + 2 × 100 + 3 × 50) mod 256 = (200 + 200 + 150) mod 256 = 38.
    // G: (0 × 200 + 3 × 100 + 1 × 50) mod 256 = (0 + 300 + 50) mod 256 = 94.
    // B: (0 × 200 + 1 × 100 + 2 × 50) mod 256 = (0 + 100 + 100) mod 256 = 200.
    byte[] original = {(byte) 200, 100, 50};
    byte[] cifrado = {38, 94, (byte) 200};
    int[][] llave = {{1, 2, 3}, {0, 3, 1}, {0, 1, 2}};
    CifradorBloque hill = new Hill(llave);

    assert hill.tamanoBloque() == 3 : "Tamaño de bloque Hill";
    assert Arrays.equals(hill.cifrarBloque(original), cifrado) : "Cifrado de bloque Hill";
    assert Arrays.equals(hill.descifrarBloque(cifrado), original) : "Descifrado de bloque Hill";

    llave[0][0] = 2;
    assert Arrays.equals(hill.cifrarBloque(original), cifrado) : "Hill conserva su propia llave";

    // Matriz del README, sin ceros, para que todos los cofactores cuenten.
    // R: 17 × 200 + 93 × 100 + 54 × 50 = 15400; 15400 mod 256 = 40.
    // G: 68 × 200 + 39 × 100 + 117 × 50 = 23350; 23350 mod 256 = 54.
    // B: 231 × 200 + 45 × 100 + 81 × 50 = 54750; 54750 mod 256 = 222.
    // det = 1644219; 1644219 mod 256 = 187 e inverso 115 (187 × 115 = 21505 = 84 × 256 + 1).
    CifradorBloque densa = new Hill(new int[][] {{17, 93, 54}, {68, 39, 117}, {231, 45, 81}});
    byte[] cifradoDensa = {40, 54, (byte) 222};
    assert Arrays.equals(densa.cifrarBloque(original), cifradoDensa) : "Cifrado con la matriz del README";
    assert Arrays.equals(densa.descifrarBloque(cifradoDensa), original) : "Descifrado con la matriz del README";

    // Intercambiar los renglones 1 y 2 intercambia R y G, y el determinante pasa a -1644219.
    // -1644219 mod 256 = 69 e inverso 141 (69 × 141 = 9729 = 38 × 256 + 1).
    CifradorBloque negativa = new Hill(new int[][] {{68, 39, 117}, {17, 93, 54}, {231, 45, 81}});
    byte[] cifradoNegativa = {54, 40, (byte) 222};
    assert Arrays.equals(negativa.cifrarBloque(original), cifradoNegativa) : "Cifrado con determinante negativo";
    assert Arrays.equals(negativa.descifrarBloque(cifradoNegativa), original) : "Descifrado con determinante negativo";
  }

  private static void probarIdaYVuelta() {
    CifradorBloque hill = new Hill(LLAVE);
    for (int i = 0; i < 256; i++) {
      byte[] bloque = {(byte) i, (byte) (i + 53), (byte) (255 - i)};
      assert Arrays.equals(hill.descifrarBloque(hill.cifrarBloque(bloque)), bloque)
          : "Ida y vuelta Hill para el bloque " + i;
    }
  }

  private static void probarValidaciones() {
    try {
      new Hill(new int[][] {{2, 0, 0}, {0, 1, 0}, {0, 0, 1}});
      assert false : "Hill debe rechazar un determinante par";
    } catch (IllegalArgumentException esperado) {
      assert esperado.getMessage().contains("módulo 256") : "Mensaje de matriz sin inversa";
    }

    for (int valor : new int[] {-1, 256}) {
      try {
        new Hill(new int[][] {{1, valor, 0}, {0, 1, 0}, {0, 0, 1}});
        assert false : "Hill debe rechazar coeficientes fuera del intervalo 0 a 255";
      } catch (IllegalArgumentException esperado) {
        assert esperado.getMessage().contains("0 a 255") : "Mensaje de coeficiente fuera de rango";
      }
    }
  }

  private static void probarImagen() throws Exception {
    BufferedImage original = Imagenes.leer(Path.of("ejemplos/residuo-101x77.png"));
    assert original.getWidth() == 101 && original.getHeight() == 77 : "Dimensiones del ejemplo";
    byte[] datos = Imagenes.extraerRGB(original);
    CifradorBloque hill = new Hill(LLAVE);
    byte[] iv = {0x12, 0x34, 0x56};
    Path carpeta = Files.createTempDirectory("prueba-hill-imagen-");
    Path cifrada = carpeta.resolve("cifrada.png");
    Path recuperada = carpeta.resolve("recuperada.png");
    try {
      for (String modo : new String[] {"ECB", "CBC", "CFB"}) {
        byte[] cifrado = switch (modo) {
          case "ECB" -> ECB.cifrar(datos, hill);
          case "CBC" -> CBC.cifrar(datos, hill, iv);
          case "CFB" -> CFB.cifrar(datos, hill, iv);
          default -> throw new AssertionError(modo);
        };
        Imagenes.guardar(cifrada, 101, 77, cifrado);
        BufferedImage imagenCifrada = Imagenes.leer(cifrada);
        assert imagenCifrada.getWidth() == 101 && imagenCifrada.getHeight() == 77
            : modo + " conserva las dimensiones al cifrar";
        assert (imagenCifrada.getRGB(100, 76) & 0xffffff) != (original.getRGB(100, 76) & 0xffffff)
            : modo + " cambia el último píxel del ejemplo";

        byte[] rgbCifrado = Imagenes.extraerRGB(imagenCifrada);
        byte[] descifrado = switch (modo) {
          case "ECB" -> ECB.descifrar(rgbCifrado, hill);
          case "CBC" -> CBC.descifrar(rgbCifrado, hill, iv);
          case "CFB" -> CFB.descifrar(rgbCifrado, hill, iv);
          default -> throw new AssertionError(modo);
        };
        Imagenes.guardar(recuperada, 101, 77, descifrado);
        BufferedImage resultado = Imagenes.leer(recuperada);
        assert resultado.getWidth() == 101 && resultado.getHeight() == 77
            : modo + " conserva las dimensiones al descifrar";
        assert Arrays.equals(Imagenes.extraerRGB(resultado), datos) : modo + " recupera los píxeles RGB";
      }
    } finally {
      Files.deleteIfExists(recuperada);
      Files.deleteIfExists(cifrada);
      Files.delete(carpeta);
    }
  }
}
