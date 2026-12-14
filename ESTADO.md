# Estado del Proyecto Crypto

El menú permite cifrar y descifrar imágenes con AES-128, DES y Hill en ECB, CBC y CFB. ECB deja visibles las figuras de color plano. En la imagen de colores planos, CBC y CFB las disimulan con AES y DES. Con Hill también las disimulan, pero dejan rayas en el fondo (ver Limitaciones conocidas).

## Términos

| Término | Significado |
| --- | --- |
| Cifrador de bloque | Transformación que usa una llave para convertir un bloque en otro del mismo tamaño y permite invertir esa operación. |
| Bloque | Secuencia del tamaño que fija el cifrador de bloque. AES trabaja con 16 bytes, DES con 8 y Hill con 3 (un píxel RGB). |
| Llave | Valor secreto que determina la transformación. La de AES-128 tiene 16 bytes, la de DES tiene 8 bytes y la de Hill es una matriz 3×3 invertible módulo 256. |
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
| `src/Imagenes.java`, `leer` | Abre la imagen con ImageIO, que reconoce BMP, PNG y JPG. Reporta una ruta inexistente o una imagen ilegible. |
| `src/Imagenes.java`, `extraerRGB` | Recorre de izquierda a derecha cada renglón, de arriba abajo. Escribe rojo, verde y azul de cada píxel en un arreglo. Omite alfa. Si el espacio de color es gris, lee la muestra del raster, la lleva a 0–255 y la copia a los tres canales; así evita que `getRGB` aclare los grises. En las demás imágenes usa `getRGB`. |
| `src/Imagenes.java`, `guardar` | Reconstruye una imagen `TYPE_INT_RGB` con el ancho y el alto originales. Elige PNG o BMP por la extensión de salida. Si la carpeta de salida no existe, lo dice con un mensaje claro. |
| `src/Menu.java`, `main`, `elegir` y `pedirCifrador` | Lee con `Scanner`, en este orden: la operación, el cifrador de bloque (1. AES-128, 2. DES, 3. Hill), el modo de operación (ECB, CBC o CFB), la llave, el IV en CBC y CFB, la ruta de entrada y la ruta de salida. Después abre la entrada. Rechaza la misma ruta absoluta ya normalizada; dos rutas distintas que llevan al mismo archivo por un enlace no se detectan. Encadena lectura, transformación de RGB y escritura. Hace una sola operación y termina. Un error de imagen o de rutas se muestra como mensaje y también termina el programa, igual que si se acaba la entrada. |
| `src/Menu.java`, `pedir` | Muestra un mensaje, lee una línea y le quita los espacios de los extremos. Todas las capturas pasan por aquí. |
| `src/Menu.java`, `pedirIV` | Obtiene el IV en CBC y CFB (ver Manejo del IV). |
| `src/Menu.java`, `pedirHex` | Valida la longitud y los caracteres hexadecimales de la llave AES o DES y del IV. Si la entrada es inválida, indica cuántos dígitos espera y vuelve a pedirla. Convierte una entrada válida a bytes. |
| `src/Menu.java`, `pedirHill` y `pedirRenglonHill` | Piden la matriz de Hill en tres renglones de tres enteros entre 0 y 255. Repiten un renglón inválido y, si el constructor rechaza la matriz, muestran el motivo y piden los tres renglones otra vez. |
| `src/Menu.java`, `pedirSalida` | Pide la ruta de la imagen de salida y la vuelve a pedir si no termina en `.png` o `.bmp` (sin distinguir mayúsculas). |
| `src/GenerarEjemplos.java`, `main` | Crea la carpeta `ejemplos` si falta y genera cinco PNG: colores planos, degradado, patrón repetido, 101×77 y 4×4. Los dos últimos son degradados. Sobrescribe los que ya existan. |
| `src/GenerarEjemplos.java`, `coloresPlanos`, `degradado`, `patronRepetido` y `guardar` | Los tres primeros dibujan las imágenes. `guardar` las escribe usando `extraerRGB` y el `guardar` de `Imagenes`. |
| `src/Llaves.java`, `bytesAleatorios` | Devuelve la cantidad pedida de bytes de `SecureRandom`. Da la llave de AES (16 bytes), la de DES (8 bytes) y el IV (un bloque). |
| `src/Llaves.java`, `matrizHill` | Sortea matrices 3×3 con valores de 0 a 255 hasta que `new Hill(m)` acepta una. No repite el cálculo del determinante: lo hace el constructor de Hill. |

