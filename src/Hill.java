public class Hill implements CifradorBloque {
  private static final int TAMANO_BLOQUE = 3;
  private static final int MODULO = 256;

  private final int[][] llave;
  private final int[][] inversa;

  public Hill(int[][] matriz) {
    if (matriz == null || matriz.length != TAMANO_BLOQUE) {
      throw new IllegalArgumentException("La llave de Hill debe ser una matriz 3 × 3.");
    }
    llave = new int[TAMANO_BLOQUE][TAMANO_BLOQUE];
    for (int r = 0; r < TAMANO_BLOQUE; r++) {
      if (matriz[r] == null || matriz[r].length != TAMANO_BLOQUE) {
        throw new IllegalArgumentException("La llave de Hill debe ser una matriz 3 × 3.");
      }
      for (int c = 0; c < TAMANO_BLOQUE; c++) {
        int valor = matriz[r][c];
        if (valor < 0 || valor >= MODULO) {
          throw new IllegalArgumentException("La matriz de Hill debe tener valores de 0 a 255.");
        }
        llave[r][c] = valor;
      }
    }

    inversa = adjunta(llave);
    // La primera columna de la adjunta contiene los cofactores del primer renglón.
    int determinante = 0;
    for (int c = 0; c < TAMANO_BLOQUE; c++) {
      determinante += llave[0][c] * inversa[c][0];
    }
    if (determinante % 2 == 0) {
      throw new IllegalArgumentException("La matriz no tiene inversa módulo 256 porque su determinante es par.");
    }

    int inverso = inversoMultiplicativo(determinante);
    for (int r = 0; r < TAMANO_BLOQUE; r++) {
      for (int c = 0; c < TAMANO_BLOQUE; c++) {
        inversa[r][c] = normalizar(inversa[r][c] * inverso);
      }
    }
  }

  @Override
  public int tamanoBloque() {
    return TAMANO_BLOQUE;
  }

  @Override
  public byte[] cifrarBloque(byte[] bloque) {
    return multiplicar(llave, bloque);
  }

  @Override
  public byte[] descifrarBloque(byte[] bloque) {
    return multiplicar(inversa, bloque);
  }

  private static byte[] multiplicar(int[][] matriz, byte[] bloque) {
    if (bloque == null || bloque.length != TAMANO_BLOQUE) {
      throw new IllegalArgumentException("El bloque de Hill debe medir 3 bytes.");
    }
    byte[] resultado = new byte[TAMANO_BLOQUE];
    for (int r = 0; r < TAMANO_BLOQUE; r++) {
      int suma = 0;
      for (int c = 0; c < TAMANO_BLOQUE; c++) {
        suma += matriz[r][c] * Byte.toUnsignedInt(bloque[c]);
      }
      resultado[r] = (byte) normalizar(suma);
    }
    return resultado;
  }

  private static int[][] adjunta(int[][] matriz) {
    int a = matriz[0][0], b = matriz[0][1], c = matriz[0][2];
    int d = matriz[1][0], e = matriz[1][1], f = matriz[1][2];
    int g = matriz[2][0], h = matriz[2][1], i = matriz[2][2];
    return new int[][] {
      {e * i - f * h, c * h - b * i, b * f - c * e},
      {f * g - d * i, a * i - c * g, c * d - a * f},
      {d * h - e * g, b * g - a * h, a * e - b * d}
    };
  }

  private static int inversoMultiplicativo(int determinante) {
    int r0 = MODULO;
    int r1 = normalizar(determinante);
    int t0 = 0;
    int t1 = 1;

    while (r1 != 0) {
      int q = r0 / r1;

      int temporal = r1;
      r1 = r0 - q * r1;
      r0 = temporal;

      temporal = t1;
      t1 = t0 - q * t1;
      t0 = temporal;
    }
    return normalizar(t0);
  }

  private static int normalizar(int valor) {
    return ((valor % MODULO) + MODULO) % MODULO;
  }
}
