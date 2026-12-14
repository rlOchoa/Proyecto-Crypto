# Proyecto Crypto

Programa con ventana (Swing) para cifrar y descifrar los píxeles RGB de una imagen con AES-128, DES y Hill en los modos ECB, CBC y CFB. Proyecto de *Introduction to Cryptography* (ESCOM).

## Compilar

Desde la raíz del proyecto, con el JDK 21 o posterior:

```sh
javac --release 21 -d compilado src/*.java pruebas/*.java
```

## Usar la ventana

```sh
mkdir -p salidas
java -cp compilado Ventana
```

1. **Abrir.** Elige una imagen BMP, PNG, JPG o JPEG, como `ejemplos/colores-planos.png`. La ventana muestra la ruta, el ancho × alto, el tamaño del archivo en bytes y, al pasar el cursor por cualquiera de los tres paneles, la posición y el RGB del píxel.
2. **Configurar.** Elige el algoritmo (AES-128, DES o Hill) y el modo (ECB, CBC o CFB).
3. **Llave.** Presiona "Generar" o escríbela a mano. AES-128 lleva 32 dígitos hexadecimales (por ejemplo `000102030405060708090a0b0c0d0e0f`) y DES 16 (por ejemplo `0123456789abcdef`). Hill lleva tres renglones de tres enteros de 0 a 255 separados por espacios. Esta matriz tiene determinante impar (1644219):

   ```text
   17 93 54
   68 39 117
   231 45 81
   ```

4. **IV.** Solo en CBC y CFB. Presiona "Generar" o escribe dos dígitos hexadecimales por byte del bloque (32 en AES-128, 16 en DES y 6 en Hill). ECB funciona sin IV.
5. **Cifrar.** La imagen cifrada aparece en el panel del centro. "Guardar cifrada" la escribe en `.png` o `.bmp`, por ejemplo `salidas/colores-cifrados.png`. Anota la llave y el IV: no se guardan en la imagen.
6. **Descifrar.** Descifra la imagen cifrada que está en la ventana, o una que abras con "Abrir cifrada" (PNG o BMP), con la llave, el IV y el modo que estén escritos. La imagen recuperada aparece en el panel de la derecha. "Guardar recuperada" la escribe en `.png` o `.bmp`.
7. **Validación.** Debajo de los paneles aparecen el SHA-256 de los bytes RGB de la original y el de la recuperada, si coinciden y cuántos píxeles difieren. Con la llave correcta dice "Coinciden" y 0 píxeles distintos. Si no hay original abierta, solo aparece el hash de la recuperada.

Una llave, un IV, un archivo o una ruta inválidos se avisan en un cuadro de diálogo, y la ventana sigue abierta.

Se conservan las dimensiones. En la imagen de colores planos, ECB deja visibles las figuras; CBC y CFB las disimulan. Con Hill, CBC y CFB dejan además rayas en el fondo, una debilidad de Hill explicada en el documento de estado. ECB y CBC conservan sin cifrar el residuo, es decir, los bytes finales que no completan un bloque. CFB también cifra esos bytes. El canal alfa se descarta al leer la imagen.

## Generar las imágenes de ejemplo

```sh
java -cp compilado GenerarEjemplos
```

Esto vuelve a escribir las cinco imágenes en `ejemplos/`. La imagen de 101×77 deja tres bytes de residuo con AES y con DES. Con Hill nunca hay residuo porque cada píxel RGB es un bloque completo. La de 4×4 contiene tres bloques completos con AES, seis con DES y dieciséis con Hill.

## Ejecutar las pruebas

```sh
java -ea -cp compilado PruebaAES
java -ea -cp compilado PruebaDES
java -ea -cp compilado PruebaHill
java -ea -cp compilado PruebaECB
java -ea -cp compilado PruebaCBC
java -ea -cp compilado PruebaCFB
java -ea -cp compilado PruebaImagen
java -ea -cp compilado PruebaLlaves
java -ea -cp compilado PruebaRSA
java -ea -cp compilado PruebaSHA256
java -ea -cp compilado PruebaVentana
```

## Agregar un cifrador o un modo

- **Cifrador de bloque.** Implementa `CifradorBloque` con el tamaño de bloque en bytes, el cifrado y el descifrado de un bloque. Valida la llave en el constructor. Añade su opción al combo de algoritmo y una tarjeta con su llave a la ventana. Los tres modos usan la interfaz y toman el tamaño de bloque del cifrador elegido. Prueba ambos sentidos con un vector conocido.
- **Modo de operación.** Crea una clase que reciba los bytes y un `CifradorBloque`, como `ECB`. Si el modo requiere un IV, recíbelo como parámetro y valida que mida un bloque. Añade su opción al combo de modo y su caso en `Ventana.aplicarModo`. Escribe pruebas del modo con datos de referencia y con una imagen de ida y vuelta.

El [documento de estado](ESTADO.md) identifica los métodos y describe los pasos de AES, DES, Hill y SHA-256. SHA-256 está escrito a mano.
