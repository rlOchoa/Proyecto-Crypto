import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HexFormat;
import javax.imageio.ImageIO;

public class PruebaImagen {
  public static void main(String[] args) throws Exception {
    if (!PruebaImagen.class.desiredAssertionStatus()) {
      throw new IllegalStateException("Ejecuta la prueba con java -ea.");
    }

    // El ticket fija 101 × 77. Los píxeles esperados son los de la entrada.
    int ancho = 101;
    int alto = 77;
    BufferedImage original = new BufferedImage(ancho, alto, BufferedImage.TYPE_INT_ARGB);
    for (int y = 0; y < alto; y++) {
      for (int x = 0; x < ancho; x++) {
        original.setRGB(x, y, (0x80 << 24) | (x << 16) | (y << 8) | (x + y));
      }
    }

    Path carpeta = Files.createTempDirectory("prueba-imagen-");
    Path entrada = carpeta.resolve("entrada.png");
    Path cifrada = carpeta.resolve("cifrada.bmp");
    Path recuperada = carpeta.resolve("recuperada.png");
    Path grisPng = carpeta.resolve("gris.png");
    Path noImagen = carpeta.resolve("texto.png");
    try {
      ImageIO.write(original, "png", entrada.toFile());
      BufferedImage imagen = Imagenes.leer(entrada);
      byte[] datos = Imagenes.extraerRGB(imagen);
      assert datos.length == 23331 : "Tres bytes por píxel";
      assert datos[300] == 100 && datos[301] == 0 && datos[302] == 100
          && datos[303] == 0 && datos[304] == 1 && datos[305] == 1
          : "Orden RGB al pasar al siguiente renglón";

      // Llave de ejemplo de NIST SP 800-38A, F.1.1.
      CifradorBloque aes = new AES(HexFormat.of().parseHex("2b7e151628aed2a6abf7158809cf4f3c"));
      // IV de ejemplo de NIST SP 800-38A, F.2.1.
      byte[] iv = HexFormat.of().parseHex("000102030405060708090a0b0c0d0e0f");
      for (String modo : new String[] {"ECB", "CBC", "CFB"}) {
        byte[] cifrado = switch (modo) {
          case "ECB" -> ECB.cifrar(datos, aes);
          case "CBC" -> CBC.cifrar(datos, aes, iv);
          case "CFB" -> CFB.cifrar(datos, aes, iv);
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
          case "ECB" -> ECB.descifrar(rgbCifrado, aes);
          case "CBC" -> CBC.descifrar(rgbCifrado, aes, iv);
          case "CFB" -> CFB.descifrar(rgbCifrado, aes, iv);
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

      // Un gris de 100 debe leerse como 100 en los tres canales.
      BufferedImage gris = new BufferedImage(1, 1, BufferedImage.TYPE_BYTE_GRAY);
      gris.getRaster().setSample(0, 0, 0, 100);
      ImageIO.write(gris, "png", grisPng.toFile());
      byte[] nivel = Imagenes.extraerRGB(Imagenes.leer(grisPng));
      assert nivel[0] == 100 && nivel[1] == 100 && nivel[2] == 100 : "Gris leído sin aclarar";

      // La ventana muestra el mensaje de estos errores y sigue abierta.
      esperarError(carpeta.resolve("no-existe.png"), "La imagen no existe");
      Files.writeString(noImagen, "esto no es una imagen");
      esperarError(noImagen, "No se pudo leer la imagen");
    } finally {
      Files.deleteIfExists(noImagen);
      Files.deleteIfExists(grisPng);
      Files.deleteIfExists(recuperada);
      Files.deleteIfExists(cifrada);
      Files.deleteIfExists(entrada);
      Files.delete(carpeta);
    }
    System.out.println("Imagen: ida y vuelta de 101 × 77 en ECB, CBC y CFB con los mismos píxeles RGB,"
        + " y error claro al abrir un archivo que no existe o que no es imagen.");
  }

  private static void esperarError(Path ruta, String mensaje) {
    try {
      Imagenes.leer(ruta);
      assert false : "Se esperaba IOException al leer " + ruta;
    } catch (IOException error) {
      assert error.getMessage().startsWith(mensaje) : error.getMessage();
    }
  }
}
