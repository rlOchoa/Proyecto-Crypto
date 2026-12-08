# Estado del Proyecto Crypto

El menú permite cifrar y descifrar imágenes con AES-128 y DES en ECB, CBC y CFB. ECB deja visibles las figuras de color plano. CBC y CFB las ocultan.

## Términos

| Término | Significado |
| --- | --- |
| Cifrador de bloque | Transformación que usa una llave para convertir un bloque en otro del mismo tamaño y permite invertir esa operación. |
| Bloque | Secuencia del tamaño que fija el cifrador de bloque. AES trabaja con 16 bytes y DES con 8 bytes. |
| Llave | Valor secreto que determina la transformación. La de AES-128 tiene 16 bytes y la de DES tiene 8 bytes. |
| Modo de operación | Regla que aplica un cifrador de bloque a una secuencia de bytes. ECB trabaja con cada bloque completo por separado. |
| Vector de inicialización (IV) | Valor inicial no secreto, del tamaño de un bloque, que necesitan modos como CBC y CFB. |
| Residuo | Bytes finales que no completan un bloque. |
| Imagen | Píxeles de ancho × alto que se recorren renglón por renglón y se representan con tres bytes RGB por píxel. |
| Imagen cifrada | Imagen de las mismas dimensiones cuyos bytes RGB son el resultado del modo de operación. Se puede abrir en un visor. |

## Partes comunes

| Archivo y método | Qué hace |
| --- | --- |
| `src/CifradorBloque.java`, `cifrarBloque`, `descifrarBloque` y `tamanoBloque` | La interfaz recibe un bloque, devuelve un bloque del mismo tamaño e informa el tamaño en bytes. El cifrador guarda la información de la llave al construirse. |
| `src/ECB.java`, `cifrar`, `descifrar` y `transformar` | El modo copia los datos, aplica el cifrador elegido a cada bloque completo y pone el resultado en la misma posición de la copia. El residuo se conserva sin cifrar. ECB trabaja sin IV. |
| `src/Imagenes.java`, `leer` | Abre la imagen con ImageIO. Reporta una ruta inexistente o una imagen ilegible. |
| `src/Imagenes.java`, `extraerRGB` | Recorre de izquierda a derecha cada renglón, de arriba abajo. Escribe rojo, verde y azul de cada píxel en un arreglo. Omite alfa. En una imagen en escala de grises copia el nivel de gris a los tres canales, leído directo del raster porque `getRGB` aclararía los grises. |
| `src/Imagenes.java`, `guardar` | Reconstruye una imagen `TYPE_INT_RGB` con el ancho y el alto originales. Elige PNG o BMP por la extensión de salida. Si la carpeta de salida no existe, lo dice con un mensaje claro. |
| `src/Menu.java`, `main`, `elegir` y `pedirCifrador` | Lee con `Scanner` la operación, el cifrador de bloque (AES-128 o DES), el modo de operación (ECB, CBC o CFB) y la llave correspondiente. En CBC y CFB obtiene el IV antes de pedir las rutas de las imágenes. Rechaza que las rutas indiquen el mismo archivo. Encadena lectura, transformación de RGB y escritura. |
| `src/Menu.java`, `pedirHex` | Valida la longitud y los caracteres hexadecimales de la llave y del IV. Si la entrada es inválida, indica cuántos dígitos espera y vuelve a pedirla. Convierte una entrada válida a bytes. |
| `src/Menu.java`, `pedirSalida` | Pide la ruta de la imagen de salida y la vuelve a pedir si no termina en `.png` o `.bmp`. |
| `src/GenerarEjemplos.java`, `main` | Genera cinco PNG con colores planos, degradado, patrón repetido y tamaños de 101×77 y 4×4. |

## AES-128 paso a paso

Los pasos viven en `src/AES.java`. El estado es una matriz de 4 × 4 bytes guardada por columnas: el byte del renglón `r` y la columna `c` ocupa la posición `4 * c + r`.

1. **Expansión de la llave.** El constructor `AES` exige 16 bytes. `expandirLlave` forma 11 llaves de ronda. Al empezar cada llave, gira la palabra anterior de cuatro bytes, sustituye sus bytes con la caja S y aplica la constante de ronda. Cada palabra nueva resulta de un XOR con la palabra situada 16 bytes antes.
2. **AddRoundKey.** `sumarLlaveRonda` combina el estado con una llave de ronda mediante XOR. El mismo XOR deshace la operación.
3. **SubBytes.** `sustituirBytes` aplica la caja S byte por byte. El bloque estático construye la tabla a partir del inverso multiplicativo en GF(2^8) (el cero, que no tiene inverso, se queda en cero), seguido de una transformación afín que usa rotaciones, XOR y la constante `0x63`. Para descifrar usa la tabla inversa.
4. **ShiftRows.** `desplazarRenglones` gira el renglón `r` en `r` posiciones a la izquierda al cifrar y a la derecha al descifrar.
5. **MixColumns.** `mezclarColumnas` combina los cuatro bytes de cada columna con una matriz de coeficientes en GF(2^8). Al descifrar usa los coeficientes de la matriz inversa. `multiplicarCampo` implementa el producto con desplazamientos, XOR y reducción por el polinomio `0x11b`. `inversoCampo` usa ese producto para elevar a 254 al construir la caja S.
6. **Cifrado.** `cifrarBloque` aplica AddRoundKey con la llave inicial, nueve rondas de SubBytes → ShiftRows → MixColumns → AddRoundKey y una décima de SubBytes → ShiftRows → AddRoundKey.
7. **Descifrado.** `descifrarBloque` empieza con la llave de la ronda 10. Sigue con las rondas 9 a 1 en el orden InvShiftRows → InvSubBytes → AddRoundKey → InvMixColumns. Termina con InvShiftRows → InvSubBytes → AddRoundKey con la llave inicial.

