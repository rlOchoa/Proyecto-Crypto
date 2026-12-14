import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.Point;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.math.BigInteger;
import java.nio.file.FileSystemException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.Locale;
import java.util.concurrent.ExecutionException;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.filechooser.FileNameExtensionFilter;

public class Ventana {
  private enum Algoritmo {
    AES("AES-128", 16), DES("DES", 8), HILL("Hill", 3), RSA("RSA", 0);

    private final String nombre;
    private final int tamanoBloque;

    Algoritmo(String nombre, int tamanoBloque) {
      this.nombre = nombre;
      this.tamanoBloque = tamanoBloque;
    }

    @Override
    public String toString() {
      return nombre;
    }
  }

  private record Imagen(int ancho, int alto, byte[] datos) {}

  @FunctionalInterface
  private interface Accion {
    void ejecutar() throws IOException;
  }

  private final JFrame marco = new JFrame("Proyecto Crypto");
  private final JLabel detallesOriginal = new JLabel(" ");
  private final JLabel pixel = new JLabel(" ");
  private final JTextArea validacion = new JTextArea(4, 0);
  private final PanelImagen original = new PanelImagen("Original");
  private final PanelImagen cifrada = new PanelImagen("Cifrada");
  private final PanelImagen recuperada = new PanelImagen("Recuperada");

  private final JComboBox<Algoritmo> algoritmo = new JComboBox<>(Algoritmo.values());
  private final JComboBox<String> modo = new JComboBox<>(new String[] {"ECB", "CBC", "CFB"});
  private final JTextField llaveAES = new JTextField(32);
  private final JTextField llaveDES = new JTextField(16);
  private final JTextField[] llaveHill = {new JTextField(11), new JTextField(11), new JTextField(11)};
  private final JTextField p = new JTextField("61", 10);
  private final JTextField q = new JTextField("53", 10);
  private final JTextField e = new JTextField("17", 10);
  private final JLabel valoresRSA = new JLabel();
  private final JLabel avisoRSA = new JLabel();
  private final ArrayList<JButton> botones = new ArrayList<>();
  private final JTextField iv = new JTextField(32);
  private final JButton generarIV = boton("Generar", () -> generarHex(iv, algoritmoActual().tamanoBloque));
  // Uno solo, para que cada diálogo abra en la última carpeta usada.
  private final JFileChooser selector = new JFileChooser(".");
  private Path rutaOriginal;
  private Path rutaCifrada;
  private RSA.Archivo cifradoRSA;
  // Se guarda con la llave del cifrado, aunque después cambien p, q y e.
  private RSA llaveCifrada;

  public static void main(String[] args) {
    SwingUtilities.invokeLater(() -> new Ventana().marco.setVisible(true));
  }

  private Ventana() {
    JPanel contenido = new JPanel(new BorderLayout(0, 8));
    contenido.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

    JPanel controles = new JPanel();
    controles.setLayout(new BoxLayout(controles, BoxLayout.Y_AXIS));
    JPanel acciones = new JPanel(new FlowLayout(FlowLayout.LEFT));
    acciones.add(boton("Abrir", this::abrirOriginal));
    acciones.add(boton("Cifrar", this::cifrar));
    acciones.add(boton("Abrir cifrada", this::abrirCifrada));
    acciones.add(boton("Descifrar", this::descifrar));
    acciones.add(boton("Guardar cifrada", () -> guardar(cifrada, "Abre o cifra una imagen primero.")));
    acciones.add(boton("Guardar recuperada", () -> guardar(recuperada, "Descifra una imagen primero.")));
    controles.add(acciones);
    JPanel detalles = new JPanel(new FlowLayout(FlowLayout.LEFT));
    detalles.add(detallesOriginal);
    controles.add(detalles);
    controles.add(configuracion());
    contenido.add(controles, BorderLayout.NORTH);

    JPanel imagenes = new JPanel(new GridLayout(1, 3, 8, 0));
    imagenes.add(original.panel);
    imagenes.add(cifrada.panel);
    imagenes.add(recuperada.panel);
    contenido.add(imagenes, BorderLayout.CENTER);

    JPanel resultado = new JPanel(new BorderLayout());
    resultado.add(pixel, BorderLayout.NORTH);
    validacion.setEditable(false);
    validacion.setLineWrap(true);
    validacion.setWrapStyleWord(true);
    validacion.setBorder(BorderFactory.createTitledBorder("Validación"));
    resultado.add(new JScrollPane(validacion), BorderLayout.CENTER);
    contenido.add(resultado, BorderLayout.SOUTH);

    marco.setContentPane(contenido);
    marco.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
    marco.setSize(1200, 800);
    marco.setMinimumSize(new Dimension(900, 600));
    marco.setLocationRelativeTo(null);
  }

