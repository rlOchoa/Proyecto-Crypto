# Estado del Proyecto Crypto

La ventana permite cifrar y descifrar imágenes con AES-128, DES y Hill en ECB, CBC y CFB, y con RSA sin modo ni IV. ECB y la vista previa de RSA dejan visibles las figuras de color plano. En la imagen de colores planos, CBC y CFB las disimulan con AES y DES. Con Hill también las disimulan, pero dejan rayas en el fondo (ver Limitaciones conocidas).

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
| Hash SHA-256 | Valor de 32 bytes. En una imagen se calcula sobre sus bytes RGB. |
| Imagen recuperada | Resultado de descifrar la imagen cifrada. Con la llave y el IV correctos tiene los mismos bytes RGB que la original. |
| Llave pública | En RSA, el par (n, e). Sirve para cifrar y se puede dar a conocer. |
| Llave privada | En RSA, el par (n, d). Sirve para descifrar y se guarda en secreto. |
| Archivo .rsa | Archivo con el ancho, el alto y los bytes cifrados con RSA. No guarda la llave. |

## Partes comunes

| Archivo y método | Qué hace |
| --- | --- |
| `src/CifradorBloque.java`, `cifrarBloque`, `descifrarBloque` y `tamanoBloque` | La interfaz recibe un bloque, devuelve un bloque del mismo tamaño e informa el tamaño en bytes. El cifrador guarda la información de la llave al construirse. |
| `src/ECB.java`, `cifrar`, `descifrar` y `transformar` | El modo copia los datos, aplica el cifrador elegido a cada bloque completo y pone el resultado en la misma posición de la copia. El residuo se conserva sin cifrar. ECB trabaja sin IV. |
| `src/Imagenes.java`, `leer` | Abre la imagen con ImageIO, que reconoce BMP, PNG y JPG. Reporta una ruta inexistente o una imagen ilegible. |
| `src/Imagenes.java`, `extraerRGB` | Recorre de izquierda a derecha cada renglón, de arriba abajo. Escribe rojo, verde y azul de cada píxel en un arreglo. Omite alfa. Si el espacio de color es gris, lee la muestra del raster, la lleva a 0–255 y la copia a los tres canales; así evita que `getRGB` aclare los grises. En las demás imágenes usa `getRGB`. |
| `src/Imagenes.java`, `guardar` | Reconstruye una imagen `TYPE_INT_RGB` con el ancho y el alto originales. Elige PNG o BMP por la extensión de salida. Si la carpeta de salida no existe, lo dice con un mensaje claro. |
| `src/Imagenes.java`, `construir` | Arma una imagen `TYPE_INT_RGB` del ancho y el alto dados a partir de los bytes RGB, renglón por renglón. La usan `guardar` y los paneles de la ventana. |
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

En la ventana, el IV tiene su campo hexadecimal y su botón "Generar", que toma un bloque de `SecureRandom` con `Llaves.bytesAleatorios` (16 bytes en AES-128, 8 en DES y 3 en Hill). Se puede escribir a mano con dos dígitos por byte (32, 16 o 6). El campo solo está activo en CBC y CFB. Al descifrar se usa el IV que esté escrito, que debe ser el mismo con que se cifró. ECB funciona sin IV.

## SHA-256 paso a paso

Una función hash convierte datos de cualquier tamaño en un valor de tamaño fijo, aquí 32 bytes. Es de un solo sentido: no se puede obtener la entrada a partir del hash. Un cambio de un solo bit en la entrada cambia por completo la salida, y es muy difícil encontrar dos entradas con el mismo hash. Por eso la ventana compara el hash SHA-256 de la original con el de la recuperada: si coinciden, los bytes RGB son iguales. SHA-256 no cifra ni usa llave.