## AES-128 paso a paso

Los pasos viven en `src/AES.java`. El estado es una matriz de 4 × 4 bytes guardada por columnas: el byte del renglón *r* y la columna *c* ocupa la posición 4·*c* + *r*.

1. **Expansión de la llave.** El constructor `AES` exige 16 bytes. `expandirLlave` copia la llave inicial y forma 10 llaves de ronda más. Al empezar cada una de esas diez, gira la palabra anterior de cuatro bytes, sustituye sus bytes con la caja S y aplica la constante de ronda. Cada palabra nueva es el XOR de la palabra anterior (ya transformada, si empieza una llave) con la palabra situada 16 bytes antes.
2. **AddRoundKey.** `sumarLlaveRonda` combina el estado con una llave de ronda mediante XOR. El mismo XOR deshace la operación.
3. **SubBytes.** `sustituirBytes` aplica la caja S byte por byte. El bloque estático construye la tabla a partir del inverso multiplicativo en GF(2^8) (el cero, que no tiene inverso, se queda en cero), seguido de una transformación afín que usa rotaciones, XOR y la constante `0x63`. Para descifrar usa la tabla inversa.
4. **ShiftRows.** `desplazarRenglones` gira el renglón *r* en *r* posiciones a la izquierda al cifrar y a la derecha al descifrar.
5. **MixColumns.** `mezclarColumnas` combina los cuatro bytes de cada columna con una matriz de coeficientes en GF(2^8). Al descifrar usa los coeficientes de la matriz inversa. `multiplicarCampo` implementa el producto con desplazamientos, XOR y reducción por el polinomio `0x11b`. `inversoCampo` usa ese producto para elevar a 254 al construir la caja S.
6. **Cifrado.** `cifrarBloque` aplica AddRoundKey con la llave inicial, nueve rondas de SubBytes → ShiftRows → MixColumns → AddRoundKey y una décima de SubBytes → ShiftRows → AddRoundKey.
7. **Descifrado.** `descifrarBloque` empieza con la llave de la ronda 10. Sigue con las rondas 9 a 1 en el orden InvShiftRows → InvSubBytes → AddRoundKey → InvMixColumns. Termina con InvShiftRows → InvSubBytes → AddRoundKey con la llave inicial.

## DES paso a paso

Los pasos viven en `src/DES.java`. El cifrador trabaja sobre bloques y llaves de 64 bits (8 bytes) empaquetados en valores `long` en orden big-endian (`bytesALong` y `longABytes`), usando `permutar` para reordenar bits según las tablas de FIPS 46-3.

DES funciona en ECB, CBC y CFB. Su bloque de 8 bytes da un segmento de 64 bits en CFB (CFB-64).

1. **Generación de subllaves.** El constructor `DES` exige 8 bytes. `generarSubllaves` aplica `PC1` para reducir la llave a 56 bits (descartando los 8 bits de paridad), la divide en dos mitades de 28 bits (`c` y `d`), rota ambas a la izquierda según `ROTACIONES` en cada ronda (`rotarIzquierda28`) y aplica `PC2` para obtener 16 subllaves de 48 bits.
2. **Permutación inicial.** `procesarBloque` reordena los 64 bits del bloque con `PERMUTACION_INICIAL` y separa las mitades izquierda y derecha de 32 bits.
3. **16 rondas Feistel.** En cada ronda, `funcionFeistel` expande la mitad derecha de 32 a 48 bits (`EXPANSION`), aplica XOR con la subllave de la ronda, sustituye cada grupo de 6 bits por 4 bits con las ocho tablas `CAJAS_S` y permuta los 32 bits resultantes con `PERMUTACION_P`. El resultado hace XOR con la mitad izquierda y las mitades se intercambian.
4. **Permutación final.** Al concluir las 16 rondas se invierten las mitades (R16 ‖ L16) y se aplica `PERMUTACION_FINAL`, inversa de la permutación inicial.
5. **Cifrado y descifrado.** `cifrarBloque` y `descifrarBloque` comparten `procesarBloque`; al descifrar simplemente se recorren las 16 subllaves en orden inverso (de la 15 a la 0).

