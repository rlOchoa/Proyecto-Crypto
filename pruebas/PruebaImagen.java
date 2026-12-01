import java.awt.image.BufferedImage;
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
      Imagenes.guardar(cifrada, ancho, alto, ECB.cifrar(datos, aes));
      BufferedImage imagenCifrada = Imagenes.leer(cifrada);
      assert imagenCifrada.getWidth() == ancho && imagenCifrada.getHeight() == alto
          : "Dimensiones de la imagen cifrada";
      assert (imagenCifrada.getRGB(0, 0) & 0xffffff) != (original.getRGB(0, 0) & 0xffffff)
          : "La salida cifrada cambia el primer píxel";
      assert (imagenCifrada.getRGB(100, 76) & 0xffffff) == (original.getRGB(100, 76) & 0xffffff)
          : "El último píxel corresponde a los tres bytes de residuo";

      byte[] descifrado = ECB.descifrar(Imagenes.extraerRGB(imagenCifrada), aes);
      Imagenes.guardar(recuperada, ancho, alto, descifrado);
      BufferedImage resultado = ImageIO.read(recuperada.toFile());
      assert resultado.getWidth() == ancho && resultado.getHeight() == alto
          : "Dimensiones de la imagen recuperada";
      assert !resultado.getColorModel().hasAlpha() : "Salida sin canal alfa";
      for (int y = 0; y < alto; y++) {
        for (int x = 0; x < ancho; x++) {
          assert (resultado.getRGB(x, y) & 0xffffff) == (original.getRGB(x, y) & 0xffffff)
              : "Píxel RGB recuperado en (" + x + ", " + y + ")";
        }
      }

      // Un gris de 100 debe leerse como 100 en los tres canales.
      BufferedImage gris = new BufferedImage(1, 1, BufferedImage.TYPE_BYTE_GRAY);
      gris.getRaster().setSample(0, 0, 0, 100);
      ImageIO.write(gris, "png", grisPng.toFile());
      byte[] nivel = Imagenes.extraerRGB(Imagenes.leer(grisPng));
      assert nivel[0] == 100 && nivel[1] == 100 && nivel[2] == 100 : "Gris leído sin aclarar";
    } finally {
      Files.deleteIfExists(grisPng);
      Files.deleteIfExists(recuperada);
      Files.deleteIfExists(cifrada);
      Files.deleteIfExists(entrada);
      Files.delete(carpeta);
    }
    System.out.println("Imagen: ida y vuelta de 101 × 77 con los mismos píxeles RGB.");
  }
}
