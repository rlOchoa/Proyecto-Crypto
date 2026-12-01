import java.util.Arrays;
import java.util.HexFormat;

public class PruebaECB {
  public static void main(String[] args) {
    if (!PruebaECB.class.desiredAssertionStatus()) {
      throw new IllegalStateException("Ejecuta la prueba con java -ea.");
    }

    // NIST SP 800-38A, F.1.1 y F.1.2.
    // https://nvlpubs.nist.gov/nistpubs/legacy/sp/nistspecialpublication800-38a.pdf
    HexFormat hex = HexFormat.of();
    CifradorBloque aes = new AES(hex.parseHex("2b7e151628aed2a6abf7158809cf4f3c"));
    String original = "6bc1bee22e409f96e93d7e117393172a"
        + "ae2d8a571e03ac9c9eb76fac45af8e51"
        + "30c81c46a35ce411e5fbc1191a0a52ef"
        + "f69f2445df4f9b17ad2b417be66c3710";
    String cifrado = "3ad77bb40d7a3660a89ecaf32466ef97"
        + "f5d3d58503b9699de785895a96fdbaaf"
        + "43b1cd7f598ece23881b00e3ed030688"
        + "7b0c785e27e8ad3f8223207104725dd4";

    assert Arrays.equals(ECB.cifrar(hex.parseHex(original), aes), hex.parseHex(cifrado))
        : "Cifrado ECB de los cuatro bloques";
    assert Arrays.equals(ECB.descifrar(hex.parseHex(cifrado), aes), hex.parseHex(original))
        : "Descifrado ECB de los cuatro bloques";

    // El residuo a1b2c3 se conserva tal cual, según la regla del proyecto.
    byte[] originalConResiduo = hex.parseHex(original + "a1b2c3");
    byte[] cifradoConResiduo = ECB.cifrar(originalConResiduo, aes);
    assert Arrays.equals(cifradoConResiduo, hex.parseHex(cifrado + "a1b2c3"))
        : "Bloques cifrados y residuo intacto";
    assert Arrays.equals(ECB.descifrar(cifradoConResiduo, aes), originalConResiduo)
        : "Ida y vuelta con residuo";
    System.out.println("ECB: cuatro bloques NIST correctos en ambos sentidos y residuo intacto.");
  }
}