1. **Bloques.** En `src/SHA256.java`, `calcular` empieza con las ocho palabras de estado inicial de FIPS 180-4 y procesa bloques de 64 bytes en orden.
2. **Relleno.** En `src/SHA256.java`, `rellenar` copia los bytes restantes y agrega `0x80`. Deja ceros hasta la posición 56 del último bloque y guarda la longitud original en bits como un entero de 64 bits en orden big-endian. Usa uno o dos bloques finales.
3. **Expansión.** En `src/SHA256.java`, `expandirPalabras` lee las 16 palabras de 32 bits de un bloque en orden big-endian. Obtiene 48 palabras más a partir de las anteriores con rotaciones, desplazamientos y XOR (σ₀ y σ₁), y sumas módulo 2³².
4. **Rondas.** En `src/SHA256.java`, `procesarBloque` parte de las ocho palabras del estado y hace 64 rondas. Cada ronda usa una palabra expandida y una constante de FIPS 180-4. Aplica las rotaciones y XOR de Σ₀ y Σ₁, la elección (Ch) y la mayoría (Maj).
5. **Suma al estado.** En `src/SHA256.java`, `procesarBloque` suma las ocho palabras finales de las rondas a las palabras correspondientes del estado, módulo 2³². Ese estado alimenta el siguiente bloque.
6. **Salida.** En `src/SHA256.java`, `calcular` devuelve los 32 bytes del estado final en orden big-endian. `hexadecimal` los representa con 64 dígitos en minúsculas.

## RSA paso a paso

El motor de `src/RSA.java` cifra los bytes RGB de la imagen como en clase. La ventana usa p, q y e para generar la llave. Muestra una vista previa del cifrado y permite guardar y abrir archivos `.rsa`. Al descifrar compara la recuperada con la original mediante SHA-256 y el conteo de píxeles distintos.

1. **Primos p y q.** El usuario elige dos primos distintos. `desdePrimos` revisa con `esPrimo` que ninguno tenga un divisor entre 2 y su propia raíz cuadrada. Es la definición de primo, no una prueba probabilística. Cada primo es de a lo mucho 2³¹ − 1 (2147483647), así que cada revisión hace a lo mucho 46339 divisiones.
2. **Módulo.** n = pq. Debe ser mayor que 255 para que cada byte M cumpla 0 ≤ M < n. `tamanoBloque` devuelve k, los bytes que ocupa n.
3. **Indicatriz de Euler.** φ(n) = (p − 1)(q − 1).
4. **Exponente público.** El usuario elige e con 1 < e < φ(n). `mcd` aplica el algoritmo de Euclides y debe dar mcd(e, φ(n)) = 1.
5. **Exponente privado.** `inverso` aplica Euclides extendido y da d = e⁻¹ mod φ(n), es decir, ed ≡ 1 (mod φ(n)). En cada división actualiza el resto y el coeficiente de e. Si el último resto distinto de cero es 1, ese coeficiente reducido módulo φ(n) es d. La llave pública es (n, e) y la privada es (n, d).
6. **Cifrado.** `cifrar` toma cada byte como M y calcula C = Mᵉ mod n con `potenciaModular`, que eleva al cuadrado y multiplica según los bits del exponente. Cada C se escribe en k bytes big-endian. En el ejemplo de clase, p = 61, q = 53 y e = 17 dan n = 3233, φ(n) = 3120 y d = 2753. La A (65) da C = 65¹⁷ mod 3233 = 2790.
7. **Descifrado.** `descifrar` lee cada grupo de k bytes como C y calcula M = Cᵈ mod n. En el ejemplo, 2790²⁷⁵³ mod 3233 = 65. Con una llave equivocada M puede pasar de 255: se conserva el byte bajo, sin error.
8. **Por qué funciona.** Cᵈ ≡ (Mᵉ)ᵈ = Mᵉᵈ (mod n). Como ed = 1 + tφ(n), Mᵉᵈ = M·(M^φ(n))ᵗ. Por el teorema de Euler, si mcd(M, n) = 1, M^φ(n) ≡ 1 (mod n), así que Mᵉᵈ ≡ M (mod n). Si M comparte un factor con n (por ejemplo 0, 53 o 61 con n = 3233), también funciona: se revisa módulo p y módulo q por separado. La prueba lo confirma con los 256 valores de un byte.
9. **Archivo `.rsa` y vista previa.** `guardar` escribe el ancho y el alto como int de 4 bytes y después los bytes cifrados. La llave no se guarda. `leer` comprueba que haya ancho × alto × 3 × k bytes cifrados; si no, la llave y el archivo no coinciden. `vistaPrevia` muestra los bytes cifrados como píxeles RGB con el mismo ancho y completa con ceros el último renglón. Solo se muestra.

