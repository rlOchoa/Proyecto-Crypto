import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HexFormat;
import javax.imageio.ImageIO;

public class PruebaDES {
  public static void main(String[] args) throws Exception {
    if (!PruebaDES.class.desiredAssertionStatus()) {
      throw new IllegalStateException("Ejecuta la prueba con java -ea.");
    }

    probarBloque();
    probarValidaciones();
    probarModos();
    probarImagen();
    System.out.println("DES: vectores de Grabbe y FIPS 81 en ambos sentidos, paridad, validaciones e imagen 101 × 77 en ECB, CBC y CFB.");
  }

  private static void probarBloque() {
    HexFormat hex = HexFormat.of();
    // J. Orlin Grabbe, "The DES Algorithm Illustrated".
    // https://www.orlingrabbe.com/des.htm
    byte[] llave = hex.parseHex("133457799bbcdff1");
    byte[] original = hex.parseHex("0123456789abcdef");
    byte[] cifrado = hex.parseHex("85e813540f0ab405");

    byte[] copiaLlave = llave.clone();
    byte[] copiaOriginal = original.clone();
    CifradorBloque des = new DES(llave);

    assert des.tamanoBloque() == 8 : "Tamaño de bloque DES";
    assert Arrays.equals(des.cifrarBloque(original), cifrado) : "Cifrado de bloque DES";
    assert Arrays.equals(des.descifrarBloque(cifrado), original) : "Descifrado de bloque DES";

    byte[] llaveConParidadInvertida = llave.clone();
    for (int i = 0; i < llaveConParidadInvertida.length; i++) {
      llaveConParidadInvertida[i] ^= 1;
    }
    assert Arrays.equals(new DES(llaveConParidadInvertida).cifrarBloque(original), cifrado)
        : "Invertir los ocho bits de paridad no cambia el cifrado";

    assert Arrays.equals(llave, copiaLlave) : "No debe modificar el arreglo de llave";
    assert Arrays.equals(original, copiaOriginal) : "No debe modificar el arreglo de bloque";
  }

  private static void probarValidaciones() {
    for (byte[] llaveInvalida : new byte[][] {null, new byte[7], new byte[9]}) {
      try {
        new DES(llaveInvalida);
        assert false : "DES debe rechazar llaves que no midan 8 bytes";
      } catch (IllegalArgumentException esperado) {
        // Llave inválida rechazada.
      }
    }

    CifradorBloque des = new DES(new byte[8]);
    for (byte[] bloqueInvalido : new byte[][] {null, new byte[7], new byte[9]}) {
      try {
        des.cifrarBloque(bloqueInvalido);
        assert false : "DES debe rechazar bloques inválidos al cifrar";
      } catch (IllegalArgumentException esperado) {
        // Bloque inválido rechazado.
      }
      try {
        des.descifrarBloque(bloqueInvalido);
        assert false : "DES debe rechazar bloques inválidos al descifrar";
      } catch (IllegalArgumentException esperado) {
        // Bloque inválido rechazado.
      }
    }
  }

  private static void probarModos() {
    // NIST FIPS 81, tablas B1 (ECB), C1 (CBC) y D3 (CFB-64).
    // https://csrc.nist.gov/files/pubs/fips/81/final/docs/fips81.pdf
    HexFormat hex = HexFormat.of();
    CifradorBloque des = new DES(hex.parseHex("0123456789abcdef"));
    byte[] iv = hex.parseHex("1234567890abcdef");
    String original = "4e6f772069732074"
        + "68652074696d6520"
        + "666f7220616c6c20";
    String cifradoEcb = "3fa40e8a984d4815"
        + "6a271787ab8883f9"
        + "893d51ec4b563b53";
    String cifradoCbc = "e5c7cdde872bf27c"
        + "43e934008c389c0f"
        + "683788499a7c05f6";
    String cifradoCfb = "f3096249c7f46e51"
        + "a69e839b1a92f784"
        + "03467133898ea622";

    assert Arrays.equals(ECB.cifrar(hex.parseHex(original), des), hex.parseHex(cifradoEcb))
        : "Cifrado DES-ECB de los tres bloques FIPS 81";
    assert Arrays.equals(ECB.descifrar(hex.parseHex(cifradoEcb), des), hex.parseHex(original))
        : "Descifrado DES-ECB de los tres bloques FIPS 81";

    assert Arrays.equals(CBC.cifrar(hex.parseHex(original), des, iv), hex.parseHex(cifradoCbc))
        : "Cifrado DES-CBC de los tres bloques FIPS 81";
    assert Arrays.equals(CBC.descifrar(hex.parseHex(cifradoCbc), des, iv), hex.parseHex(original))
        : "Descifrado DES-CBC de los tres bloques FIPS 81";

    assert Arrays.equals(CFB.cifrar(hex.parseHex(original), des, iv), hex.parseHex(cifradoCfb))
        : "Cifrado DES-CFB-64 de los tres bloques FIPS 81";
    assert Arrays.equals(CFB.descifrar(hex.parseHex(cifradoCfb), des, iv), hex.parseHex(original))
        : "Descifrado DES-CFB-64 de los tres bloques FIPS 81";

    // Residuo de 5 bytes conservado sin cifrar según la regla del proyecto.
    byte[] originalConResiduo = hex.parseHex(original + "a1b2c3d4e5");
    byte[] ecbConResiduo = ECB.cifrar(originalConResiduo, des);
    assert Arrays.equals(ecbConResiduo, hex.parseHex(cifradoEcb + "a1b2c3d4e5"))
        : "DES-ECB conserva el residuo intacto";
    assert Arrays.equals(ECB.descifrar(ecbConResiduo, des), originalConResiduo)
        : "Ida y vuelta DES-ECB con residuo";

    byte[] cbcConResiduo = CBC.cifrar(originalConResiduo, des, iv);
    assert Arrays.equals(cbcConResiduo, hex.parseHex(cifradoCbc + "a1b2c3d4e5"))
        : "DES-CBC conserva el residuo intacto";
    assert Arrays.equals(CBC.descifrar(cbcConResiduo, des, iv), originalConResiduo)
        : "Ida y vuelta DES-CBC con residuo";

    try {
      CBC.cifrar(originalConResiduo, des, new byte[7]);
      assert false : "DES-CBC debe rechazar un IV corto";
    } catch (IllegalArgumentException esperado) {
      // El IV debe medir 8 bytes.
    }
    try {
      CBC.descifrar(cbcConResiduo, des, new byte[9]);
      assert false : "DES-CBC debe rechazar un IV largo";
    } catch (IllegalArgumentException esperado) {
      // El IV debe medir 8 bytes.
    }
  }