  private JPanel configuracion() {
    JPanel panel = new JPanel();
    panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
    JPanel opciones = new JPanel(new FlowLayout(FlowLayout.LEFT));
    opciones.add(etiqueta("Algoritmo", algoritmo));
    opciones.add(algoritmo);
    opciones.add(etiqueta("Modo", modo));
    opciones.add(modo);
    opciones.add(etiqueta("IV", iv));
    opciones.add(iv);
    opciones.add(generarIV);
    modo.addActionListener(evento -> actualizarModo());
    panel.add(opciones);

    CardLayout tarjetas = new CardLayout();
    JPanel llaves = new JPanel(tarjetas);
    llaves.add(tarjetaHex("Llave de AES", llaveAES, 16), Algoritmo.AES.name());
    llaves.add(tarjetaHex("Llave de DES", llaveDES, 8), Algoritmo.DES.name());
    llaves.add(tarjetaHill(), Algoritmo.HILL.name());
    llaves.add(tarjetaRSA(), Algoritmo.RSA.name());
    algoritmo.addActionListener(evento -> {
      tarjetas.show(llaves, algoritmoActual().name());
      actualizarModo();
    });
    actualizarModo();
    panel.add(llaves);

    return panel;
  }

  private void actualizarModo() {
    modo.setEnabled(algoritmoActual() != Algoritmo.RSA);
    boolean usaIV = modo.isEnabled() && !"ECB".equals(modo.getSelectedItem());
    iv.setEnabled(usaIV);
    generarIV.setEnabled(usaIV);
  }

  private JPanel tarjetaHex(String nombre, JTextField campo, int bytesLlave) {
    JPanel tarjeta = new JPanel(new FlowLayout(FlowLayout.LEFT));
    tarjeta.add(etiqueta(nombre, campo));
    tarjeta.add(campo);
    tarjeta.add(boton("Generar", () -> generarHex(campo, bytesLlave)));
    return tarjeta;
  }

  private JPanel tarjetaHill() {
    JPanel tarjeta = new JPanel(new FlowLayout(FlowLayout.LEFT));
    JPanel renglones = new JPanel(new GridLayout(3, 2, 4, 2));
    for (int r = 0; r < llaveHill.length; r++) {
      renglones.add(etiqueta("Renglón " + (r + 1), llaveHill[r]));
      renglones.add(llaveHill[r]);
    }
    tarjeta.add(renglones);
    tarjeta.add(boton("Generar", () -> {
      int[][] matriz = Llaves.matrizHill();
      for (int r = 0; r < matriz.length; r++) {
        int[] fila = matriz[r];
        llaveHill[r].setText(fila[0] + " " + fila[1] + " " + fila[2]);
      }
    }));
    return tarjeta;
  }

  private JPanel tarjetaRSA() {
    JPanel tarjeta = new JPanel(new BorderLayout());
    JPanel campos = new JPanel(new FlowLayout(FlowLayout.LEFT));
    campos.add(etiqueta("p", p));
    campos.add(p);
    campos.add(etiqueta("q", q));
    campos.add(q);
    campos.add(etiqueta("e", e));
    campos.add(e);
    campos.add(boton("Generar", this::generarRSA));
    campos.add(avisoRSA);
    tarjeta.add(campos, BorderLayout.NORTH);
    tarjeta.add(valoresRSA, BorderLayout.CENTER);
    generarRSA();
    return tarjeta;
  }