## Ventana

`src/Ventana.java` es la interfaz Swing. No cifra nada por sí misma: lee lo que escribe el usuario, llama a los cifradores y muestra el resultado. Así el motor (AES, DES, Hill, RSA, los modos y SHA-256) se prueba sin abrir la ventana.

1. **Armado.** `main` crea la ventana en el hilo de Swing. Arriba van los botones y el combo de algoritmo. Cada algoritmo tiene su tarjeta de llave en un `CardLayout`. En medio están los paneles Original, Cifrada y Recuperada. Abajo, el píxel bajo el cursor y la validación.
2. **Abrir.** "Abrir" lee la original con `Imagenes.leer` y saca sus bytes RGB con `extraerRGB`. Esos bytes son los que se cifran.
3. **Llave e IV.** `transformar` lee la llave de la tarjeta elegida. Con CBC o CFB también lee el IV. Un formato inválido lanza un error que `boton` muestra en un cuadro de diálogo.
4. **Cifrar.** Con AES-128, DES o Hill, `aplicarModo` pasa los bytes y el cifrador de bloque a ECB, CBC o CFB. Con RSA, un `SwingWorker` cifra en segundo plano para que la ventana no se congele.
5. **Descifrar.** Hace el camino inverso con la llave y el IV escritos en ese momento. El resultado es la imagen recuperada.
6. **Validación.** `actualizarValidacion` calcula el hash SHA-256 de los bytes RGB de la original y de la recuperada. Si son iguales dice "Coinciden"; si no, "No coinciden". También cuenta los píxeles distintos.
7. **Guardar.** La cifrada de AES-128, DES o Hill y la recuperada se guardan en PNG o BMP. La cifrada de RSA se guarda en un archivo .rsa.

