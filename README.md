# Proyecto Crypto

Programa de consola para cifrar y descifrar los píxeles RGB de una imagen con AES-128, DES y Hill en los modos ECB, CBC y CFB. Proyecto de *Introduction to Cryptography* (ESCOM).

## Compilar

Desde la raíz del proyecto, con el JDK 21 o posterior:

```sh
javac --release 21 -d compilado src/*.java pruebas/*.java
```

## Usar el menú

```sh
mkdir -p salidas
java -cp compilado Menu
```

Selecciona la operación (`1` para cifrar o `2` para descifrar), el cifrador de bloque (`1` para AES-128, `2` para DES o `3` para Hill) y el modo de operación (`1` para ECB, `2` para CBC o `3` para CFB). Escribe una llave hexadecimal de 32 dígitos para AES-128 (por ejemplo `000102030405060708090a0b0c0d0e0f`) o de 16 dígitos para DES (por ejemplo `0123456789abcdef`).

Para Hill, escribe tres enteros de 0 a 255 separados por espacios en cada renglón y presiona Enter. Esta matriz tiene determinante impar (1644219). Al descifrar, captura la misma matriz.

```text
17 93 54
68 39 117
231 45 81
```

Si cifras con CBC o CFB, elige `1` para generar un vector de inicialización (IV) aleatorio o `2` para capturarlo con dos dígitos hexadecimales por byte del bloque (32 en AES-128, 16 en DES y 6 en Hill). Guarda el IV que imprime el menú para volver a introducirlo al descifrar. ECB funciona sin IV.

Introduce la ruta de una imagen BMP, PNG o JPG, como `ejemplos/colores-planos.png`. Da una ruta de salida con extensión `.png` o `.bmp`, por ejemplo `salidas/colores-cifrados.png`. Para recuperar los píxeles RGB, elige descifrar con la misma llave y el mismo modo, usa `salidas/colores-cifrados.png` como entrada y guarda en `salidas/colores-recuperados.png`.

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
java -ea -cp compilado PruebaSHA256
```

## Agregar un cifrador o un modo

- **Cifrador de bloque.** Implementa `CifradorBloque` con el tamaño de bloque en bytes, el cifrado y el descifrado de un bloque. Valida la llave en el constructor. Añade su opción y la captura de su llave al menú. Los tres modos usan la interfaz y toman el tamaño de bloque del cifrador elegido. Prueba ambos sentidos con un vector conocido.
- **Modo de operación.** Crea una clase que reciba los bytes y un `CifradorBloque`, como `ECB`. Si el modo requiere un IV, recíbelo como parámetro y valida que mida un bloque. Añade su opción, la captura de parámetros y las llamadas en el menú. Escribe pruebas del modo con datos de referencia y con una imagen de ida y vuelta.

El [documento de estado](ESTADO.md) identifica los métodos y describe los pasos de AES, DES, Hill y SHA-256. SHA-256 está escrito a mano.
