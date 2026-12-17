package com.claro.productos;
import java.util.Map;import java.util.Optional;
/** Catálogo en memoria del proveedor simulado de productos. */
public class ProductoCatalog {
 private static final Map<Integer,String> PRODUCTOS=Map.of(1,"Internet hogar",2,"Telefonía móvil");
 public Optional<String> nombre(int id){return Optional.ofNullable(PRODUCTOS.get(id));}
}