| Archivo y método | Qué hace |
| --- | --- |
| `src/Ventana.java`, `main`, el constructor y `actualizarModo` | Abren la ventana en el hilo de Swing. Arriba van los botones, los datos de la original y el combo de AES-128, DES, Hill y RSA. Cada algoritmo tiene su tarjeta en un `CardLayout`. Con RSA se desactivan el modo y el IV. El IV solo se activa en CBC y CFB. En medio están los paneles Original, Cifrada y Recuperada. Abajo se ven el píxel bajo el cursor y la validación. |
| `src/Ventana.java`, `abrirOriginal` y `abrirCifrada` | La original admite BMP, PNG, JPG y JPEG. Se muestran su ruta, ancho × alto y tamaño en bytes con `Files.size`. Si la original trae canal alfa, un aviso dice que la transparencia se ignora. La cifrada admite PNG y BMP con `Imagenes.leer` o un `.rsa` con `RSA.leer` y la llave escrita. En ese caso se conserva el `RSA.Archivo` y `mostrarRSA` carga la vista previa en el centro. |
| `src/Ventana.java`, `cifrar`, `descifrar` y `transformar` | Se cifra la original y se descifra la cifrada en memoria. Con AES-128, DES o Hill, `transformar` lee la llave y el IV si hace falta y llama a `aplicarModo`. Con RSA se cifra en segundo plano y se descifran los bytes del archivo. Si se elige otro algoritmo para un archivo RSA o RSA para una imagen cifrada, se muestra un error. |
| `src/Ventana.java`, `tarjetaRSA` y `generarRSA` | La tarjeta inicia con p = 61, q = 53 y e = 17. "Generar" muestra n, φ(n) y d en decimal. Al cifrar, descifrar o abrir con RSA se vuelve a leer la llave y se actualizan los tres valores. Con una llave inválida los tres valores se borran. |
| `src/Ventana.java`, `leerRSA` | Quita los espacios de los extremos y lee p, q y e como enteros decimales. Indica qué campo está mal escrito y deja la validación de la llave a `RSA.desdePrimos`. |
| `src/Ventana.java`, `descifrarRSA` | Antes de descifrar comprueba que haya ancho × alto × 3 × k bytes. Si se cambió la llave por otra con distinto k, pide los valores de p, q y e usados al cifrar. |
| `src/Ventana.java`, `trabajarRSA` y `ocupadoRSA` | El hilo de Swing lee la llave y los datos. Un `SwingWorker` cifra o descifra mientras los botones están desactivados y se ve "Trabajando con RSA…". Al terminar, `done` restaura los controles y muestra la vista previa, la recuperada con su validación o el mensaje de error. |
| `src/Ventana.java`, `leerHex` | Quita los espacios de los extremos y exige el número exacto de dígitos hexadecimales: 32 en la llave de AES-128, 16 en la de DES y dos por byte del bloque en el IV. Si no, el mensaje dice cuántos dígitos espera. |
| `src/Ventana.java`, `leerHill` | Lee tres renglones de tres enteros de 0 a 255 separados por espacios. Un renglón inválido da un mensaje con su número. Después crea el `Hill`, cuyo constructor rechaza un determinante par. |
| `src/Ventana.java`, `aplicarModo` | Llama a ECB, CBC o CFB para cifrar o descifrar según el modo elegido. |
| `src/Ventana.java`, `guardar` | Guarda los bytes cifrados de RSA en `.rsa` con `RSA.guardar` y la llave con que se cifraron o abrieron, aunque después cambien p, q y e. Las demás cifradas y cualquier recuperada se guardan en `.png` o `.bmp` con `Imagenes.guardar`. Rechaza la ruta absoluta normalizada de la original o de la cifrada abiertas. Si el archivo de salida ya existe, pregunta antes de reemplazarlo. El mismo `JFileChooser` recuerda la última carpeta. |
| `src/Ventana.java`, `actualizarValidacion` y `contarDiferentes` | Tras descifrar, calculan el SHA-256 de los bytes RGB de la original y de la recuperada, dicen si coinciden y cuántos píxeles de cuántos difieren. Si las dimensiones no son iguales, lo dicen en lugar del conteo. Sin original abierta, solo muestran el hash de la recuperada. |
| `src/Ventana.java`, `PanelImagen` | Muestra una imagen a tamaño natural dentro de un `JScrollPane`. Pinta los bytes RGB con `Imagenes.construir`, así que la transparencia no se ve, igual que no se cifra. Al mover el cursor, `mostrarPixel` lee el RGB de los bytes del panel, no de `getRGB`, para que coincida con lo que se cifra. |
| `src/Ventana.java`, `boton` | Crea cada botón. Si su acción lanza un error de llave, IV, archivo o ruta, lo muestra con `JOptionPane` y la ventana sigue abierta. |

## Decisiones

Son deliberadas. Conviene no "arreglarlas" sin hablarlo antes.

- **A mano.** AES, DES, Hill, los tres modos, RSA y SHA-256 están escritos en `src/`, paso por paso. No se usan javax.crypto ni `MessageDigest`, porque lo que se evalúa es entender los algoritmos. De la biblioteca de Java solo se toman `BigInteger`, para guardar y operar números grandes en RSA (la potencia modular, el mcd y el inverso están escritos a mano), `SecureRandom`, para generar llaves e IVs, y `javax.imageio`, para leer y escribir imágenes. AES, DES y Hill implementan `CifradorBloque`, así que los modos sirven para cualquiera.
- **RSA con p, q y e dados.** Como en clase, el usuario escribe los primos p y q y el exponente e. El programa calcula n, φ(n) y d. No genera primos al azar.
- **Alcance.** AES es solo de 128 bits. DES ignora los bits de paridad de la llave. Los modos son ECB, CBC y CFB de bloque completo.
- **Hill módulo 256.** Cada canal RGB es un byte con 256 valores posibles. Con módulo 256, el producto de la matriz por un píxel devuelve tres valores que caben en los mismos tres bytes. Así Hill entrega bloques de bytes como AES y DES y comparte sus modos, incluido el XOR de CBC y CFB. La inversa se calcula con la adjunta y Euclides extendido.
- **Cifrado de imágenes sin relleno.** AES, DES y Hill conservan las dimensiones de la imagen. RSA ocupa k bytes por cada byte original y se guarda en un archivo aparte.
- **Residuo.** ECB y CBC lo dejan sin cifrar. CFB lo cifra.
- **JPG solo de entrada.** Las imágenes de salida son PNG o BMP. JPG comprime con pérdida y destruye el cifrado.
- **`javax.imageio` está permitido.** Solo lee y escribe imágenes; no es criptografía.
- **IV.** Se genera con `SecureRandom` o se escribe a mano. Queda visible en su campo para anotarlo.
- **Sin paquetes y sin herramienta de build.** Todo se compila con javac, sin dependencias externas. Los nombres van en español.
- **Pruebas.** Son clases de `pruebas/` con `assert`, sin JUnit. Se corren con `java -ea`.
- **Java 21.** Se compila con `javac --release 21` y requiere el JDK 21 o posterior. No se usan características nuevas del lenguaje.
- **SHA-256.** Está escrito a mano, sin `MessageDigest`. Para comparar imágenes, se calcula sobre los bytes de `Imagenes.extraerRGB`. Una imagen JPG y su versión recuperada en PNG pueden dar el mismo hash si coinciden los bytes RGB, aunque los archivos sean distintos.

