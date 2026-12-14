import java.awt.image.BufferedImage;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.math.BigInteger;
import java.nio.file.Files;
import java.nio.file.Path;

public class RSA {
  // Así la división hasta √p tarda a lo mucho 46339 pasos.
  private static final long MAXIMO_PRIMO = Integer.MAX_VALUE;

  private final BigInteger n;
  private final BigInteger e;
  private final BigInteger d;
  private final int k;

  public RSA(BigInteger n, BigInteger e, BigInteger d) {
    validarModulo(n);
    if (e == null && d == null) {
      throw new IllegalArgumentException("Falta el exponente público e o el privado d.");
    }
    if (e != null && e.signum() <= 0) {
      throw new IllegalArgumentException("El exponente público e debe ser positivo.");
    }
    if (d != null && d.signum() <= 0) {
      throw new IllegalArgumentException("El exponente privado d debe ser positivo.");
    }
    this.n = n;
    this.e = e;
    this.d = d;
    k = (int) ((n.bitLength() + 7L) / 8);
  }

  public BigInteger n() {
    return n;
  }

  public BigInteger e() {
    return e;
  }

  public BigInteger d() {
    return d;
  }

  // Generación de llaves: los pasos 1 a 5, con p, q y e elegidos por el usuario.
  public static RSA desdePrimos(BigInteger p, BigInteger q, BigInteger e) {
    // 1. Dos primos distintos.
    validarPrimo(p, "p");
    validarPrimo(q, "q");
    if (p.equals(q)) {
      throw new IllegalArgumentException("Los primos p y q deben ser distintos.");
    }

    // 2. Módulo n = pq.
    BigInteger n = p.multiply(q);
    validarModulo(n);

    // 3. Indicatriz de Euler φ(n) = (p − 1)(q − 1).
    BigInteger phi = p.subtract(BigInteger.ONE).multiply(q.subtract(BigInteger.ONE));

    // 4. Exponente público: 1 < e < φ(n) y mcd(e, φ(n)) = 1.
    if (e == null || e.compareTo(BigInteger.ONE) <= 0 || e.compareTo(phi) >= 0) {
      throw new IllegalArgumentException("El exponente e debe cumplir 1 < e < φ(n) = " + phi + ".");
    }
    BigInteger divisor = mcd(e, phi);
    if (!divisor.equals(BigInteger.ONE)) {
      throw new IllegalArgumentException("mcd(e, φ(n)) debe ser 1 y es " + divisor + ".");
    }

    // 5. Exponente privado d = e⁻¹ mod φ(n).
    return new RSA(n, e, inverso(e, phi));
  }

  private static void validarPrimo(BigInteger p, String nombre) {
    if (p == null) {
      throw new IllegalArgumentException("Falta el primo " + nombre + ".");
    }
    if (p.compareTo(BigInteger.valueOf(MAXIMO_PRIMO)) > 0) {
      throw new IllegalArgumentException("El primo " + nombre + " debe ser a lo mucho " + MAXIMO_PRIMO + ".");
    }
    // Antes de longValue, que descarta los bits altos de un negativo grande.
    if (p.compareTo(BigInteger.TWO) < 0 || !esPrimo(p.longValue())) {
      throw new IllegalArgumentException(nombre + " = " + p + " no es primo.");
    }
  }

  // n > 255 para que cada byte cumpla 0 ≤ M < n.
  private static void validarModulo(BigInteger n) {
    if (n == null || n.compareTo(BigInteger.valueOf(255)) <= 0) {
      throw new IllegalArgumentException("El módulo n debe ser mayor que 255.");
    }
  }

  // Definición de primo: ningún divisor entre 2 y √p.
  public static boolean esPrimo(long p) {
    if (p < 2) {
      return false;
    }
    for (long divisor = 2; divisor <= p / divisor; divisor++) {
      if (p % divisor == 0) {
        return false;
      }
    }
    return true;
  }

  // Exponenciación modular: cuadrado y multiplica.
  public static BigInteger potenciaModular(BigInteger base, BigInteger exponente, BigInteger modulo) {
    if (modulo.signum() <= 0 || exponente.signum() < 0) {
      throw new IllegalArgumentException("El módulo debe ser positivo y el exponente no negativo.");
    }

    BigInteger resultado = BigInteger.ONE.mod(modulo);
    base = base.mod(modulo);
    for (int bit = 0; bit < exponente.bitLength(); bit++) {
      if (exponente.testBit(bit)) {
        resultado = resultado.multiply(base).mod(modulo);
      }
      base = base.multiply(base).mod(modulo);
    }
    return resultado;
  }

  // Algoritmo de Euclides.
  public static BigInteger mcd(BigInteger a, BigInteger b) {
    while (b.signum() != 0) {
      BigInteger resto = a.remainder(b);
      a = b;
      b = resto;
    }
    return a.abs();
  }

