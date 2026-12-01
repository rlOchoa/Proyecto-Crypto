import java.util.Arrays;

public class CBC {
  public static byte[] cifrar(byte[] datos, CifradorBloque cifrador, byte[] iv) {
    return transformar(datos, cifrador, iv, true);
  }

  public static byte[] descifrar(byte[] datos, CifradorBloque cifrador, byte[] iv) {
    return transformar(datos, cifrador, iv, false);
  }

  private static byte[] transformar(byte[] datos, CifradorBloque cifrador, byte[] iv, boolean cifrar) {
    int tamano = cifrador.tamanoBloque();
    if (iv == null || iv.length != tamano) {
      throw new IllegalArgumentException("El IV debe medir " + tamano + " bytes.");
    }

    byte[] resultado = datos.clone(); // Los bytes del residuo se conservan.
    // El bloque cifrado anterior está en la salida al cifrar y en la entrada al descifrar.
    byte[] datosCifrados = cifrar ? resultado : datos;
    for (int inicio = 0; inicio <= datos.length - tamano; inicio += tamano) {
      byte[] bloque = Arrays.copyOfRange(datos, inicio, inicio + tamano);
      byte[] anterior = inicio == 0 ? iv : datosCifrados;
      int posicionAnterior = inicio == 0 ? 0 : inicio - tamano;
      if (cifrar) {
        aplicarXor(bloque, anterior, posicionAnterior);
        bloque = cifrador.cifrarBloque(bloque);
      } else {
        bloque = cifrador.descifrarBloque(bloque);
        aplicarXor(bloque, anterior, posicionAnterior);
      }
      System.arraycopy(bloque, 0, resultado, inicio, tamano);
    }
    return resultado;
  }

  private static void aplicarXor(byte[] bloque, byte[] anterior, int posicionAnterior) {
    for (int i = 0; i < bloque.length; i++) {
      bloque[i] ^= anterior[posicionAnterior + i];
    }
  }
}
