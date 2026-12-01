# Proyecto Crypto

Programa de consola para cifrar y descifrar los píxeles RGB de una imagen con AES-128 en modo ECB. Proyecto de *Introduction to Cryptography* (ESCOM).

## Compilar

Desde la raíz del proyecto, con el JDK 17 o posterior:

```sh
javac --release 17 -d compilado src/*.java pruebas/*.java
```

## Usar el menú

```sh
mkdir -p salidas
java -cp compilado Menu
```

Selecciona la operación (`1` para cifrar o `2` para descifrar), el cifrador de bloque (`1` para AES-128) y el modo de operación (`1` para ECB). Escribe una llave de 32 dígitos hexadecimales, por ejemplo `000102030405060708090a0b0c0d0e0f`.

Introduce la ruta de una imagen BMP, PNG o JPG, como `ejemplos/colores-planos.png`. Da una ruta de salida con extensión `.png` o `.bmp`, por ejemplo `salidas/colores-cifrados.png`. Para recuperar los píxeles RGB, elige descifrar con la misma llave y el mismo modo, usa `salidas/colores-cifrados.png` como entrada y guarda en `salidas/colores-recuperados.png`.

Se conservan las dimensiones. ECB deja visibles patrones y conserva sin cifrar los bytes finales que no completan un bloque. El canal alfa se descarta al leer la imagen.

## Generar las imágenes de ejemplo

```sh
java -cp compilado GenerarEjemplos
```

Esto vuelve a escribir las cinco imágenes en `ejemplos/`. La imagen de 101×77 deja tres bytes de residuo con AES. La de 4×4 contiene tres bloques completos.

## Ejecutar las pruebas

```sh
java -ea -cp compilado PruebaAES
java -ea -cp compilado PruebaECB
java -ea -cp compilado PruebaImagen
```

## Agregar un cifrador o un modo

- **Cifrador de bloque.** Implementa `CifradorBloque` con el tamaño de bloque en bytes, el cifrado y el descifrado de un bloque. Valida la llave en el constructor. Añade su opción y la captura de su llave al menú. ECB usa la interfaz y toma el tamaño de bloque del cifrador elegido. Prueba ambos sentidos con un vector conocido.
- **Modo de operación.** Crea una clase que reciba los bytes y un `CifradorBloque`, como `ECB`. Si el modo requiere un IV, recíbelo como parámetro y valida que mida un bloque. Añade su opción, la captura de parámetros y las llamadas en el menú. Escribe pruebas del modo con datos de referencia y con una imagen de ida y vuelta.

El [documento de estado](ESTADO.md) identifica los métodos y describe las rondas de AES.
