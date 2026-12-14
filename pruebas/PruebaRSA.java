import java.awt.image.BufferedImage;
import java.io.IOException;
import java.math.BigInteger;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

public class PruebaRSA {
  public static void main(String[] args) throws Exception {
    if (!PruebaRSA.class.desiredAssertionStatus()) {
      throw new IllegalStateException("Ejecuta la prueba con java -ea.");
    }

    probarEjemplo();
    probarPrimos();
    probarValidaciones();
    probarBytes();
    probarImagenYArchivo();
    probarVistaPrevia();
    System.out.println("RSA: ejemplo de clase, primos, validaciones, los 256 bytes, archivo .rsa con RGB de 101 × 77 y vista previa.");
  }

  // Ejemplo de la clase: p = 61, q = 53, e = 17.
  private static void probarEjemplo() throws Exception {
    RSA rsa = llave(61, 53, 17);
    assert rsa.n().equals(BigInteger.valueOf(3233)) : "n = 61 × 53 = 3233";
    assert rsa.e().equals(BigInteger.valueOf(17)) : "Llave pública (3233, 17)";
    assert rsa.d().equals(BigInteger.valueOf(2753)) : "Llave privada (3233, 2753)";

    BigInteger phi = BigInteger.valueOf(3120);
    assert RSA.mcd(BigInteger.valueOf(17), phi).equals(BigInteger.ONE) : "mcd(17, 3120) = 1";
    assert RSA.inverso(BigInteger.valueOf(17), phi).equals(BigInteger.valueOf(2753)) : "17⁻¹ mod 3120 = 2753";
    assert RSA.potenciaModular(BigInteger.valueOf(65), BigInteger.valueOf(17), BigInteger.valueOf(3233))
        .equals(BigInteger.valueOf(2790)) : "65¹⁷ mod 3233 = 2790";
    assert RSA.potenciaModular(BigInteger.valueOf(2790), BigInteger.valueOf(2753), BigInteger.valueOf(3233))
        .equals(BigInteger.valueOf(65)) : "2790²⁷⁵³ mod 3233 = 65";

    // El carácter A (65) se cifra como 2790 = 0x0AE6 en k = 2 bytes.
    byte[] a = {65};
    byte[] cifrado = {0x0a, (byte) 0xe6};
    assert rsa.tamanoBloque() == 2 : "3233 cabe en 2 bytes";
    assert Arrays.equals(rsa.cifrar(a), cifrado) : "Cifrado de A";
    assert Arrays.equals(rsa.descifrar(cifrado), a) : "Descifrado de A";
    assert Arrays.equals(new RSA(rsa.n(), rsa.e(), null).cifrar(a), cifrado) : "Cifrar solo con la llave pública";
    RSA privada = new RSA(rsa.n(), null, rsa.d());
    assert Arrays.equals(privada.descifrar(cifrado), a) : "Descifrar solo con la llave privada (3233, 2753)";
    esperarError(IllegalStateException.class, "llave pública", () -> privada.cifrar(a));
  }

  private static void probarPrimos() {
    for (long primo : new long[] {2, 3, 53, 61, 997, 2147483647L}) {
      assert RSA.esPrimo(primo) : primo + " es primo";
    }
    for (long compuesto : new long[] {0, 1, 4, 561, 3233, 46337L * 46337, 2147483647L * 3}) {
      assert !RSA.esPrimo(compuesto) : compuesto + " no es primo";
    }
  }

