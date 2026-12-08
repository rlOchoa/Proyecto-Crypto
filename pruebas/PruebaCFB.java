import java.util.Arrays;
import java.util.HexFormat;

public class PruebaCFB {
  public static void main(String[] args) {
    if (!PruebaCFB.class.desiredAssertionStatus()) {
      throw new IllegalStateException("Ejecuta la prueba con java -ea.");
    }

    probarAES();
    probarCifradorDeTresBytes();
    System.out.println("CFB: cuatro bloques NIST en ambos sentidos, residuo cifrado, IV validado y cifrador de tres bytes.");
  }

  private static void probarAES() {
    // NIST SP 800-38A, F.3.13 y F.3.14.
    // https://nvlpubs.nist.gov/nistpubs/legacy/sp/nistspecialpublication800-38a.pdf
    HexFormat hex = HexFormat.of();
    CifradorBloque aes = new AES(hex.parseHex("2b7e151628aed2a6abf7158809cf4f3c"));
    byte[] iv = hex.parseHex("000102030405060708090a0b0c0d0e0f");
    byte[] original = hex.parseHex("6bc1bee22e409f96e93d7e117393172a"
        + "ae2d8a571e03ac9c9eb76fac45af8e51"
        + "30c81c46a35ce411e5fbc1191a0a52ef"
        + "f69f2445df4f9b17ad2b417be66c3710");
    byte[] esperado = hex.parseHex("3b3fd92eb72dad20333449f8e83cfb4a"
        + "c8a64537a0b3a93fcde3cdad9f1ce58b"
        + "26751f67a3cbb140b1808cf187a4f4df"
        + "c04b05357c5d1c0eeac4c66f9ff7f2e6");

    assert Arrays.equals(CFB.cifrar(original, aes, iv), esperado)
        : "Cifrado CFB de los cuatro bloques";
    assert Arrays.equals(CFB.descifrar(esperado, aes, iv), original)
        : "Descifrado CFB de los cuatro bloques";

    // Tres bloques completos y los primeros tres bytes del cuarto segmento de NIST.
    int inicioResiduo = 48;
    byte[] originalConResiduo = Arrays.copyOf(original, inicioResiduo + 3);
    byte[] cifradoConResiduo = CFB.cifrar(originalConResiduo, aes, iv);
    assert Arrays.equals(cifradoConResiduo, Arrays.copyOf(esperado, inicioResiduo + 3))
        : "Bloques completos y residuo coinciden con el prefijo del vector NIST";
    assert !Arrays.equals(cifradoConResiduo, inicioResiduo, cifradoConResiduo.length,
        originalConResiduo, inicioResiduo, originalConResiduo.length) : "El residuo debe cambiar";
    assert Arrays.equals(CFB.descifrar(cifradoConResiduo, aes, iv), originalConResiduo)
        : "Ida y vuelta con residuo";

    try {
      CFB.cifrar(original, aes, new byte[15]);
      assert false : "El cifrado debe rechazar un IV corto";
    } catch (IllegalArgumentException esperadoError) {
      // El IV debe medir un bloque.
    }
    try {
      CFB.descifrar(esperado, aes, new byte[17]);
      assert false : "El descifrado debe rechazar un IV largo";
    } catch (IllegalArgumentException esperadoError) {
      // El IV debe medir un bloque.
    }
  }

  private static void probarCifradorDeTresBytes() {
    CifradorBloque cifrador = new CifradorDePrueba();
    byte[] iv = {1, 2, 3};
    byte[] original = {4, 5, 6, 7, 8, 9, 10, 11};
    // Cálculo a mano: (4, 5, 6) XOR (2, 3, 4) da (6, 6, 2).
    // (7, 8, 9) XOR (7, 7, 3) da (0, 15, 10).
    // El residuo (10, 11) XOR (1, 16) da (11, 27).
    byte[] esperado = {6, 6, 2, 0, 15, 10, 11, 27};
    byte[] cifrado = CFB.cifrar(original, cifrador, iv);
    assert Arrays.equals(cifrado, esperado) : "Dos bloques de tres bytes y dos bytes de residuo";
    assert Arrays.equals(CFB.descifrar(cifrado, cifrador, iv), original)
        : "Ida y vuelta con un cifrador de tres bytes";
  }

  private static class CifradorDePrueba implements CifradorBloque {
    @Override
    public int tamanoBloque() {
      return 3;
    }

    @Override
    public byte[] cifrarBloque(byte[] bloque) {
      return new byte[] {(byte) (bloque[0] + 1), (byte) (bloque[1] + 1), (byte) (bloque[2] + 1)};
    }

    @Override
    public byte[] descifrarBloque(byte[] bloque) {
      throw new AssertionError("CFB usa cifrarBloque en ambos sentidos.");
    }
  }
}
