import java.util.Arrays;

public class PruebaLlaves {
  public static void main(String[] args) {
    if (!PruebaLlaves.class.desiredAssertionStatus()) {
      throw new IllegalStateException("Ejecuta la prueba con java -ea.");
    }

    probarLongitudes();
    probarQueDifieren();
    probarHill();
    System.out.println("Llaves: longitudes de AES, DES e IV, dos generaciones distintas y 100 matrices de Hill válidas.");
  }

  private static void probarLongitudes() {
    assert Llaves.bytesAleatorios(16).length == 16 : "Llave AES de 16 bytes";
    assert Llaves.bytesAleatorios(8).length == 8 : "Llave DES de 8 bytes";
    // El IV mide un bloque: 16 en AES, 8 en DES y 3 en Hill.
    assert Llaves.bytesAleatorios(3).length == 3 : "IV de Hill de 3 bytes";
  }

  private static void probarQueDifieren() {
    // Con 8 bytes o más, la probabilidad de repetir es 2^-64 o menos.
    assert !Arrays.equals(Llaves.bytesAleatorios(16), Llaves.bytesAleatorios(16)) : "Dos llaves AES difieren";
    assert !Arrays.equals(Llaves.bytesAleatorios(8), Llaves.bytesAleatorios(8)) : "Dos llaves DES difieren";
    assert !Arrays.deepEquals(Llaves.matrizHill(), Llaves.matrizHill()) : "Dos matrices de Hill difieren";
  }

  private static void probarHill() {
    for (int i = 0; i < 100; i++) {
      // El constructor lanza excepción si la matriz no es 3×3, sale de 0–255 o no tiene inversa.
      CifradorBloque hill = new Hill(Llaves.matrizHill());
      byte[] bloque = Llaves.bytesAleatorios(3);
      assert Arrays.equals(hill.descifrarBloque(hill.cifrarBloque(bloque)), bloque)
          : "Hill descifra lo que cifra con la matriz " + i;
    }
  }
}
