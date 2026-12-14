import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HexFormat;

public class PruebaSHA256 {
  public static void main(String[] args) throws Exception {
    if (!PruebaSHA256.class.desiredAssertionStatus()) {
      throw new IllegalStateException("Ejecuta la prueba con java -ea.");
    }

    // NIST CAVP, SHA256ShortMsg.rsp (Len = 0).
    // https://csrc.nist.gov/CSRC/media/Projects/Cryptographic-Algorithm-Validation-Program/documents/shs/shabytetestvectors.zip
    comprobarVector("", "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855");

    // Ejemplos de NIST con valores intermedios, mensajes de uno y dos bloques.
    // https://csrc.nist.gov/CSRC/media/Projects/Cryptographic-Standards-and-Guidelines/documents/examples/SHA256.pdf
    comprobarVector("abc", "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad");
    comprobarVector("abcdbcdecdefdefgefghfghighijhijkijkljklmklmnlmnomnopnopq",
        "248d6a61d20638b8e5c026930c3e6039a33ce45964ff2167f6ecedd419db06c1");

    // NIST, datos adicionales de SHA-256 sin valores intermedios.
    // https://csrc.nist.gov/CSRC/media/Projects/Cryptographic-Standards-and-Guidelines/documents/examples/SHA2_Additional.pdf
    // #3: 55 bytes en cero. Es lo máximo que cabe con el relleno en un solo bloque.
    comprobarVector("\0".repeat(55),
        "02779466cdec163811d078815c633f21901413081449002f24aa3e80f0b88ef7");
    // #7: 1000 bytes en cero. Pasa por varios bloques completos antes del relleno.
    comprobarVector("\0".repeat(1000),
        "541b3e9daa09b20bf85fa273e5cbd3e80185aa4ec298e765db87742b70138a53");

    byte[] rgb = Imagenes.extraerRGB(Imagenes.leer(Path.of("ejemplos/residuo-101x77.png")));
    // Llave e IV de NIST SP 800-38A, F.2.1.
    HexFormat hex = HexFormat.of();
    CifradorBloque aes = new AES(hex.parseHex("2b7e151628aed2a6abf7158809cf4f3c"));
    byte[] iv = hex.parseHex("000102030405060708090a0b0c0d0e0f");
    byte[] cifrado = CBC.cifrar(rgb, aes, iv);
    byte[] recuperado = CBC.descifrar(cifrado, aes, iv);
    String hashOriginal = SHA256.hexadecimal(rgb);
    assert hashOriginal.equals(SHA256.hexadecimal(recuperado)) : "Hash de los RGB recuperados";
    assert !hashOriginal.equals(SHA256.hexadecimal(cifrado)) : "Hash de los RGB cifrados";

    System.out.println("SHA-256: cinco vectores NIST correctos y hash RGB recuperado con AES-CBC.");
  }

  private static void comprobarVector(String mensaje, String esperado) {
    byte[] datos = mensaje.getBytes(StandardCharsets.US_ASCII);
    byte[] copia = datos.clone();
    assert Arrays.equals(SHA256.calcular(datos), HexFormat.of().parseHex(esperado))
        : "Hash en bytes para el mensaje de " + datos.length + " bytes";
    assert SHA256.hexadecimal(datos).equals(esperado)
        : "Hash hexadecimal para el mensaje de " + datos.length + " bytes";
    assert Arrays.equals(datos, copia) : "La entrada se conserva";
  }
}
