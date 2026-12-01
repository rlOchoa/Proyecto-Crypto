public interface CifradorBloque {
  byte[] cifrarBloque(byte[] bloque);
  byte[] descifrarBloque(byte[] bloque);
  int tamanoBloque();
}