## Hill paso a paso

`tamanoBloque` devuelve 3: cada píxel RGB ocupa exactamente un bloque. En Decisiones se explica por qué es módulo 256.

1. **Validación.** El constructor en `src/Hill.java` copia los nueve enteros entre 0 y 255. Calcula el determinante con los cofactores del primer renglón. Para que tenga inverso módulo 256, el determinante debe ser coprimo con 256. Como 256 es potencia de 2, basta comprobar que el determinante sea impar.
2. **Inverso del determinante.** En `src/Hill.java`, `inversoMultiplicativo` aplica Euclides extendido a 256 y al determinante reducido. Actualiza los restos y el coeficiente del determinante en cada división. Cuando el último resto distinto de cero es 1, ese coeficiente reducido módulo 256 es el inverso multiplicativo.
3. **Adjunta e inversa.** En `src/Hill.java`, `adjunta` calcula los cofactores y los coloca transpuestos. El constructor multiplica cada entrada de la adjunta por el inverso del determinante y usa `normalizar` para llevarla al intervalo de 0 a 255.
4. **Cifrado y descifrado.** En `src/Hill.java`, `cifrarBloque` llama a `multiplicar` con la llave, y `descifrarBloque` lo llama con la inversa. `multiplicar` toma los tres bytes RGB como vector columna, multiplica cada renglón de la matriz por ese vector y reduce cada suma módulo 256.

## CBC paso a paso

En `src/CBC.java`, `cifrar` y `descifrar` llaman a `transformar`. Ese método valida que el IV mida un bloque, copia los datos y procesa solo los bloques completos. La copia conserva el residuo tal como llegó.

1. **Cifrado.** `transformar` llama a `aplicarXor` para combinar el bloque original con el IV en el primer bloque y con el bloque cifrado anterior en los siguientes. Luego llama a `cifrarBloque` del cifrador de bloque y guarda el resultado.
2. **Descifrado.** `transformar` llama primero a `descifrarBloque`. Luego `aplicarXor` recupera el bloque original con el IV o con el bloque cifrado anterior, que se toma de los datos de entrada.

En ECB dos bloques originales iguales producen el mismo bloque cifrado con la misma llave. En CBC la entrada del cifrador depende del bloque previo a través del XOR, incluso en zonas de color plano.

## CFB paso a paso

En `src/CFB.java`, `cifrar` y `descifrar` llaman a `transformar`. El segmento tiene el tamaño del bloque del cifrador (CFB-128 con AES-128, CFB-64 con DES y CFB-24 con Hill).

1. **Inicio.** `transformar` toma el tamaño con `tamanoBloque`, valida que el IV mida un bloque y lo usa como bloque inicial (C₀ = IV).
2. **Cifrado.** `transformar` llama a `cifrarBloque` sobre el bloque cifrado anterior para obtener un bloque de flujo. Lo combina con el bloque original mediante XOR (Cᵢ = Pᵢ ⊕ E(Cᵢ₋₁)). El bloque de la salida alimenta el siguiente paso.
3. **Descifrado.** `transformar` también llama a `cifrarBloque` para obtener el flujo (Pᵢ = Cᵢ ⊕ E(Cᵢ₋₁)). Toma el bloque cifrado anterior de la entrada.
4. **Residuo.** Si quedan *r* bytes, `transformar` cifra el último bloque cifrado (o el IV si toda la entrada es residuo) y aplica XOR con los primeros *r* bytes de ese bloque de flujo. La salida conserva la longitud de la entrada.

## Manejo del IV en CBC y CFB

En `src/Menu.java`, `pedirIV` ofrece generar el IV con `SecureRandom` o capturarlo al cifrar, e imprime en hexadecimal el IV usado en cualquiera de las dos opciones. Al descifrar pide ese mismo IV. La captura usa `pedirHex` con dos dígitos por byte del bloque (32 en AES-128, 16 en DES y 6 en Hill). ECB funciona sin IV.

## RSA paso a paso

El motor cifra los bytes RGB de la imagen. Vive en `src/RSA.java` y sigue los pasos vistos en clase. Todavía no se usa desde el menú.

