import java.security.SecureRandom;

public class Llaves {
  private static final SecureRandom ALEATORIO = new SecureRandom();

  public static byte[] bytesAleatorios(int cantidad) {
    byte[] bytes = new byte[cantidad];
    ALEATORIO.nextBytes(bytes);
    return bytes;
  }

  public static int[][] matrizHill() {
    while (true) {
      int[][] matriz = new int[3][3];
      for (int[] renglon : matriz) {
        for (int c = 0; c < 3; c++) {
          renglon[c] = ALEATORIO.nextInt(256);
        }
      }
      try {
        // El constructor de Hill ya revisa el determinante; no se repite aquí.
        new Hill(matriz);
        return matriz;
      } catch (IllegalArgumentException determinantePar) {
        // Unas dos de cada tres matrices tienen determinante par; se sortea otra.
      }
    }
  }
}