## DES paso a paso

Los pasos viven en `src/DES.java`. El cifrador trabaja sobre bloques y llaves de 64 bits (8 bytes) empaquetados en valores `long` en orden big-endian (`bytesALong` y `longABytes`), usando `permutar` para reordenar bits según las tablas de FIPS 46-3.

DES funciona en ECB, CBC y CFB. Su bloque de 8 bytes da un segmento de 64 bits en CFB (CFB-64).

1. **Generación de subllaves.** El constructor `DES` exige 8 bytes. `generarSubllaves` aplica `PC1` para reducir la llave a 56 bits (descartando los 8 bits de paridad), la divide en dos mitades de 28 bits (`c` y `d`), rota ambas a la izquierda según `ROTACIONES` en cada ronda (`rotarIzquierda28`) y aplica `PC2` para obtener 16 subllaves de 48 bits.
2. **Permutación inicial.** `procesarBloque` reordena los 64 bits del bloque con `PERMUTACION_INICIAL` y separa las mitades izquierda y derecha de 32 bits.
3. **16 rondas Feistel.** En cada ronda, `funcionFeistel` expande la mitad derecha de 32 a 48 bits (`EXPANSION`), aplica XOR con la subllave de la ronda, sustituye cada grupo de 6 bits por 4 bits con las ocho tablas `CAJAS_S` y permuta los 32 bits resultantes con `PERMUTACION_P`. El resultado hace XOR con la mitad izquierda y las mitades se intercambian.
4. **Permutación final.** Al concluir las 16 rondas se invierten las mitades (`R16 || L16`) y se aplica `PERMUTACION_FINAL`, inversa de la permutación inicial.
5. **Cifrado y descifrado.** `cifrarBloque` y `descifrarBloque` comparten `procesarBloque`; al descifrar simplemente se recorren las 16 subllaves en orden inverso (de la 15 a la 0).

## CBC paso a paso

En `src/CBC.java`, `cifrar` y `descifrar` llaman a `transformar`. Ese método valida que el IV mida un bloque, copia los datos y procesa solo los bloques completos. La copia conserva el residuo tal como llegó.

1. **Cifrado.** `transformar` llama a `aplicarXor` para combinar el bloque original con el IV en el primer bloque y con el bloque cifrado anterior en los siguientes. Luego llama a `cifrarBloque` del cifrador de bloque y guarda el resultado.
2. **Descifrado.** `transformar` llama primero a `descifrarBloque`. Luego `aplicarXor` recupera el bloque original con el IV o con el bloque cifrado anterior, que se toma de los datos de entrada.

En ECB dos bloques originales iguales producen el mismo bloque cifrado con la misma llave. En CBC el XOR cambia la entrada del cifrador según el encadenamiento, por eso las regiones de color plano pierden el patrón visible en ECB.

## CFB paso a paso

En `src/CFB.java`, `cifrar` y `descifrar` llaman a `transformar`. El segmento tiene el tamaño del bloque del cifrador (CFB-128 con AES-128 y CFB-64 con DES).

1. **Inicio.** `transformar` toma el tamaño de `CifradorBloque.tamanoBloque`, valida que el IV mida un bloque y lo usa como bloque inicial (`C₀ = IV`).
2. **Cifrado.** `transformar` llama a `cifrarBloque` sobre el bloque cifrado anterior para obtener un bloque de flujo. Lo combina con el bloque original mediante XOR (`Cᵢ = Pᵢ XOR E(Cᵢ₋₁)`). El bloque de la salida alimenta el siguiente paso.
3. **Descifrado.** `transformar` también llama a `cifrarBloque` para obtener el flujo (`Pᵢ = Cᵢ XOR E(Cᵢ₋₁)`). Toma el bloque cifrado anterior de la entrada.
4. **Residuo.** Si quedan `r` bytes, `transformar` cifra el último bloque cifrado (o el IV si toda la entrada es residuo) y aplica XOR con los primeros `r` bytes de ese bloque de flujo. La salida conserva la longitud de la entrada.

## Manejo del IV en CBC y CFB

En `src/Menu.java`, `pedirIV` ofrece generar el IV con `SecureRandom` o capturarlo al cifrar, e imprime en hexadecimal el IV usado en cualquiera de las dos opciones. Al descifrar pide ese mismo IV. La captura usa `pedirHex` con dos dígitos por byte del bloque (32 en AES-128 y 16 en DES). ECB funciona sin IV.

## Limitaciones y pendientes

- ECB y CBC conservan el residuo sin cifrar. CFB lo cifra con los primeros bytes del último bloque de flujo. Los tres modos mantienen el tamaño sin agregar relleno.
- Se recuperan las dimensiones y los valores RGB leídos. La transparencia se descarta y la salida usa PNG o BMP para conservar los bytes que produce el modo de operación.
- Falta el cifrador de bloque Hill. Trabajará con un bloque de tres bytes y una matriz invertible módulo 256.
