import java.util.Arrays;

public class ECB {
  public static byte[] cifrar(byte[] datos, CifradorBloque cifrador) {
    return transformar(datos, cifrador, true);
  }

  public static byte[] descifrar(byte[] datos, CifradorBloque cifrador) {
    return transformar(datos, cifrador, false);
  }

  private static byte[] transformar(byte[] datos, CifradorBloque cifrador, boolean cifrar) {
    int tamano = cifrador.tamanoBloque();
    byte[] resultado = datos.clone(); // Los bytes del residuo se conservan.
    for (int inicio = 0; inicio <= datos.length - tamano; inicio += tamano) {
      byte[] bloque = Arrays.copyOfRange(datos, inicio, inicio + tamano);
      byte[] transformado = cifrar ? cifrador.cifrarBloque(bloque) : cifrador.descifrarBloque(bloque);
      System.arraycopy(transformado, 0, resultado, inicio, tamano);
    }
    return resultado;
  }
}