1. **Primos p y q.** El usuario elige dos primos distintos. `desdePrimos` revisa con `esPrimo` que ninguno tenga un divisor entre 2 y su propia raíz cuadrada. Es la definición de primo, no una prueba probabilística. Cada primo es de a lo mucho 2³¹ − 1 (2147483647), así que cada revisión hace a lo mucho 46339 divisiones.
2. **Módulo.** n = pq. Debe ser mayor que 255 para que cada byte M cumpla 0 ≤ M < n. `tamanoBloque` devuelve k, los bytes que ocupa n.
3. **Indicatriz de Euler.** φ(n) = (p − 1)(q − 1).
4. **Exponente público.** El usuario elige e con 1 < e < φ(n). `mcd` aplica el algoritmo de Euclides y debe dar mcd(e, φ(n)) = 1.
5. **Exponente privado.** `inverso` aplica Euclides extendido y da d = e⁻¹ mod φ(n), es decir, ed ≡ 1 (mod φ(n)). En cada división actualiza el resto y el coeficiente de e. Si el último resto distinto de cero es 1, ese coeficiente reducido módulo φ(n) es d. La llave pública es (n, e) y la privada es (n, d).
6. **Cifrado.** `cifrar` toma cada byte como M y calcula C = Mᵉ mod n con `potenciaModular`, que eleva al cuadrado y multiplica según los bits del exponente. Cada C se escribe en k bytes big-endian. En el ejemplo de clase, p = 61, q = 53 y e = 17 dan n = 3233, φ(n) = 3120 y d = 2753. La A (65) da C = 65¹⁷ mod 3233 = 2790.
7. **Descifrado.** `descifrar` lee cada grupo de k bytes como C y calcula M = Cᵈ mod n. En el ejemplo, 2790²⁷⁵³ mod 3233 = 65. Con una llave equivocada M puede pasar de 255: se conserva el byte bajo, sin error.
8. **Por qué funciona.** Cᵈ ≡ (Mᵉ)ᵈ = Mᵉᵈ (mod n). Como ed = 1 + tφ(n), Mᵉᵈ = M·(M^φ(n))ᵗ. Por el teorema de Euler, si mcd(M, n) = 1, M^φ(n) ≡ 1 (mod n), así que Mᵉᵈ ≡ M (mod n). Si M comparte un factor con n (por ejemplo 0, 53 o 61 con n = 3233), también funciona: se revisa módulo p y módulo q por separado. La prueba lo confirma con los 256 valores de un byte.
9. **Archivo `.rsa` y vista previa.** `guardar` escribe el ancho y el alto como int de 4 bytes y después los bytes cifrados. La llave no se guarda. `leer` comprueba que haya ancho × alto × 3 × k bytes cifrados; si no, la llave y el archivo no coinciden. `vistaPrevia` muestra los bytes cifrados como píxeles RGB con el mismo ancho y completa con ceros el último renglón. Solo se muestra.

## Decisiones

Son deliberadas. Conviene no "arreglarlas" sin hablarlo antes.

- **A mano.** AES, DES y Hill no usan javax.crypto, porque lo que se evalúa es entender los algoritmos. Los tres implementan `CifradorBloque`, así que los modos sirven para cualquiera.
- **Alcance.** AES es solo de 128 bits. DES ignora los bits de paridad de la llave. Los modos son ECB, CBC y CFB de bloque completo.
- **Hill módulo 256.** Cada canal RGB es un byte con 256 valores posibles. Con módulo 256, el producto de la matriz por un píxel devuelve tres valores que caben en los mismos tres bytes. Así Hill entrega bloques de bytes como AES y DES y comparte sus modos, incluido el XOR de CBC y CFB. La inversa se calcula con la adjunta y Euclides extendido.
- **Sin relleno.** No se agregan bytes, para que la imagen cifrada tenga las mismas dimensiones que la original.
- **Residuo.** ECB y CBC lo dejan sin cifrar. CFB lo cifra.
- **JPG solo de entrada.** La salida es PNG o BMP. JPG comprime con pérdida y destruye el cifrado.
- **`javax.imageio` está permitido.** Solo lee y escribe imágenes; no es criptografía.
- **IV.** Al cifrar se puede generar con `SecureRandom` o capturar. En los dos casos se imprime.
- **Sin paquetes y sin herramienta de build.** Todo se compila con javac, sin dependencias externas. Los nombres van en español.
- **Pruebas.** Son clases de `pruebas/` con `assert`, sin JUnit. Se corren con `java -ea`.
- **Java 17.** Se compila con javac --release 17.

