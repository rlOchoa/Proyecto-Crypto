import java.awt.color.ColorSpace;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import javax.imageio.ImageIO;

public class Imagenes {
  public static BufferedImage leer(Path ruta) throws IOException {
    if (Files.notExists(ruta)) {
      throw new IOException("La imagen no existe: " + ruta);
    }

    BufferedImage imagen;
    try {
      imagen = ImageIO.read(ruta.toFile());
    } catch (IOException error) {
      throw new IOException("No se pudo leer la imagen: " + ruta, error);
    }
    if (imagen == null) {
      throw new IOException("No se pudo leer la imagen: " + ruta);
    }
    return imagen;
  }

  public static byte[] extraerRGB(BufferedImage imagen) {
    int ancho = imagen.getWidth();
    int alto = imagen.getHeight();
    byte[] datos = new byte[ancho * alto * 3];
    // getRGB trata los grises como lineales y los aclara (100 -> 168); se lee la muestra tal cual.
    boolean gris = imagen.getColorModel().getColorSpace().getType() == ColorSpace.TYPE_GRAY;
    int maximo = (1 << imagen.getColorModel().getComponentSize(0)) - 1;
    int posicion = 0;
    for (int y = 0; y < alto; y++) {
      for (int x = 0; x < ancho; x++) {
        if (gris) {
          byte nivel = (byte) (imagen.getRaster().getSample(x, y, 0) * 255 / maximo);
          datos[posicion++] = nivel;
          datos[posicion++] = nivel;
          datos[posicion++] = nivel;
          continue;
        }
        int pixel = imagen.getRGB(x, y);
        datos[posicion++] = (byte) (pixel >>> 16);
        datos[posicion++] = (byte) (pixel >>> 8);
        datos[posicion++] = (byte) pixel;
      }
    }
    return datos;
  }

  public static void guardar(Path ruta, int ancho, int alto, byte[] datos) throws IOException {
    String nombre = ruta.toString().toLowerCase(Locale.ROOT);
    String formato;
    if (nombre.endsWith(".png")) {
      formato = "png";
    } else if (nombre.endsWith(".bmp")) {
      formato = "bmp";
    } else {
      throw new IOException("La ruta de salida debe terminar en .png o .bmp.");
    }

    BufferedImage imagen = construir(ancho, alto, datos);
    Path carpeta = ruta.toAbsolutePath().getParent();
    if (carpeta != null && Files.notExists(carpeta)) {
      throw new IOException("La carpeta de salida no existe: " + carpeta);
    }
    try (OutputStream salida = Files.newOutputStream(ruta)) {
      if (!ImageIO.write(imagen, formato, salida)) {
        throw new IOException("No se pudo escribir la imagen: " + ruta);
      }
    }
  }

  public static BufferedImage construir(int ancho, int alto, byte[] datos) {
    BufferedImage imagen = new BufferedImage(ancho, alto, BufferedImage.TYPE_INT_RGB);
    int posicion = 0;
    for (int y = 0; y < alto; y++) {
      for (int x = 0; x < ancho; x++) {
        int rojo = datos[posicion++] & 0xff;
        int verde = datos[posicion++] & 0xff;
        int azul = datos[posicion++] & 0xff;
        imagen.setRGB(x, y, (rojo << 16) | (verde << 8) | azul);
      }
    }
    return imagen;
  }
}