  // Euclides extendido: inverso de a módulo m.
  public static BigInteger inverso(BigInteger a, BigInteger modulo) {
    if (modulo.signum() <= 0) {
      throw new IllegalArgumentException("El módulo debe ser positivo.");
    }

    BigInteger restoAnterior = modulo;
    BigInteger resto = a.mod(modulo);
    BigInteger coeficienteAnterior = BigInteger.ZERO;
    BigInteger coeficiente = BigInteger.ONE;

    // Cada división actualiza el resto y el coeficiente de a.
    while (resto.signum() != 0) {
      BigInteger cociente = restoAnterior.divide(resto);
      BigInteger siguiente = restoAnterior.subtract(cociente.multiply(resto));
      restoAnterior = resto;
      resto = siguiente;

      siguiente = coeficienteAnterior.subtract(cociente.multiply(coeficiente));
      coeficienteAnterior = coeficiente;
      coeficiente = siguiente;
    }
    if (!restoAnterior.equals(BigInteger.ONE)) {
      throw new IllegalArgumentException("No existe inverso.");
    }
    return coeficienteAnterior.mod(modulo);
  }

  // Bytes con que se escribe cada C.
  public int tamanoBloque() {
    return k;
  }

  // C = M^e mod n para cada byte M, escrito en k bytes.
  public byte[] cifrar(byte[] datos) {
    if (e == null) {
      throw new IllegalStateException("Falta la llave pública.");
    }
    if ((long) datos.length * k > Integer.MAX_VALUE) {
      throw new IllegalArgumentException("El cifrado es demasiado grande.");
    }
    byte[] cifrado = new byte[datos.length * k];
    for (int i = 0; i < datos.length; i++) {
      BigInteger c = potenciaModular(BigInteger.valueOf(datos[i] & 0xff), e, n);
      byte[] bytes = c.toByteArray();
      // toByteArray puede traer un cero de signo de más; se copian solo los bytes bajos.
      int cantidad = Math.min(bytes.length, k);
      System.arraycopy(bytes, bytes.length - cantidad, cifrado, (i + 1) * k - cantidad, cantidad);
    }
    return cifrado;
  }

  // M = C^d mod n para cada grupo de k bytes.
  public byte[] descifrar(byte[] cifrado) {
    if (d == null) {
      throw new IllegalStateException("Falta la llave privada.");
    }
    if (cifrado.length % k != 0) {
      throw new IllegalArgumentException("La longitud cifrada no es múltiplo de " + k
          + " bytes. La llave y el archivo no coinciden.");
    }

    byte[] datos = new byte[cifrado.length / k];
    byte[] bloque = new byte[k];
    for (int i = 0; i < datos.length; i++) {
      System.arraycopy(cifrado, i * k, bloque, 0, k);
      // Con una llave equivocada M puede pasar de 255: se conserva el byte bajo, sin error.
      datos[i] = potenciaModular(new BigInteger(1, bloque), d, n).byteValue();
    }
    return datos;
  }

  public record Archivo(int ancho, int alto, byte[] cifrado) {}

  public void guardar(Path ruta, int ancho, int alto, byte[] cifrado) throws IOException {
    // Sin esta validación se escribiría un .rsa que leer rechaza.
    if (cifrado.length != longitudCifrada(ancho, alto)) {
      throw new IllegalArgumentException(noCoinciden());
    }
    try (DataOutputStream salida = new DataOutputStream(Files.newOutputStream(ruta))) {
      salida.writeInt(ancho);
      salida.writeInt(alto);
      salida.write(cifrado);
    }
  }

  public Archivo leer(Path ruta) throws IOException {
    try (DataInputStream entrada = new DataInputStream(Files.newInputStream(ruta))) {
      int ancho = entrada.readInt();
      int alto = entrada.readInt();
      // Se lee solo lo esperado, para no cargar un archivo enorme antes de validarlo.
      int esperada = longitudCifrada(ancho, alto);
      byte[] cifrado = entrada.readNBytes(esperada);
      if (cifrado.length != esperada || entrada.read() != -1) {
        throw new IllegalArgumentException(noCoinciden());
      }
      return new Archivo(ancho, alto, cifrado);
    } catch (EOFException error) {
      throw new IOException("archivo .rsa incompleto", error);
    }
  }

  // La longitud original es ancho × alto × 3 bytes, y cada uno ocupa k bytes cifrados.
  private int longitudCifrada(int ancho, int alto) {
    if (ancho <= 0 || alto <= 0) {
      throw new IllegalArgumentException("El ancho y el alto deben ser positivos.");
    }
    long pixeles = (long) ancho * alto;
    if (pixeles > Integer.MAX_VALUE || pixeles * 3 * k > Integer.MAX_VALUE) {
      throw new IllegalArgumentException(noCoinciden());
    }
    return (int) (pixeles * 3 * k);
  }

  private String noCoinciden() {
    return "Se esperaban ancho × alto × 3 × " + k + " bytes cifrados. La llave y el archivo no coinciden.";
  }

  public static BufferedImage vistaPrevia(byte[] cifrado, int ancho) {
    if (ancho <= 0) {
      throw new IllegalArgumentException("El ancho de la vista previa debe ser positivo.");
    }
    long bytesPorFila = ancho * 3L;
    int alto = (int) Math.max(1, (cifrado.length + bytesPorFila - 1) / bytesPorFila);
    BufferedImage imagen = new BufferedImage(ancho, alto, BufferedImage.TYPE_INT_RGB);
    int posicion = 0;
    for (int pixel = 0; posicion < cifrado.length; pixel++) {
      int rgb = 0;
      for (int desplazamiento = 16; desplazamiento >= 0 && posicion < cifrado.length; desplazamiento -= 8) {
        rgb |= (cifrado[posicion++] & 0xff) << desplazamiento;
      }
      imagen.setRGB(pixel % ancho, pixel / ancho, rgb);
    }
    return imagen;
  }
}
