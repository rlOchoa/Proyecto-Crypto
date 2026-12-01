public class AES implements CifradorBloque {
  private static final int TAMANO_BLOQUE = 16;
  private static final int RONDAS = 10;

  private static final int[] CAJA_S = new int[256];
  private static final int[] CAJA_S_INVERSA = new int[256];
  private static final int[] MEZCLA = {2, 3, 1, 1};
  private static final int[] MEZCLA_INVERSA = {14, 11, 13, 9};

  static {
    for (int valor = 0; valor < CAJA_S.length; valor++) {
      int inverso = inversoCampo(valor);
      int sustituto = inverso ^ 0x63;
      for (int giro = 1; giro <= 4; giro++) {
        sustituto ^= ((inverso << giro) | (inverso >>> (8 - giro))) & 0xff;
      }
      CAJA_S[valor] = sustituto;
      CAJA_S_INVERSA[sustituto] = valor;
    }
  }

  private final byte[] llavesRonda;

  public AES(byte[] llave) {
    if (llave == null || llave.length != TAMANO_BLOQUE) {
      throw new IllegalArgumentException("AES-128 requiere una llave de 16 bytes.");
    }
    llavesRonda = expandirLlave(llave);
  }

  @Override
  public int tamanoBloque() {
    return TAMANO_BLOQUE;
  }

  @Override
  public byte[] cifrarBloque(byte[] bloque) {
    byte[] estado = copiarBloque(bloque);
    sumarLlaveRonda(estado, 0);
    for (int ronda = 1; ronda < RONDAS; ronda++) {
      sustituirBytes(estado, CAJA_S);
      desplazarRenglones(estado, 1);
      mezclarColumnas(estado, MEZCLA);
      sumarLlaveRonda(estado, ronda);
    }
    sustituirBytes(estado, CAJA_S);
    desplazarRenglones(estado, 1);
    sumarLlaveRonda(estado, RONDAS);
    return estado;
  }

  @Override
  public byte[] descifrarBloque(byte[] bloque) {
    byte[] estado = copiarBloque(bloque);
    sumarLlaveRonda(estado, RONDAS);
    for (int ronda = RONDAS - 1; ronda > 0; ronda--) {
      desplazarRenglones(estado, -1);
      sustituirBytes(estado, CAJA_S_INVERSA);
      sumarLlaveRonda(estado, ronda);
      mezclarColumnas(estado, MEZCLA_INVERSA);
    }
    desplazarRenglones(estado, -1);
    sustituirBytes(estado, CAJA_S_INVERSA);
    sumarLlaveRonda(estado, 0);
    return estado;
  }

  private static byte[] copiarBloque(byte[] bloque) {
    if (bloque == null || bloque.length != TAMANO_BLOQUE) {
      throw new IllegalArgumentException("Cada bloque AES debe tener 16 bytes.");
    }
    return bloque.clone();
  }

  private static byte[] expandirLlave(byte[] llave) {
    byte[] expansion = new byte[TAMANO_BLOQUE * (RONDAS + 1)];
    System.arraycopy(llave, 0, expansion, 0, llave.length);
    int constanteRonda = 1;
    byte[] palabra = new byte[4];
    for (int inicio = TAMANO_BLOQUE; inicio < expansion.length; inicio += 4) {
      System.arraycopy(expansion, inicio - 4, palabra, 0, 4);
      if (inicio % TAMANO_BLOQUE == 0) {
        // RotWord, SubWord y Rcon al empezar cada llave de ronda.
        byte primero = palabra[0];
        for (int i = 0; i < 3; i++) {
          palabra[i] = (byte) CAJA_S[palabra[i + 1] & 0xff];
        }
        palabra[3] = (byte) CAJA_S[primero & 0xff];
        palabra[0] = (byte) (palabra[0] ^ constanteRonda);
        constanteRonda = multiplicarCampo(constanteRonda, 2);
      }
      for (int i = 0; i < 4; i++) {
        expansion[inicio + i] = (byte) (expansion[inicio - TAMANO_BLOQUE + i] ^ palabra[i]);
      }
    }
    return expansion;
  }

  private void sumarLlaveRonda(byte[] estado, int ronda) {
    int inicio = TAMANO_BLOQUE * ronda;
    for (int i = 0; i < estado.length; i++) {
      estado[i] ^= llavesRonda[inicio + i];
    }
  }

  private static void sustituirBytes(byte[] estado, int[] caja) {
    for (int i = 0; i < estado.length; i++) {
      estado[i] = (byte) caja[estado[i] & 0xff];
    }
  }

  private static void desplazarRenglones(byte[] estado, int sentido) {
    // El estado se guarda por columnas: índice = 4 * columna + renglón.
    byte[] anterior = estado.clone();
    for (int renglon = 1; renglon < 4; renglon++) {
      for (int columna = 0; columna < 4; columna++) {
        int origen = (columna + sentido * renglon + 4) % 4;
        estado[4 * columna + renglon] = anterior[4 * origen + renglon];
      }
    }
  }

  private static void mezclarColumnas(byte[] estado, int[] coeficientes) {
    byte[] anterior = estado.clone();
    for (int inicio = 0; inicio < estado.length; inicio += 4) {
      for (int renglon = 0; renglon < 4; renglon++) {
        int mezcla = 0;
        for (int i = 0; i < 4; i++) {
          int coeficiente = coeficientes[(i - renglon + 4) % 4];
          mezcla ^= multiplicarCampo(anterior[inicio + i] & 0xff, coeficiente);
        }
        estado[inicio + renglon] = (byte) mezcla;
      }
    }
  }

  private static int multiplicarCampo(int a, int b) {
    int producto = 0;
    while (b != 0) {
      if ((b & 1) != 0) {
        producto ^= a;
      }
      a <<= 1;
      if ((a & 0x100) != 0) {
        a ^= 0x11b; // Reducción por el polinomio de AES.
      }
      b >>>= 1;
    }
    return producto;
  }

  private static int inversoCampo(int valor) {
    // En GF(2^8), a^254 da el inverso para a distinto de cero.
    int inverso = 1;
    for (int exponente = 254; exponente != 0; exponente >>>= 1) {
      if ((exponente & 1) != 0) {
        inverso = multiplicarCampo(inverso, valor);
      }
      valor = multiplicarCampo(valor, valor);
    }
    return inverso;
  }
}