  private RSA generarRSA() {
    valoresRSA.setText(" ");
    RSA rsa = leerRSA(p.getText(), q.getText(), e.getText());
    BigInteger phi = entero(p.getText(), "p").subtract(BigInteger.ONE)
        .multiply(entero(q.getText(), "q").subtract(BigInteger.ONE));
    valoresRSA.setText("n = " + rsa.n() + "    φ(n) = " + phi + "    d = " + rsa.d());
    return rsa;
  }

  private JLabel etiqueta(String texto, Component campo) {
    JLabel etiqueta = new JLabel(texto);
    etiqueta.setLabelFor(campo);
    return etiqueta;
  }

  private JButton boton(String texto, Accion accion) {
    JButton boton = new JButton(texto);
    botones.add(boton);
    boton.addActionListener(evento -> {
      try {
        accion.ejecutar();
      } catch (IllegalArgumentException | IOException error) {
        mostrarError(error);
      }
    });
    return boton;
  }

  private void mostrarError(Throwable error) {
    // El mensaje de FileSystemException es solo la ruta.
    String mensaje = error instanceof FileSystemException
        ? "No se pudo usar el archivo: " + error.getMessage() : error.getMessage();
    JOptionPane.showMessageDialog(marco, mensaje, "Error", JOptionPane.ERROR_MESSAGE);
  }

  private void generarHex(JTextField campo, int cantidad) {
    campo.setText(HexFormat.of().formatHex(Llaves.bytesAleatorios(cantidad)));
  }

  private Algoritmo algoritmoActual() {
    return algoritmo.getItemAt(algoritmo.getSelectedIndex());
  }

  private void abrirOriginal() throws IOException {
    JFileChooser selector = selector("Imágenes", "bmp", "png", "jpg", "jpeg");
    if (selector.showOpenDialog(marco) != JFileChooser.APPROVE_OPTION) {
      return;
    }
    Path ruta = selector.getSelectedFile().toPath();
    BufferedImage imagen = Imagenes.leer(ruta);
    long bytes = Files.size(ruta);
    original.cargar(imagen);
    rutaOriginal = ruta;
    String detalles = ruta + " | " + imagen.getWidth() + " × " + imagen.getHeight() + " | " + bytes + " bytes";
    detallesOriginal.setText(detalles);
    detallesOriginal.setToolTipText(detalles);
    if (recuperada.imagen != null) {
      actualizarValidacion();
    }
    if (imagen.getColorModel().hasAlpha()) {
      JOptionPane.showMessageDialog(marco, "La imagen tiene canal alfa. La transparencia se ignora: solo se cifran"
          + " los bytes RGB.", "Aviso", JOptionPane.WARNING_MESSAGE);
    }
  }

  private void abrirCifrada() throws IOException {
    JFileChooser selector = selector("PNG, BMP o RSA", "png", "bmp", "rsa");
    if (selector.showOpenDialog(marco) == JFileChooser.APPROVE_OPTION) {
      Path ruta = selector.getSelectedFile().toPath();
      if (esRSA(ruta)) {
        RSA rsa = generarRSA();
        mostrarRSA(rsa, rsa.leer(ruta));
      } else {
        cifrada.cargar(Imagenes.leer(ruta));
        cifradoRSA = null;
      }
      rutaCifrada = ruta;
      limpiarRecuperada();
    }
  }

  private boolean esRSA(Path ruta) {
    return ruta.toString().toLowerCase(Locale.ROOT).endsWith(".rsa");
  }

  private void mostrarRSA(RSA rsa, RSA.Archivo archivo) {
    cifrada.cargar(RSA.vistaPrevia(archivo.cifrado(), archivo.ancho()));
    cifradoRSA = archivo;
    llaveCifrada = rsa;
  }

