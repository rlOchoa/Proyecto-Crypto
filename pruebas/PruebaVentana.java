import java.math.BigInteger;
import java.nio.file.Path;
import java.util.Arrays;

public class PruebaVentana {
  public static void main(String[] args) throws Exception {
    if (!PruebaVentana.class.desiredAssertionStatus()) {
      throw new IllegalStateException("Ejecuta la prueba con java -ea.");
    }

    probarHex();
    probarHill();
    probarRSA();
    probarModos();
    probarPixelesDiferentes();
    System.out.println("Ventana: hex, matriz Hill, RSA, 9 combinaciones de cifrado y conteo de píxeles verificados.");
  }

  private static void probarHex() {
    assert Arrays.equals(Ventana.leerHex("  00ab  ", 4, "IV"), new byte[] {0, (byte) 0xab})
        : "Hexadecimal válido con espacios en los extremos";
    assert Arrays.equals(Ventana.leerHex("A1FE", 4, "IV"), new byte[] {(byte) 0xa1, (byte) 0xfe})
        : "Hexadecimal en mayúsculas";
    esperarError(() -> Ventana.leerHex("001", 4, "IV"), "IV: escribe 4 dígitos hexadecimales.");
    esperarError(() -> Ventana.leerHex("00G1", 4, "IV"), "IV: escribe 4 dígitos hexadecimales.");
  }

  private static void probarHill() {
    Hill hill = Ventana.leerHill(new String[] {"17 93 54", "  68  39 117  ", "231 45 81"});
    assert Arrays.equals(hill.cifrarBloque(new byte[] {1, 0, 0}), new byte[] {17, 68, (byte) 231})
        : "La matriz conserva el orden de los renglones";
    esperarError(() -> Ventana.leerHill(new String[] {"17 93 54", "68 256 117", "231 45 81"}), "Renglón 2");
    esperarError(() -> Ventana.leerHill(new String[] {"17 93 54", "68 39 117", "231 45"}), "Renglón 3");
    esperarError(() -> Ventana.leerHill(new String[] {"17 a 54", "68 39 117", "231 45 81"}), "Renglón 1");
    esperarError(() -> Ventana.leerHill(new String[] {"2 0 0", "0 1 0", "0 0 1"}),
        "La matriz no tiene inversa módulo 256 porque su determinante es par.");
  }

  private static void probarRSA() throws Exception {
    RSA rsa = Ventana.leerRSA("61", " 53 ", "17");
    assert rsa.n().equals(BigInteger.valueOf(3233));
    assert rsa.e().equals(BigInteger.valueOf(17));
    assert rsa.d().equals(BigInteger.valueOf(2753));
    esperarError(() -> Ventana.leerRSA("x", "53", "17"), "p: escribe un entero.");
    esperarError(() -> Ventana.leerRSA("61", "x", "17"), "q: escribe un entero.");
    esperarError(() -> Ventana.leerRSA("61", "53", "x"), "e: escribe un entero.");
    esperarError(() -> Ventana.leerRSA("62", "53", "17"), "p = 62 no es primo.");

    byte[] original = Imagenes.extraerRGB(Imagenes.leer(Path.of("ejemplos/residuo-101x77.png")));
    RSA.Archivo archivo = new RSA.Archivo(101, 77, rsa.cifrar(original));
    assert Arrays.equals(original, Ventana.descifrarRSA(rsa, archivo)) : "RSA recupera los RGB originales";
    RSA otra = Ventana.leerRSA("65537", "65539", "17");
    esperarError(() -> Ventana.descifrarRSA(otra, archivo), "no coinciden. Escribe p, q y e");
  }

  private static void probarModos() throws Exception {
    byte[] original = Imagenes.extraerRGB(Imagenes.leer(Path.of("ejemplos/residuo-101x77.png")));
    CifradorBloque[] cifradores = {
        new AES(new byte[16]), new DES(new byte[8]),
        new Hill(new int[][] {{17, 93, 54}, {68, 39, 117}, {231, 45, 81}})
    };
    for (CifradorBloque cifrador : cifradores) {
      byte[] iv = new byte[cifrador.tamanoBloque()];
      Arrays.fill(iv, (byte) 0xa5);
      probarModo("ECB", original, cifrador, null, ECB.cifrar(original, cifrador));
      probarModo("CBC", original, cifrador, iv, CBC.cifrar(original, cifrador, iv));
      probarModo("CFB", original, cifrador, iv, CFB.cifrar(original, cifrador, iv));
    }
  }

  private static void probarModo(String modo, byte[] original, CifradorBloque cifrador, byte[] iv,
                                 byte[] esperado) {
    String combinacion = cifrador.getClass().getSimpleName() + " " + modo;
    byte[] cifrada = Ventana.aplicarModo(modo, true, original, cifrador, iv);
    assert Arrays.equals(cifrada, esperado) : combinacion + " usa el modo seleccionado";
    byte[] recuperada = Ventana.aplicarModo(modo, false, cifrada, cifrador, iv);
    assert Arrays.equals(original, recuperada) : combinacion + " recupera los RGB originales";
  }

  private static void probarPixelesDiferentes() {
    byte[] original = {1, 2, 3, 4, 5, 6, 7, 8, 9};
    assert Ventana.contarDiferentes(original, original.clone()) == 0 : "Píxeles iguales";
    assert Ventana.contarDiferentes(original, new byte[] {1, 2, 0, 0, 5, 6, 7, 8, 9}) == 2
        : "Dos cambios en píxeles distintos";
    assert Ventana.contarDiferentes(original, new byte[] {1, 2, 3, 4, 5, 6, 7, 0, 0}) == 1
        : "Dos cambios en el mismo píxel";
  }

  private static void esperarError(Runnable accion, String mensaje) {
    try {
      accion.run();
      assert false : "Se esperaba IllegalArgumentException con el mensaje " + mensaje;
    } catch (IllegalArgumentException error) {
      assert error.getMessage().contains(mensaje) : error.getMessage();
    }
  }
}
