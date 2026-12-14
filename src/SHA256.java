import java.nio.ByteBuffer;
import java.util.HexFormat;

public final class SHA256 {
  private static final int TAMANO_BLOQUE = 64;

  // FIPS 180-4, sección 5.3.3.
  private static final int[] ESTADO_INICIAL = {
      0x6a09e667, 0xbb67ae85, 0x3c6ef372, 0xa54ff53a,
      0x510e527f, 0x9b05688c, 0x1f83d9ab, 0x5be0cd19
  };

  // FIPS 180-4, sección 4.2.2.
  private static final int[] CONSTANTES_RONDA = {
      0x428a2f98, 0x71374491, 0xb5c0fbcf, 0xe9b5dba5, 0x3956c25b, 0x59f111f1, 0x923f82a4, 0xab1c5ed5,
      0xd807aa98, 0x12835b01, 0x243185be, 0x550c7dc3, 0x72be5d74, 0x80deb1fe, 0x9bdc06a7, 0xc19bf174,
      0xe49b69c1, 0xefbe4786, 0x0fc19dc6, 0x240ca1cc, 0x2de92c6f, 0x4a7484aa, 0x5cb0a9dc, 0x76f988da,
      0x983e5152, 0xa831c66d, 0xb00327c8, 0xbf597fc7, 0xc6e00bf3, 0xd5a79147, 0x06ca6351, 0x14292967,
      0x27b70a85, 0x2e1b2138, 0x4d2c6dfc, 0x53380d13, 0x650a7354, 0x766a0abb, 0x81c2c92e, 0x92722c85,
      0xa2bfe8a1, 0xa81a664b, 0xc24b8b70, 0xc76c51a3, 0xd192e819, 0xd6990624, 0xf40e3585, 0x106aa070,
      0x19a4c116, 0x1e376c08, 0x2748774c, 0x34b0bcb5, 0x391c0cb3, 0x4ed8aa4a, 0x5b9cca4f, 0x682e6ff3,
      0x748f82ee, 0x78a5636f, 0x84c87814, 0x8cc70208, 0x90befffa, 0xa4506ceb, 0xbef9a3f7, 0xc67178f2
  };

  private SHA256() {
  }

  public static byte[] calcular(byte[] datos) {
    int[] estado = ESTADO_INICIAL.clone();
    int[] palabras = new int[CONSTANTES_RONDA.length];
    ByteBuffer entrada = ByteBuffer.wrap(datos);
    while (entrada.remaining() >= TAMANO_BLOQUE) {
      procesarBloque(entrada, palabras, estado);
    }
    ByteBuffer finalRelleno = rellenar(entrada, datos.length * 8L);
    while (finalRelleno.hasRemaining()) {
      procesarBloque(finalRelleno, palabras, estado);
    }

    ByteBuffer salida = ByteBuffer.allocate(estado.length * Integer.BYTES);
    for (int palabra : estado) {
      salida.putInt(palabra);
    }
    return salida.array();
  }

  public static String hexadecimal(byte[] datos) {
    return HexFormat.of().formatHex(calcular(datos));
  }

  private static ByteBuffer rellenar(ByteBuffer entrada, long longitudBits) {
    int bytesNecesarios = entrada.remaining() + 1 + Long.BYTES;
    int tamano = bytesNecesarios <= TAMANO_BLOQUE ? TAMANO_BLOQUE : 2 * TAMANO_BLOQUE;
    ByteBuffer relleno = ByteBuffer.allocate(tamano);
    relleno.put(entrada);
    relleno.put((byte) 0x80);
    relleno.putLong(tamano - Long.BYTES, longitudBits);
    return relleno.rewind();
  }

  private static void expandirPalabras(ByteBuffer entrada, int[] palabras) {
    for (int i = 0; i < TAMANO_BLOQUE / Integer.BYTES; i++) {
      palabras[i] = entrada.getInt();
    }
    for (int i = TAMANO_BLOQUE / Integer.BYTES; i < palabras.length; i++) {
      int anterior15 = palabras[i - 15];
      int anterior2 = palabras[i - 2];
      int sigma0 = Integer.rotateRight(anterior15, 7) ^ Integer.rotateRight(anterior15, 18)
          ^ (anterior15 >>> 3);
      int sigma1 = Integer.rotateRight(anterior2, 17) ^ Integer.rotateRight(anterior2, 19)
          ^ (anterior2 >>> 10);
      palabras[i] = sigma1 + palabras[i - 7] + sigma0 + palabras[i - 16];
    }
  }

  private static void procesarBloque(ByteBuffer entrada, int[] palabras, int[] estado) {
    expandirPalabras(entrada, palabras);
    int a = estado[0];
    int b = estado[1];
    int c = estado[2];
    int d = estado[3];
    int e = estado[4];
    int f = estado[5];
    int g = estado[6];
    int h = estado[7];

    // Las sumas de int se reducen módulo 2^32.
    for (int i = 0; i < CONSTANTES_RONDA.length; i++) {
      int sigmaMayor1 = Integer.rotateRight(e, 6) ^ Integer.rotateRight(e, 11)
          ^ Integer.rotateRight(e, 25);
      int elegir = (e & f) ^ (~e & g);
      int temporal1 = h + sigmaMayor1 + elegir + CONSTANTES_RONDA[i] + palabras[i];
      int sigmaMayor0 = Integer.rotateRight(a, 2) ^ Integer.rotateRight(a, 13)
          ^ Integer.rotateRight(a, 22);
      int mayoria = (a & b) ^ (a & c) ^ (b & c);
      int temporal2 = sigmaMayor0 + mayoria;

      h = g;
      g = f;
      f = e;
      e = d + temporal1;
      d = c;
      c = b;
      b = a;
      a = temporal1 + temporal2;
    }

    estado[0] += a;
    estado[1] += b;
    estado[2] += c;
    estado[3] += d;
    estado[4] += e;
    estado[5] += f;
    estado[6] += g;
    estado[7] += h;
  }
}