  private static void probarValidaciones() throws Exception {
    esperarError(IllegalArgumentException.class, "p = 60 no es primo", () -> llave(60, 53, 17));
    esperarError(IllegalArgumentException.class, "q = 51 no es primo", () -> llave(61, 51, 17));
    esperarError(IllegalArgumentException.class, "distintos", () -> llave(61, 61, 17));
    esperarError(IllegalArgumentException.class, "mayor que 255", () -> llave(11, 13, 7));
    esperarError(IllegalArgumentException.class, "a lo mucho 2147483647", () -> llave(2147483659L, 53, 17));
    esperarError(IllegalArgumentException.class, "1 < e < φ(n) = 3120", () -> llave(61, 53, 1));
    esperarError(IllegalArgumentException.class, "1 < e < φ(n) = 3120", () -> llave(61, 53, 3121));
    esperarError(IllegalArgumentException.class, "mcd(e, φ(n)) debe ser 1 y es 3", () -> llave(61, 53, 3));
    // longValue de estos negativos da 61 y 53: el rango se revisa antes.
    esperarError(IllegalArgumentException.class, "p = -18446744073709551555 no es primo",
        () -> RSA.desdePrimos(new BigInteger("-18446744073709551555"), new BigInteger("-18446744073709551563"),
            BigInteger.valueOf(7)));
    esperarError(IllegalArgumentException.class, "Falta el primo q",
        () -> RSA.desdePrimos(BigInteger.valueOf(61), null, BigInteger.valueOf(17)));

    BigInteger n = BigInteger.valueOf(3233);
    BigInteger e = BigInteger.valueOf(17);
    esperarError(IllegalArgumentException.class, "mayor que 255", () -> new RSA(null, e, null));
    esperarError(IllegalArgumentException.class, "mayor que 255", () -> new RSA(BigInteger.valueOf(255), e, null));
    esperarError(IllegalArgumentException.class, "Falta el exponente", () -> new RSA(n, null, null));
    esperarError(IllegalArgumentException.class, "exponente público", () -> new RSA(n, BigInteger.ZERO, null));
    esperarError(IllegalArgumentException.class, "exponente privado", () -> new RSA(n, e, BigInteger.valueOf(-1)));

    RSA publica = new RSA(n, e, null);
    esperarError(IllegalStateException.class, "llave privada", () -> publica.descifrar(new byte[2]));
    esperarError(IllegalArgumentException.class, "múltiplo de 2 bytes", () -> llave(61, 53, 17).descifrar(new byte[3]));
  }

  // Los 256 valores de un byte van y vuelven, también los que comparten factor con n (0, 53, 61, 106...).
  private static void probarBytes() {
    byte[] todos = new byte[256];
    for (int i = 0; i < todos.length; i++) {
      todos[i] = (byte) i;
    }
    for (RSA rsa : new RSA[] {llave(61, 53, 17), llave(2147483647L, 2147483629L, 65537)}) {
      byte[] cifrado = rsa.cifrar(todos);
      assert cifrado.length == 256 * rsa.tamanoBloque() : "Cada byte ocupa k bytes";
      assert Arrays.equals(rsa.descifrar(cifrado), todos) : "Ida y vuelta de los 256 bytes con n = " + rsa.n();
    }
    assert llave(2147483647L, 2147483629L, 65537).tamanoBloque() == 8 : "n de 62 bits cabe en 8 bytes";

    // Una llave equivocada no lanza error: da el byte bajo de M.
    RSA otra = new RSA(BigInteger.valueOf(3233), BigInteger.ONE, BigInteger.ONE);
    assert Arrays.equals(otra.descifrar(new byte[] {0x0a, (byte) 0xe6}), new byte[] {(byte) 0xe6})
        : "Llave equivocada conserva el byte bajo";
  }

