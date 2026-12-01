# Estado del Proyecto Crypto

Ya funciona el recorrido completo por consola con AES-128 y ECB. Puedes usarlo para mostrar cómo un modo de operación transforma los píxeles RGB y por qué en ECB se distinguen las figuras de color plano.

## Términos

| Término | Significado |
| --- | --- |
| Cifrador de bloque | Transformación que usa una llave para convertir un bloque en otro del mismo tamaño y permite invertir esa operación. |
| Bloque | Secuencia del tamaño que fija el cifrador de bloque. AES trabaja con 16 bytes. |
| Llave | Valor secreto que determina la transformación. La de AES-128 tiene 16 bytes. |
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
| `src/Menu.java`, `main` y `elegir` | Lee con `Scanner` la operación, el cifrador de bloque y el modo de operación. Después de la llave pide la imagen de entrada y la de salida, y rechaza que sean el mismo archivo para no perder la original. Encadena lectura, transformación de RGB y escritura. |
| `src/Menu.java`, `pedirLlaveAES` | Comprueba los 32 dígitos hexadecimales, repite la pregunta si la entrada es inválida y convierte los dígitos válidos a 16 bytes. |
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

## Limitaciones y pendientes

- ECB conserva el residuo sin cifrar para mantener el tamaño. Los bloques iguales se cifran igual bajo la misma llave, por lo que se distinguen patrones de la imagen.
- Se recuperan las dimensiones y los valores RGB leídos. La transparencia se descarta y la salida usa PNG o BMP para conservar los bytes que produce el modo de operación.
- Faltan los modos de operación CBC y CFB, la captura y generación del IV para esos modos y los cifradores de bloque DES y Hill. Hill trabajará con un bloque de tres bytes y una matriz invertible módulo 256.
