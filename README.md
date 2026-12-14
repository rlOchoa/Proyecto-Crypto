# Proyecto Crypto

Programa con ventana (Swing) para cifrar y descifrar los píxeles RGB de una imagen con AES-128, DES, Hill y RSA. Proyecto de *Introduction to Cryptography* (ESCOM).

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

1. **Abrir.** Elige una imagen BMP, PNG, JPG o JPEG, como `ejemplos/colores-planos.png`. La ventana muestra la ruta, el ancho × alto, el tamaño del archivo en bytes y, al pasar el cursor por cualquiera de los tres paneles, la posición y el RGB del píxel. Si la imagen tiene canal alfa, un aviso dice que la transparencia se ignora.
2. **Configurar.** Elige AES-128, DES, Hill o RSA. Con los tres primeros elige también el modo (ECB, CBC o CFB). Si eliges RSA, se desactivan el modo y el IV. En ese caso pasa al [ejemplo de RSA](#rsa).
3. **Llave.** Presiona "Generar" o escríbela a mano. AES-128 lleva 32 dígitos hexadecimales (por ejemplo `000102030405060708090a0b0c0d0e0f`) y DES 16 (por ejemplo `0123456789abcdef`). Hill lleva tres renglones de tres enteros de 0 a 255 separados por espacios. Esta matriz tiene determinante impar (1644219):

   ```text
   17 93 54
   68 39 117
   231 45 81
   ```

4. **IV.** Solo en CBC y CFB. Presiona "Generar" o escribe dos dígitos hexadecimales por byte del bloque (32 en AES-128, 16 en DES y 6 en Hill). ECB funciona sin IV.
5. **Cifrar.** La imagen cifrada aparece en el panel del centro. "Guardar cifrada" la escribe en `.png` o `.bmp`, por ejemplo `salidas/colores-cifrados.png`. Si el archivo ya existe, pregunta antes de reemplazarlo. Anota la llave y el IV: no se guardan en la imagen.
6. **Descifrar.** Descifra la imagen cifrada que está en la ventana, o una que abras con "Abrir cifrada" (PNG o BMP; el `.rsa` se explica en [RSA](#rsa)), con la llave, el IV y el modo que estén escritos. La imagen recuperada aparece en el panel de la derecha. "Guardar recuperada" la escribe en `.png` o `.bmp`.
7. **Validación.** Debajo de los paneles aparecen el hash SHA-256 de los bytes RGB de la original y el de la imagen recuperada, si coinciden y cuántos píxeles difieren. Con la llave correcta dice "Coinciden" y 0 píxeles distintos. Si no hay original abierta, solo aparece el hash de la recuperada.

Una llave, un IV, un archivo o una ruta inválidos se avisan en un cuadro de diálogo, y la ventana sigue abierta.

AES-128, DES y Hill conservan las dimensiones. En la imagen de colores planos, ECB deja visibles las figuras; CBC y CFB las disimulan. Con Hill, CBC y CFB dejan además rayas en el fondo, una debilidad de Hill explicada en el documento de estado. ECB y CBC conservan sin cifrar el residuo, es decir, los bytes finales que no completan un bloque. CFB también cifra esos bytes. El canal alfa se descarta al leer la imagen, y la ventana lo avisa.

## RSA

1. Abre `ejemplos/colores-planos.png` y elige RSA. Los campos ya traen p = 61, q = 53 y e = 17. Presiona "Generar". Aparecen n = 3233, φ(n) = 3120 y d = 2753. La llave pública es (n, e) = (3233, 17) y la llave privada es (n, d) = (3233, 2753).
2. Presiona "Cifrar". Cada byte RGB M se cifra como C = Mᵉ mod n y ocupa k bytes (k = 2 con n = 3233). El panel del centro muestra una vista previa de esos bytes. Se distingue el patrón de colores, como en ECB.
3. Con "Guardar cifrada" escribe el archivo .rsa `salidas/colores.rsa`. El archivo contiene el ancho, el alto y los bytes cifrados. Anota p, q y e porque la llave no se guarda.
4. Presiona "Descifrar". La recuperada aparece a la derecha. La validación debe decir "Coinciden" y mostrar 0 píxeles distintos.
5. En otra sesión, elige RSA y escribe los mismos p, q y e. Usa "Abrir cifrada" para abrir el `.rsa` y presiona "Descifrar". Abre también la original para comparar los dos hash SHA-256.

Mientras RSA cifra o descifra, los botones se desactivan y aparece "Trabajando con RSA…". Si la longitud del archivo no coincide con la esperada para la llave, aparece un mensaje y la ventana sigue abierta.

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

El [documento de estado](ESTADO.md) identifica los métodos y describe los pasos de AES, DES, Hill, los modos, SHA-256, RSA y la ventana. Todos están escritos a mano. Su sección [Demo](ESTADO.md#demo) trae el guion de la exposición, con las llaves y los IVs de ejemplo.
