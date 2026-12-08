public class CFB {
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

    byte[] resultado = new byte[datos.length];
    byte[] anterior = iv.clone();
    // El bloque cifrado anterior está en la salida al cifrar y en la entrada al descifrar.
    byte[] datosCifrados = cifrar ? resultado : datos;
    for (int inicio = 0; inicio < datos.length;) {
      byte[] flujo = cifrador.cifrarBloque(anterior);
      int longitud = Math.min(tamano, datos.length - inicio);
      for (int i = 0; i < longitud; i++) {
        resultado[inicio + i] = (byte) (datos[inicio + i] ^ flujo[i]);
      }
      if (longitud == tamano) {
        System.arraycopy(datosCifrados, inicio, anterior, 0, tamano);
      }
      inicio += longitud;
    }
    return resultado;
  }
}
