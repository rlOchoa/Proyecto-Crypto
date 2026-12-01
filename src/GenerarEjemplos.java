import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class GenerarEjemplos {
  public static void main(String[] args) throws IOException {
    Path carpeta = Files.createDirectories(Path.of("ejemplos"));
    guardar(carpeta, "colores-planos.png", coloresPlanos());
    guardar(carpeta, "degradado.png", degradado(256, 160));
    guardar(carpeta, "patron-repetido.png", patronRepetido());
    guardar(carpeta, "residuo-101x77.png", degradado(101, 77));
    guardar(carpeta, "miniatura-4x4.png", degradado(4, 4));
    System.out.println("Se generaron 5 imágenes en " + carpeta + ".");
  }

  private static void guardar(Path carpeta, String nombre, BufferedImage imagen) throws IOException {
    Imagenes.guardar(carpeta.resolve(nombre), imagen.getWidth(), imagen.getHeight(),
        Imagenes.extraerRGB(imagen));
  }

  private static BufferedImage coloresPlanos() {
    BufferedImage imagen = new BufferedImage(256, 160, BufferedImage.TYPE_INT_RGB);
    Graphics2D dibujo = imagen.createGraphics();
    dibujo.setColor(new Color(0xf7e6bc));
    dibujo.fillRect(0, 0, 256, 160);
    dibujo.setColor(new Color(0x215468));
    dibujo.fillRect(24, 34, 68, 92);
    dibujo.setColor(new Color(0xe06c48));
    dibujo.fillOval(103, 31, 74, 74);
    dibujo.setColor(new Color(0x658d5b));
    dibujo.fillPolygon(new int[]{170, 228, 244}, new int[]{133, 62, 133}, 3);
    dibujo.dispose();
    return imagen;
  }

  private static BufferedImage degradado(int ancho, int alto) {
    BufferedImage imagen = new BufferedImage(ancho, alto, BufferedImage.TYPE_INT_RGB);
    for (int y = 0; y < alto; y++) {
      for (int x = 0; x < ancho; x++) {
        int rojo = x * 255 / (ancho - 1);
        int verde = y * 255 / (alto - 1);
        imagen.setRGB(x, y, (rojo << 16) | (verde << 8) | 96);
      }
    }
    return imagen;
  }

  private static BufferedImage patronRepetido() {
    BufferedImage imagen = new BufferedImage(256, 160, BufferedImage.TYPE_INT_RGB);
    for (int y = 0; y < imagen.getHeight(); y++) {
      for (int x = 0; x < imagen.getWidth(); x++) {
        int color = (x / 16 + y / 16) % 2 == 0 ? 0x14345c : 0xf6bf5a;
        imagen.setRGB(x, y, color);
      }
    }
    return imagen;
  }
}