  private static void probarImagen() throws Exception {
    // 101 × 77 × 3 = 23331 bytes = 2916 bloques de 8 bytes + 3 bytes de residuo.
    int ancho = 101;
    int alto = 77;
    BufferedImage original = new BufferedImage(ancho, alto, BufferedImage.TYPE_INT_ARGB);
    for (int y = 0; y < alto; y++) {
      for (int x = 0; x < ancho; x++) {
        original.setRGB(x, y, (0x80 << 24) | (x << 16) | (y << 8) | (x + y));
      }
    }

    Path carpeta = Files.createTempDirectory("prueba-des-imagen-");
    Path entrada = carpeta.resolve("entrada.png");
    Path cifrada = carpeta.resolve("cifrada.bmp");
    Path recuperada = carpeta.resolve("recuperada.png");
    try {
      ImageIO.write(original, "png", entrada.toFile());
      BufferedImage imagen = Imagenes.leer(entrada);
      byte[] datos = Imagenes.extraerRGB(imagen);

      HexFormat hex = HexFormat.of();
      CifradorBloque des = new DES(hex.parseHex("0123456789abcdef"));
      byte[] iv = hex.parseHex("1234567890abcdef");
      for (String modo : new String[] {"ECB", "CBC", "CFB"}) {
        byte[] cifrado = switch (modo) {
          case "ECB" -> ECB.cifrar(datos, des);
          case "CBC" -> CBC.cifrar(datos, des, iv);
          case "CFB" -> CFB.cifrar(datos, des, iv);
          default -> throw new AssertionError(modo);
        };
        Imagenes.guardar(cifrada, ancho, alto, cifrado);
        BufferedImage imagenCifrada = Imagenes.leer(cifrada);
        assert imagenCifrada.getWidth() == ancho && imagenCifrada.getHeight() == alto
            : modo + ": dimensiones de la imagen cifrada";
        assert (imagenCifrada.getRGB(0, 0) & 0xffffff) != (original.getRGB(0, 0) & 0xffffff)
            : modo + ": la salida cifrada cambia el primer píxel";
        boolean cambioResiduo = (imagenCifrada.getRGB(100, 76) & 0xffffff)
            != (original.getRGB(100, 76) & 0xffffff);
        assert cambioResiduo == modo.equals("CFB")
            : modo + ": solo CFB cambia el último píxel de tres bytes de residuo";

        byte[] rgbCifrado = Imagenes.extraerRGB(imagenCifrada);
        byte[] descifrado = switch (modo) {
          case "ECB" -> ECB.descifrar(rgbCifrado, des);
          case "CBC" -> CBC.descifrar(rgbCifrado, des, iv);
          case "CFB" -> CFB.descifrar(rgbCifrado, des, iv);
          default -> throw new AssertionError(modo);
        };
        Imagenes.guardar(recuperada, ancho, alto, descifrado);
        BufferedImage resultado = ImageIO.read(recuperada.toFile());
        assert resultado.getWidth() == ancho && resultado.getHeight() == alto
            : modo + ": dimensiones de la imagen recuperada";
        assert !resultado.getColorModel().hasAlpha() : modo + ": salida sin canal alfa";
        for (int y = 0; y < alto; y++) {
          for (int x = 0; x < ancho; x++) {
            assert (resultado.getRGB(x, y) & 0xffffff) == (original.getRGB(x, y) & 0xffffff)
                : modo + ": píxel RGB recuperado en (" + x + ", " + y + ")";
          }
        }
      }
    } finally {
      Files.deleteIfExists(recuperada);
      Files.deleteIfExists(cifrada);
      Files.deleteIfExists(entrada);
      Files.delete(carpeta);
    }
  }
}