  private void cifrar() {
    if (original.imagen == null) {
      throw new IllegalArgumentException("Abre una imagen original primero.");
    }
    if (algoritmoActual() == Algoritmo.RSA) {
      trabajarRSA(true);
      return;
    }
    cifrada.mostrar(transformar(original.imagen, true));
    cifradoRSA = null;
    rutaCifrada = null;
    limpiarRecuperada();
  }

  private void descifrar() {
    if (algoritmoActual() == Algoritmo.RSA) {
      if (cifradoRSA == null) {
        throw new IllegalArgumentException("Cifra con RSA o abre un .rsa primero.");
      }
      trabajarRSA(false);
      return;
    }
    if (cifradoRSA != null) {
      throw new IllegalArgumentException("La cifrada es de RSA. Elige RSA para descifrarla.");
    }
    if (cifrada.imagen == null) {
      throw new IllegalArgumentException("Abre o cifra una imagen primero.");
    }
    recuperada.mostrar(transformar(cifrada.imagen, false));
    actualizarValidacion();
  }

  private void trabajarRSA(boolean cifrar) {
    RSA rsa = generarRSA();
    Imagen entrada = original.imagen;
    RSA.Archivo archivo = cifradoRSA;
    ocupadoRSA(true);
    new SwingWorker<byte[], Void>() {
      @Override
      protected byte[] doInBackground() {
        return cifrar ? rsa.cifrar(entrada.datos()) : descifrarRSA(rsa, archivo);
      }

      @Override
      protected void done() {
        ocupadoRSA(false);
        try {
          byte[] datos = get();
          if (cifrar) {
            mostrarRSA(rsa, new RSA.Archivo(entrada.ancho(), entrada.alto(), datos));
            rutaCifrada = null;
            limpiarRecuperada();
          } else {
            recuperada.mostrar(new Imagen(archivo.ancho(), archivo.alto(), datos));
            actualizarValidacion();
          }
        } catch (ExecutionException error) {
          mostrarError(error.getCause());
        } catch (InterruptedException error) {
          Thread.currentThread().interrupt();
          mostrarError(error);
        }
      }
    }.execute();
  }

  private void ocupadoRSA(boolean ocupado) {
    botones.forEach(boton -> boton.setEnabled(!ocupado));
    algoritmo.setEnabled(!ocupado);
    p.setEnabled(!ocupado);
    q.setEnabled(!ocupado);
    e.setEnabled(!ocupado);
    avisoRSA.setText(ocupado ? "Trabajando con RSA…" : "");
    actualizarModo();
  }

  private Imagen transformar(Imagen entrada, boolean cifrar) {
    CifradorBloque cifrador = switch (algoritmoActual()) {
      case AES -> new AES(leerHex(llaveAES.getText(), 32, "Llave de AES"));
      case DES -> new DES(leerHex(llaveDES.getText(), 16, "Llave de DES"));
      case HILL -> leerHill(new String[] {llaveHill[0].getText(), llaveHill[1].getText(), llaveHill[2].getText()});
      case RSA -> throw new IllegalArgumentException("RSA no usa modos de operación.");
    };
    String modoElegido = modo.getItemAt(modo.getSelectedIndex());
    byte[] vector = "ECB".equals(modoElegido) ? null : leerHex(iv.getText(), 2 * cifrador.tamanoBloque(), "IV");
    byte[] datos = aplicarModo(modoElegido, cifrar, entrada.datos(), cifrador, vector);
    return new Imagen(entrada.ancho(), entrada.alto(), datos);
  }

  private JFileChooser selector(String descripcion, String... extensiones) {
    selector.resetChoosableFileFilters();
    selector.setSelectedFile(null);
    selector.setAcceptAllFileFilterUsed(false);
    selector.setFileFilter(new FileNameExtensionFilter(descripcion, extensiones));
    return selector;
  }