## Limitaciones conocidas

- ECB y CBC dejan sin cifrar los últimos bytes que no completan un bloque. Pueden ser canales sueltos o píxeles enteros (en 101×77 con AES o DES es un píxel completo). Con Hill nunca hay residuo porque cada píxel RGB es un bloque completo.
- El canal alfa se ignora. La transparencia se pierde y el programa no avisa.
- La llave y el IV no se guardan dentro de la imagen cifrada. Hay que anotarlos aparte, junto con el cifrador y el modo. Con otra llave o IV de formato válido, descifrar no marca error: produce una imagen incorrecta.
- JPG no sirve de salida. Solo se acepta como entrada.
- Si la ruta de salida lleva al mismo archivo que la de entrada por un enlace, el menú no lo detecta y la entrada se sobrescribe.
- Con Hill, CBC y CFB dejan rayas en las zonas de color plano. Ahí el píxel original no cambia, así que cada bloque cifrado sale siempre de la misma función aplicada al anterior (Cᵢ = K·(P ⊕ Cᵢ₋₁) en CBC y Cᵢ = P ⊕ K·Cᵢ₋₁ en CFB) y la secuencia acaba repitiéndose. Con AES o DES ese ciclo es tan largo que no se nota. Con Hill es corto: multiplicar módulo 256 y hacer XOR hacen que cada bit de la salida dependa solo de ese bit y de los menores de la entrada. Por eso, mientras el color no cambia, el ciclo mide a lo mucho 896 píxeles (7 × 2⁷). Con la matriz del README y el IV 123456, el tramo inicial del fondo de `ejemplos/colores-planos.png` se repite cada 896 píxeles en CBC y en CFB; otros tramos dieron 448, 224 o 112. El periodo depende del color, la matriz y el bloque cifrado con que empieza el tramo. Es una debilidad de Hill, no un error de los modos. No se corrige porque Hill debe compartir los mismos modos que AES y DES.
- RSA cifra byte por byte y sin relleno. Cada valor de 0 a 255 siempre da el mismo C, así que funciona como una sustitución fija y deja ver el patrón, igual que ECB.
- p y q son de a lo mucho 2³¹ − 1, así que n mide a lo mucho 62 bits y se factoriza fácil. Con los primos del ejemplo basta probar divisores hasta 56. RSA real usa n de 2048 bits o más.
- El cifrado mide k veces la entrada: 2 bytes por byte con n = 3233 y 8 con n de 62 bits. Por eso no cabe en una imagen de las mismas dimensiones y se guarda en `.rsa`.
- Con p = 2147483647, q = 2147483629 y e = 65537, una imagen de 256 × 160 tarda unos 0.2 s en cifrar y 0.9 s en descifrar.

## Qué falta pulir

La matemática de los cifradores no se toca. Los pendientes están en GitHub:

- **Menú (#9).** Falta poder regresar al menú o salir en cualquier paso. Hoy se hace una sola operación y el programa termina. Ya se vuelve a pedir una opción inválida, un renglón de Hill inválido o una matriz sin inversa. Una llave AES o DES o un IV mal escritos ya dicen cuántos dígitos hexadecimales se esperan.
- **Imágenes (#10).** Un archivo que no existe o que no es imagen ya da un mensaje, pero el programa termina; hay que revisar ese caso. Falta avisar que la transparencia se ignora, preguntar antes de sobrescribir un archivo (eso también cubre el caso del enlace a la entrada) y probar una imagen grande anotando cuánto tarda. La salida JPG ya se rechaza.
- **README y estado (#11).** Seguir el README en otra computadora con Java 17 o más nuevo. Corregir lo confuso. Revisar que el README, este documento y el menú usen las mismas palabras.
- **Demo (#12).** Hacer el guion: cifrar la imagen de colores planos con AES, DES y Hill en los tres modos, comparar y mostrar que al descifrar se recuperan los mismos píxeles RGB. Anotar las llaves e IVs de ejemplo, guardar las imágenes y comprobar que quepa en el tiempo de la exposición.
