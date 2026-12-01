import java.util.Arrays;
import java.util.HexFormat;

public class PruebaAES {
  public static void main(String[] args) {
    if (!PruebaAES.class.desiredAssertionStatus()) {
      throw new IllegalStateException("Ejecuta la prueba con java -ea.");
    }

    // NIST FIPS 197 (2001), apéndice C.1.
    // https://nvlpubs.nist.gov/nistpubs/FIPS/NIST.FIPS.197.pdf
    HexFormat hex = HexFormat.of();
    byte[] llave = hex.parseHex("000102030405060708090a0b0c0d0e0f");
    byte[] original = hex.parseHex("00112233445566778899aabbccddeeff");
    byte[] cifrado = hex.parseHex("69c4e0d86a7b0430d8cdb78070b4c55a");
    CifradorBloque aes = new AES(llave);

    assert aes.tamanoBloque() == 16 : "Tamaño de bloque AES";
    assert Arrays.equals(aes.cifrarBloque(original), cifrado) : "Cifrado FIPS 197";
    assert Arrays.equals(aes.descifrarBloque(cifrado), original) : "Descifrado FIPS 197";
    System.out.println("AES: vector FIPS 197 correcto en ambos sentidos.");
  }
}