  private void guardar(PanelImagen panel, String mensaje) throws IOException {
    Imagen imagen = panel.imagen;
    if (imagen == null) {
      throw new IllegalArgumentException(mensaje);
    }
    boolean guardarRSA = panel == cifrada && cifradoRSA != null;
    JFileChooser selector = guardarRSA ? selector("Archivo .rsa", "rsa")
        : selector("Imágenes PNG o BMP", "png", "bmp");
    if (selector.showSaveDialog(marco) != JFileChooser.APPROVE_OPTION) {
      return;
    }
    Path destino = selector.getSelectedFile().toPath().toAbsolutePath().normalize();
    for (Path abierta : new Path[] {rutaOriginal, rutaCifrada}) {
      if (abierta != null && abierta.toAbsolutePath().normalize().equals(destino)) {
        throw new IllegalArgumentException("La imagen de salida no puede ser una de las que abriste.");
      }
    }
    if (guardarRSA && !esRSA(destino)) {
      throw new IllegalArgumentException("La ruta de salida debe terminar en .rsa.");
    }
    // También cubre un enlace a una de las imágenes abiertas: el archivo existe y se pregunta.
    if (Files.exists(destino) && JOptionPane.showConfirmDialog(marco, destino.getFileName() + " ya existe. ¿Quieres reemplazarlo?",
        "Guardar", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE) != JOptionPane.YES_OPTION) {
      return;
    }
    if (guardarRSA) {
      llaveCifrada.guardar(destino, cifradoRSA.ancho(), cifradoRSA.alto(), cifradoRSA.cifrado());
    } else {
      Imagenes.guardar(destino, imagen.ancho(), imagen.alto(), imagen.datos());
    }
  }

  private void limpiarRecuperada() {
    recuperada.limpiar();
    validacion.setText("");
  }

  private void actualizarValidacion() {
    Imagen salida = recuperada.imagen;
    String hashRecuperada = SHA256.hexadecimal(salida.datos());
    Imagen entrada = original.imagen;
    if (entrada == null) {
      validacion.setText("SHA-256 recuperada: " + hashRecuperada);
      return;
    }
    String hashOriginal = SHA256.hexadecimal(entrada.datos());
    String diferencias = "Las dimensiones no coinciden.";
    if (entrada.ancho() == salida.ancho() && entrada.alto() == salida.alto()) {
      diferencias = contarDiferentes(entrada.datos(), salida.datos()) + " de "
          + entrada.ancho() * entrada.alto() + " píxeles difieren";
    }
    validacion.setText("SHA-256 original: " + hashOriginal + "\nSHA-256 recuperada: " + hashRecuperada
        + "\n" + (hashOriginal.equals(hashRecuperada) ? "Coinciden" : "No coinciden") + "\n" + diferencias);
    validacion.setCaretPosition(0);
  }

  private final class PanelImagen {
    private final JScrollPane panel;
    private final JLabel vista = new JLabel();
    private Imagen imagen;

    PanelImagen(String titulo) {
      vista.setHorizontalAlignment(JLabel.LEFT);
      vista.setVerticalAlignment(JLabel.TOP);
      panel = new JScrollPane(vista);
      panel.setBorder(BorderFactory.createTitledBorder(titulo));
      MouseAdapter cursor = new MouseAdapter() {
        @Override
        public void mouseMoved(MouseEvent evento) {
          mostrarPixel(evento.getX(), evento.getY());
        }

        @Override
        public void mouseExited(MouseEvent evento) {
          pixel.setText(" ");
        }
      };
      vista.addMouseMotionListener(cursor);
      vista.addMouseListener(cursor);
    }

    void cargar(BufferedImage origen) {
      // Se pintan los bytes que se cifran, no la imagen leída, que puede traer transparencia.
      mostrar(new Imagen(origen.getWidth(), origen.getHeight(), Imagenes.extraerRGB(origen)));
    }