## Limitaciones conocidas

- ECB y CBC dejan sin cifrar los últimos bytes que no completan un bloque. Pueden ser canales sueltos o píxeles enteros (en 101×77 con AES o DES es un píxel completo). Con Hill nunca hay residuo porque cada píxel RGB es un bloque completo.
- El canal alfa se ignora. La transparencia se pierde. Al abrir una original con canal alfa, la ventana avisa.
- La llave y el IV no se guardan dentro de la imagen cifrada. Hay que anotarlos aparte, junto con el cifrador y el modo. Con otra llave o IV de formato válido, descifrar no marca error: produce una imagen incorrecta.
- JPG no sirve de salida. Solo se acepta como entrada.
- Si la ruta de salida es un enlace a una imagen abierta, la ventana no lo reconoce como tal. Como el archivo existe, pregunta antes de reemplazarlo. Si se acepta, la entrada se sobrescribe.
- Con Hill, CBC y CFB dejan rayas en las zonas de color plano. Ahí el píxel original no cambia, así que cada bloque cifrado sale siempre de la misma función aplicada al anterior (Cᵢ = K·(P ⊕ Cᵢ₋₁) en CBC y Cᵢ = P ⊕ K·Cᵢ₋₁ en CFB) y la secuencia acaba repitiéndose. Con AES o DES ese ciclo es tan largo que no se nota. Con Hill es corto: multiplicar módulo 256 y hacer XOR hacen que cada bit de la salida dependa solo de ese bit y de los menores de la entrada. Por eso, mientras el color no cambia, el ciclo mide a lo mucho 896 píxeles (7 × 2⁷). Con la matriz del README y el IV 123456, el tramo inicial del fondo de `ejemplos/colores-planos.png` se repite cada 896 píxeles en CBC y en CFB; otros tramos dieron 448, 224 o 112. El periodo depende del color, la matriz y el bloque cifrado con que empieza el tramo. Es una debilidad de Hill, no un error de los modos. No se corrige porque Hill debe compartir los mismos modos que AES y DES.
- RSA cifra byte por byte y sin relleno. Cada valor de 0 a 255 siempre da el mismo C, así que funciona como una sustitución fija y deja ver el patrón, igual que ECB.
- p y q son de a lo mucho 2³¹ − 1, así que n mide a lo mucho 62 bits y se factoriza fácil. Con los primos del ejemplo basta probar divisores hasta 56. RSA real usa n de 2048 bits o más.
- El cifrado mide k veces la entrada: 2 bytes por byte con n = 3233 y 8 con n de 62 bits. Por eso no cabe en una imagen de las mismas dimensiones y se guarda en `.rsa`.
- RSA es lento con imágenes grandes. La ventana sigue respondiendo mientras trabaja, pero hay que esperar.

Tiempos con una imagen de 1024 × 768 (2.4 MB de bytes RGB). Se midieron con un Intel Core i5-12450H y Java 25; es la segunda corrida, con la JVM ya caliente. Los modos casi no cambian el tiempo.