  private static void probarImagenYArchivo() throws Exception {
    RSA rsa = llave(2147483647L, 2147483629L, 65537);
    BufferedImage imagen = Imagenes.leer(Path.of("ejemplos/residuo-101x77.png"));
    byte[] original = Imagenes.extraerRGB(imagen);
    byte[] cifrado = rsa.cifrar(original);
    assert cifrado.length == 101 * 77 * 3 * 8 : "Longitud cifrada de 101 × 77";

    Path carpeta = Files.createTempDirectory("prueba-rsa-");
    Path ruta = carpeta.resolve("imagen.rsa");
    try {
      esperarError(IllegalArgumentException.class, "positivos", () -> rsa.guardar(ruta, 0, 77, cifrado));
      esperarError(IllegalArgumentException.class, "no coinciden", () -> rsa.guardar(ruta, 10, 77, cifrado));
      rsa.guardar(ruta, 101, 77, cifrado);

      byte[] contenido = Files.readAllBytes(ruta);
      assert Arrays.equals(Arrays.copyOf(contenido, 8), new byte[] {0, 0, 0, 101, 0, 0, 0, 77})
          : "Ancho y alto como int big-endian";
      assert Arrays.equals(Arrays.copyOfRange(contenido, 8, contenido.length), cifrado) : "Bytes después de la cabecera";

      RSA.Archivo archivo = rsa.leer(ruta);
      assert archivo.ancho() == 101 && archivo.alto() == 77 : "Dimensiones del .rsa";
      assert Arrays.equals(rsa.descifrar(archivo.cifrado()), original) : "Ida y vuelta de los RGB por el .rsa";

      esperarError(IllegalArgumentException.class, "no coinciden", () -> llave(61, 53, 17).leer(ruta));

      Files.write(ruta, Arrays.copyOf(contenido, contenido.length - 1));
      esperarError(IllegalArgumentException.class, "no coinciden", () -> rsa.leer(ruta));

      Files.write(ruta, Arrays.copyOf(contenido, contenido.length + 1));
      esperarError(IllegalArgumentException.class, "no coinciden", () -> rsa.leer(ruta));

      Files.write(ruta, Arrays.copyOf(contenido, 7));
      esperarError(IOException.class, "archivo .rsa incompleto", () -> rsa.leer(ruta));

      Files.write(ruta, ByteBuffer.allocate(8).putInt(-1).putInt(77).array());
      esperarError(IllegalArgumentException.class, "positivos", () -> rsa.leer(ruta));

      Files.write(ruta, ByteBuffer.allocate(8).putInt(Integer.MAX_VALUE).putInt(Integer.MAX_VALUE).array());
      esperarError(IllegalArgumentException.class, "no coinciden", () -> rsa.leer(ruta));
    } finally {
      Files.deleteIfExists(ruta);
      Files.delete(carpeta);
    }
  }

  private static void probarVistaPrevia() {
    byte[] cifrado = {(byte) 0x89, 0x23, 0x45, 0x01, 0x02, 0x03, 0x7f};
    BufferedImage vista = RSA.vistaPrevia(cifrado, 2);
    assert vista.getType() == BufferedImage.TYPE_INT_RGB : "Tipo RGB de la vista previa";
    assert vista.getWidth() == 2 && vista.getHeight() == 2 : "Dimensiones de la vista previa";
    assert (vista.getRGB(0, 0) & 0xffffff) == 0x892345 : "Primer píxel RGB";
    assert (vista.getRGB(0, 1) & 0xffffff) == 0x7f0000 : "Canales restantes en cero";
    assert (vista.getRGB(1, 1) & 0xffffff) == 0 : "Píxel sobrante en cero";

    BufferedImage vacia = RSA.vistaPrevia(new byte[0], 2);
    assert vacia.getWidth() == 2 && vacia.getHeight() == 1 : "Vista vacía con una fila";
  }

  private static RSA llave(long p, long q, long e) {
    return RSA.desdePrimos(BigInteger.valueOf(p), BigInteger.valueOf(q), BigInteger.valueOf(e));
  }

  @FunctionalInterface
  private interface Operacion {
    void ejecutar() throws Exception;
  }

  private static void esperarError(Class<? extends Exception> tipo, String mensaje, Operacion operacion) throws Exception {
    try {
      operacion.ejecutar();
      assert false : "Se esperaba un error que indicara " + mensaje;
    } catch (Exception error) {
      assert tipo.isInstance(error) : error;
      assert error.getMessage() != null && error.getMessage().contains(mensaje) : error;
    }
  }
}
