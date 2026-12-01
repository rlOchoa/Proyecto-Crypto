import java.util.Arrays;
import java.util.HexFormat;

public class PruebaCBC {
  public static void main(String[] args) {
    if (!PruebaCBC.class.desiredAssertionStatus()) {
      throw new IllegalStateException("Ejecuta la prueba con java -ea.");
    }

    probarAES();
    probarCifradorDeTresBytes();
    System.out.println("CBC: cuatro bloques NIST en ambos sentidos, residuo intacto, IV validado y cifrador de tres bytes.");
  }

  private static void probarAES() {
    // NIST SP 800-38A, F.2.1 y F.2.2.
    // https://nvlpubs.nist.gov/nistpubs/legacy/sp/nistspecialpublication800-38a.pdf
    HexFormat hex = HexFormat.of();
    CifradorBloque aes = new AES(hex.parseHex("2b7e151628aed2a6abf7158809cf4f3c"));
    byte[] iv = hex.parseHex("000102030405060708090a0b0c0d0e0f");
    String original = "6bc1bee22e409f96e93d7e117393172a"
        + "ae2d8a571e03ac9c9eb76fac45af8e51"
        + "30c81c46a35ce411e5fbc1191a0a52ef"
        + "f69f2445df4f9b17ad2b417be66c3710";
    String cifrado = "7649abac8119b246cee98e9b12e9197d"
        + "5086cb9b507219ee95db113a917678b2"
        + "73bed6b8e3c1743b7116e69e22229516"
        + "3ff1caa1681fac09120eca307586e1a7";

    assert Arrays.equals(CBC.cifrar(hex.parseHex(original), aes, iv), hex.parseHex(cifrado))
        : "Cifrado CBC de los cuatro bloques";
    assert Arrays.equals(CBC.descifrar(hex.parseHex(cifrado), aes, iv), hex.parseHex(original))
        : "Descifrado CBC de los cuatro bloques";

    // El residuo a1b2c3 se conserva según la regla del proyecto.
    byte[] originalConResiduo = hex.parseHex(original + "a1b2c3");
    byte[] cifradoConResiduo = CBC.cifrar(originalConResiduo, aes, iv);
    assert Arrays.equals(cifradoConResiduo, hex.parseHex(cifrado + "a1b2c3"))
        : "Bloques cifrados y residuo intacto";
    assert Arrays.equals(CBC.descifrar(cifradoConResiduo, aes, iv), originalConResiduo)
        : "Ida y vuelta con residuo";

    try {
      CBC.cifrar(originalConResiduo, aes, new byte[15]);
      assert false : "El cifrado debe rechazar un IV corto";
    } catch (IllegalArgumentException esperado) {
      // El IV debe medir un bloque.
    }
    try {
      CBC.descifrar(cifradoConResiduo, aes, new byte[17]);
      assert false : "El descifrado debe rechazar un IV largo";
    } catch (IllegalArgumentException esperado) {
      // El IV debe medir un bloque.
    }
  }

  private static void probarCifradorDeTresBytes() {
    CifradorBloque cifrador = new CifradorDePrueba();
    byte[] iv = {1, 2, 3};
    byte[] original = {4, 5, 6, 7, 8, 9};
    // Cálculo a mano: (4, 5, 6) XOR (1, 2, 3) da (5, 7, 5); al sumar 1 da (6, 8, 6).
    // (7, 8, 9) XOR (6, 8, 6) da (1, 0, 15); al sumar 1 da (2, 1, 16).
    byte[] esperado = {6, 8, 6, 2, 1, 16};
    byte[] cifrado = CBC.cifrar(original, cifrador, iv);
    assert Arrays.equals(cifrado, esperado) : "Dos bloques de tres bytes encadenados";
    assert Arrays.equals(CBC.descifrar(cifrado, cifrador, iv), original)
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
      return new byte[] {(byte) (bloque[0] - 1), (byte) (bloque[1] - 1), (byte) (bloque[2] - 1)};
    }
  }
}
