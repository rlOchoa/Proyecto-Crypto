public class DES implements CifradorBloque {
  private static final int TAMANO_BLOQUE = 8;
  private static final int RONDAS = 16;

  private static final int[] PERMUTACION_INICIAL = {
      58, 50, 42, 34, 26, 18, 10, 2,
      60, 52, 44, 36, 28, 20, 12, 4,
      62, 54, 46, 38, 30, 22, 14, 6,
      64, 56, 48, 40, 32, 24, 16, 8,
      57, 49, 41, 33, 25, 17, 9, 1,
      59, 51, 43, 35, 27, 19, 11, 3,
      61, 53, 45, 37, 29, 21, 13, 5,
      63, 55, 47, 39, 31, 23, 15, 7
  };

  private static final int[] PERMUTACION_FINAL = {
      40, 8, 48, 16, 56, 24, 64, 32,
      39, 7, 47, 15, 55, 23, 63, 31,
      38, 6, 46, 14, 54, 22, 62, 30,
      37, 5, 45, 13, 53, 21, 61, 29,
      36, 4, 44, 12, 52, 20, 60, 28,
      35, 3, 43, 11, 51, 19, 59, 27,
      34, 2, 42, 10, 50, 18, 58, 26,
      33, 1, 41, 9, 49, 17, 57, 25
  };

  private static final int[] PC1 = {
      57, 49, 41, 33, 25, 17, 9,
      1, 58, 50, 42, 34, 26, 18,
      10, 2, 59, 51, 43, 35, 27,
      19, 11, 3, 60, 52, 44, 36,
      63, 55, 47, 39, 31, 23, 15,
      7, 62, 54, 46, 38, 30, 22,
      14, 6, 61, 53, 45, 37, 29,
      21, 13, 5, 28, 20, 12, 4
  };

  private static final int[] PC2 = {
      14, 17, 11, 24, 1, 5,
      3, 28, 15, 6, 21, 10,
      23, 19, 12, 4, 26, 8,
      16, 7, 27, 20, 13, 2,
      41, 52, 31, 37, 47, 55,
      30, 40, 51, 45, 33, 48,
      44, 49, 39, 56, 34, 53,
      46, 42, 50, 36, 29, 32
  };

  private static final int[] ROTACIONES = {
      1, 1, 2, 2, 2, 2, 2, 2,
      1, 2, 2, 2, 2, 2, 2, 1
  };

  private static final int[] EXPANSION = {
      32, 1, 2, 3, 4, 5,
      4, 5, 6, 7, 8, 9,
      8, 9, 10, 11, 12, 13,
      12, 13, 14, 15, 16, 17,
      16, 17, 18, 19, 20, 21,
      20, 21, 22, 23, 24, 25,
      24, 25, 26, 27, 28, 29,
      28, 29, 30, 31, 32, 1
  };

  private static final int[] PERMUTACION_P = {
      16, 7, 20, 21,
      29, 12, 28, 17,
      1, 15, 23, 26,
      5, 18, 31, 10,
      2, 8, 24, 14,
      32, 27, 3, 9,
      19, 13, 30, 6,
      22, 11, 4, 25
  };

  private static final int[][] CAJAS_S = {
      {
          14, 4, 13, 1, 2, 15, 11, 8, 3, 10, 6, 12, 5, 9, 0, 7,
          0, 15, 7, 4, 14, 2, 13, 1, 10, 6, 12, 11, 9, 5, 3, 8,
          4, 1, 14, 8, 13, 6, 2, 11, 15, 12, 9, 7, 3, 10, 5, 0,
          15, 12, 8, 2, 4, 9, 1, 7, 5, 11, 3, 14, 10, 0, 6, 13
      },
      {
          15, 1, 8, 14, 6, 11, 3, 4, 9, 7, 2, 13, 12, 0, 5, 10,
          3, 13, 4, 7, 15, 2, 8, 14, 12, 0, 1, 10, 6, 9, 11, 5,
          0, 14, 7, 11, 10, 4, 13, 1, 5, 8, 12, 6, 9, 3, 2, 15,
          13, 8, 10, 1, 3, 15, 4, 2, 11, 6, 7, 12, 0, 5, 14, 9
      },
      {
          10, 0, 9, 14, 6, 3, 15, 5, 1, 13, 12, 7, 11, 4, 2, 8,
          13, 7, 0, 9, 3, 4, 6, 10, 2, 8, 5, 14, 12, 11, 15, 1,
          13, 6, 4, 9, 8, 15, 3, 0, 11, 1, 2, 12, 5, 10, 14, 7,
          1, 10, 13, 0, 6, 9, 8, 7, 4, 15, 14, 3, 11, 5, 2, 12
      },
      {
          7, 13, 14, 3, 0, 6, 9, 10, 1, 2, 8, 5, 11, 12, 4, 15,
          13, 8, 11, 5, 6, 15, 0, 3, 4, 7, 2, 12, 1, 10, 14, 9,
          10, 6, 9, 0, 12, 11, 7, 13, 15, 1, 3, 14, 5, 2, 8, 4,
          3, 15, 0, 6, 10, 1, 13, 8, 9, 4, 5, 11, 12, 7, 2, 14
      },
      {
          2, 12, 4, 1, 7, 10, 11, 6, 8, 5, 3, 15, 13, 0, 14, 9,
          14, 11, 2, 12, 4, 7, 13, 1, 5, 0, 15, 10, 3, 9, 8, 6,
          4, 2, 1, 11, 10, 13, 7, 8, 15, 9, 12, 5, 6, 3, 0, 14,
          11, 8, 12, 7, 1, 14, 2, 13, 6, 15, 0, 9, 10, 4, 5, 3
      },
      {
          12, 1, 10, 15, 9, 2, 6, 8, 0, 13, 3, 4, 14, 7, 5, 11,
          10, 15, 4, 2, 7, 12, 9, 5, 6, 1, 13, 14, 0, 11, 3, 8,
          9, 14, 15, 5, 2, 8, 12, 3, 7, 0, 4, 10, 1, 13, 11, 6,
          4, 3, 2, 12, 9, 5, 15, 10, 11, 14, 1, 7, 6, 0, 8, 13
      },
      {
          4, 11, 2, 14, 15, 0, 8, 13, 3, 12, 9, 7, 5, 10, 6, 1,
          13, 0, 11, 7, 4, 9, 1, 10, 14, 3, 5, 12, 2, 15, 8, 6,
          1, 4, 11, 13, 12, 3, 7, 14, 10, 15, 6, 8, 0, 5, 9, 2,
          6, 11, 13, 8, 1, 4, 10, 7, 9, 5, 0, 15, 14, 2, 3, 12
      },
      {
          13, 2, 8, 4, 6, 15, 11, 1, 10, 9, 3, 14, 5, 0, 12, 7,
          1, 15, 13, 8, 10, 3, 7, 4, 12, 5, 6, 11, 0, 14, 9, 2,
          7, 11, 4, 1, 9, 12, 14, 2, 0, 6, 10, 13, 15, 3, 5, 8,
          2, 1, 14, 7, 4, 10, 8, 13, 15, 12, 9, 0, 3, 5, 6, 11
      }
  };

  private final long[] subllaves;

  public DES(byte[] llave) {
    if (llave == null || llave.length != TAMANO_BLOQUE) {
      throw new IllegalArgumentException("DES requiere una llave de 8 bytes.");
    }
    subllaves = generarSubllaves(bytesALong(llave));
  }

  @Override
  public int tamanoBloque() {
    return TAMANO_BLOQUE;
  }

  @Override
  public byte[] cifrarBloque(byte[] bloque) {
    return procesarBloque(bloque, true);
  }

  @Override
  public byte[] descifrarBloque(byte[] bloque) {
    return procesarBloque(bloque, false);
  }

  private byte[] procesarBloque(byte[] bloque, boolean cifrar) {
    if (bloque == null || bloque.length != TAMANO_BLOQUE) {
      throw new IllegalArgumentException("Cada bloque DES debe tener 8 bytes.");
    }

    long permutado = permutar(bytesALong(bloque), 64, PERMUTACION_INICIAL);
    int izquierda = (int) (permutado >>> 32);
    int derecha = (int) permutado;

    for (int ronda = 0; ronda < RONDAS; ronda++) {
      long subllave = subllaves[cifrar ? ronda : (RONDAS - 1 - ronda)];
      int siguienteDerecha = izquierda ^ funcionFeistel(derecha, subllave);
      izquierda = derecha;
      derecha = siguienteDerecha;
    }

    // Al terminar las 16 rondas se invierten las mitades (R16 || L16) antes de FP.
    long combinado = (Integer.toUnsignedLong(derecha) << 32) | Integer.toUnsignedLong(izquierda);
    long salida = permutar(combinado, 64, PERMUTACION_FINAL);
    return longABytes(salida);
  }

  private static long[] generarSubllaves(long llave) {
    long reducida = permutar(llave, 64, PC1);
    int c = (int) (reducida >>> 28) & 0x0fffffff;
    int d = (int) (reducida & 0x0fffffffL);

    long[] resultado = new long[RONDAS];
    for (int ronda = 0; ronda < RONDAS; ronda++) {
      int giro = ROTACIONES[ronda];
      c = rotarIzquierda28(c, giro);
      d = rotarIzquierda28(d, giro);
      long combinada = (((long) c) << 28) | (d & 0x0fffffffL);
      resultado[ronda] = permutar(combinada, 56, PC2);
    }
    return resultado;
  }

  private static int funcionFeistel(int derecha, long subllave) {
    long expandido = permutar(Integer.toUnsignedLong(derecha), 32, EXPANSION);
    long mezclado = expandido ^ subllave;

    int sustituido = 0;
    for (int caja = 0; caja < 8; caja++) {
      int grupo = (int) ((mezclado >>> (42 - 6 * caja)) & 0x3f);
      int renglon = ((grupo & 0x20) >>> 4) | (grupo & 0x01);
      int columna = (grupo >>> 1) & 0x0f;
      sustituido = (sustituido << 4) | CAJAS_S[caja][renglon * 16 + columna];
    }

    return (int) permutar(Integer.toUnsignedLong(sustituido), 32, PERMUTACION_P);
  }

  private static int rotarIzquierda28(int mitad, int bits) {
    return ((mitad << bits) | (mitad >>> (28 - bits))) & 0x0fffffff;
  }

  private static long permutar(long valor, int anchoEntrada, int[] tabla) {
    long resultado = 0;
    for (int posicion : tabla) {
      resultado = (resultado << 1) | ((valor >>> (anchoEntrada - posicion)) & 1L);
    }
    return resultado;
  }

  private static long bytesALong(byte[] datos) {
    long valor = 0;
    for (int i = 0; i < TAMANO_BLOQUE; i++) {
      valor = (valor << 8) | (datos[i] & 0xffL);
    }
    return valor;
  }

  private static byte[] longABytes(long valor) {
    byte[] datos = new byte[TAMANO_BLOQUE];
    for (int i = TAMANO_BLOQUE - 1; i >= 0; i--) {
      datos[i] = (byte) valor;
      valor >>>= 8;
    }
    return datos;
  }
}