    void mostrar(Imagen nueva) {
      imagen = nueva;
      vista.setIcon(new ImageIcon(Imagenes.construir(nueva.ancho(), nueva.alto(), nueva.datos())));
      panel.getViewport().setViewPosition(new Point());
      pixel.setText(" ");
    }

    void limpiar() {
      imagen = null;
      vista.setIcon(null);
      pixel.setText(" ");
    }

    private void mostrarPixel(int x, int y) {
      if (imagen == null || x < 0 || y < 0 || x >= imagen.ancho() || y >= imagen.alto()) {
        pixel.setText(" ");
        return;
      }
      int posicion = (y * imagen.ancho() + x) * 3;
      byte[] datos = imagen.datos();
      pixel.setText("(" + x + ", " + y + "): R " + Byte.toUnsignedInt(datos[posicion])
          + ", G " + Byte.toUnsignedInt(datos[posicion + 1]) + ", B " + Byte.toUnsignedInt(datos[posicion + 2]));
    }
  }

  static byte[] leerHex(String texto, int digitos, String nombre) {
    String valor = texto.strip();
    if (!valor.matches("[0-9a-fA-F]{" + digitos + "}")) {
      throw new IllegalArgumentException(nombre + ": escribe " + digitos + " dígitos hexadecimales.");
    }
    return HexFormat.of().parseHex(valor);
  }

  static RSA leerRSA(String p, String q, String e) {
    return RSA.desdePrimos(entero(p, "p"), entero(q, "q"), entero(e, "e"));
  }

  private static BigInteger entero(String texto, String nombre) {
    try {
      return new BigInteger(texto.strip());
    } catch (NumberFormatException error) {
      throw new IllegalArgumentException(nombre + ": escribe un entero.", error);
    }
  }

  static byte[] descifrarRSA(RSA rsa, RSA.Archivo archivo) {
    if (archivo.cifrado().length != (long) archivo.ancho() * archivo.alto() * 3 * rsa.tamanoBloque()) {
      throw new IllegalArgumentException("La llave y el archivo no coinciden. Escribe p, q y e como al cifrar.");
    }
    return rsa.descifrar(archivo.cifrado());
  }

  static Hill leerHill(String[] renglones) {
    int[][] matriz = new int[3][3];
    for (int r = 0; r < matriz.length; r++) {
      String mensaje = "Renglón " + (r + 1) + ": escribe 3 enteros de 0 a 255 separados por espacios.";
      String[] valores = renglones[r].strip().split("\\s+");
      if (valores.length != 3) {
        throw new IllegalArgumentException(mensaje);
      }
      for (int c = 0; c < matriz[r].length; c++) {
        int valor;
        try {
          valor = Integer.parseInt(valores[c]);
        } catch (NumberFormatException error) {
          throw new IllegalArgumentException(mensaje, error);
        }
        if (valor < 0 || valor > 255) {
          throw new IllegalArgumentException(mensaje);
        }
        matriz[r][c] = valor;
      }
    }
    return new Hill(matriz);
  }

  static byte[] aplicarModo(String modo, boolean cifrar, byte[] datos, CifradorBloque cifrador, byte[] iv) {
    return switch (modo) {
      case "ECB" -> cifrar ? ECB.cifrar(datos, cifrador) : ECB.descifrar(datos, cifrador);
      case "CBC" -> cifrar ? CBC.cifrar(datos, cifrador, iv) : CBC.descifrar(datos, cifrador, iv);
      case "CFB" -> cifrar ? CFB.cifrar(datos, cifrador, iv) : CFB.descifrar(datos, cifrador, iv);
      default -> throw new IllegalArgumentException("Modo de operación inválido.");
    };
  }

  static int contarDiferentes(byte[] a, byte[] b) {
    int diferentes = 0;
    for (int i = 0; i < a.length; i += 3) {
      if (a[i] != b[i] || a[i + 1] != b[i + 1] || a[i + 2] != b[i + 2]) {
        diferentes++;
      }
    }
    return diferentes;
  }
}