| Cifrador | Cifrar | Descifrar |
| --- | --- | --- |
| AES-128 (ECB, CBC o CFB) | 0.3 s | 0.2 a 0.4 s |
| DES (ECB, CBC o CFB) | 0.3 s | 0.3 s |
| Hill (ECB, CBC o CFB) | 0.02 s | 0.02 s |
| RSA con p = 61, q = 53, e = 17 (archivo de 4.7 MB) | 1 s | 1.9 s |
| RSA con p = 2147483647, q = 2147483629, e = 65537 (archivo de 18.9 MB) | 4.3 s | 23 s |

## Demo

Guion para la exposición con la ventana. Antes de empezar, compila y ejecuta `mkdir -p salidas` y `java -cp compilado Ventana`. Las imágenes se guardan en `salidas/`, que no se sube al repositorio.

Llaves e IVs del guion:

| Cifrador | Llave | IV (CBC y CFB) |
| --- | --- | --- |
| AES-128 | `000102030405060708090a0b0c0d0e0f` | `00112233445566778899aabbccddeeff` |
| DES | `0123456789abcdef` | `0011223344556677` |
| Hill | `17 93 54` / `68 39 117` / `231 45 81` | `123456` |
| RSA | p = 61, q = 53, e = 17 (n = 3233, φ(n) = 3120, d = 2753) | no usa |

Llaves equivocadas: AES-128 `000102030405060708090a0b0c0d0e00` (cambia el último byte) y RSA con e = 7 (mismo n, d = 1783).

1. **Abrir (30 s).** "Abrir" → `ejemplos/colores-planos.png`, de 256 × 160. Señalar el rectángulo, el círculo y el triángulo sobre un fondo de un solo color. Pasar el cursor para mostrar el RGB de un píxel.
2. **AES-128 en ECB, CBC y CFB (2 min).** Escribir la llave. En CBC y CFB, escribir también el IV. En cada modo: "Cifrar", "Descifrar" y leer la validación: "Coinciden" y 0 píxeles distintos. Guardar cada cifrada, por ejemplo `salidas/demo-aes-ecb.png`.
   - ECB deja ver las tres figuras con rayas verticales. Cada bloque de 16 bytes del fondo es igual, así que su bloque cifrado también es igual.
   - CBC y CFB dan ruido parejo. El XOR con el bloque cifrado anterior hace que dos bloques originales iguales den bloques cifrados distintos.
3. **DES en los tres modos (2 min).** Lo mismo con la llave e IV de DES. Se ve igual que AES: ECB deja ver las figuras y CBC y CFB no. El bloque es de 8 bytes en lugar de 16.
4. **Hill en los tres modos (2 min).** Escribir la matriz en los tres renglones y el IV `123456`.
   - ECB deja las figuras nítidas y solo cambia los colores. Cada píxel es un bloque, así que Hill en ECB es una sustitución de colores.
   - CBC y CFB dan ruido, pero con bandas de rayas en el fondo. Es el ciclo corto de Hill explicado en Limitaciones conocidas: Hill es lineal y sus bits bajos no se mezclan con los altos.
5. **RSA (1 min).** Elegir RSA. Los campos ya traen 61, 53 y 17. "Generar" muestra n = 3233, φ(n) = 3120 y d = 2753. La llave pública es (3233, 17) y la privada es (3233, 2753). "Cifrar": la vista previa es el doble de alta porque cada byte ocupa k = 2 bytes, pero el patrón de colores se ve, como en ECB, porque cada byte siempre da el mismo C. Guardar `salidas/demo-rsa.rsa`. "Descifrar": "Coinciden".
6. **Llave equivocada (1 min).** Volver a AES-128 en CBC, cifrar con la llave correcta, cambiar la llave por la equivocada y descifrar. La recuperada es ruido y la validación dice "No coinciden". Con RSA pasa lo mismo si se cambia e por 7 antes de "Descifrar". Ningún cifrador marca error: sin la llave correcta solo sale otra imagen.

Duración: unos 9 minutos. El cálculo tarda menos de 0.2 s por combinación con esta imagen; el tiempo se va en escribir llaves, hacer clic y comentar. Si hay menos tiempo, en los pasos 2 y 3 basta mostrar ECB y CBC (unos 7 minutos).

## Qué falta pulir

La matemática de los cifradores no se toca. No quedan pendientes abiertos en GitHub para la entrega.
