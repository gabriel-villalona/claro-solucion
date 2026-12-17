package com.claro.productos;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

class ProductoCatalogTest {
    final ProductoCatalog catalog = new ProductoCatalog();

    @ParameterizedTest @CsvSource({"1, Internet hogar", "2, Telefonía móvil"})
    void productosConocidos(int id, String nombre) { assertEquals(nombre, catalog.nombre(id).orElseThrow()); }

    @ParameterizedTest @ValueSource(ints = {0, 3, -1, 99})
    void productoDesconocidoEsVacio(int id) { assertTrue(catalog.nombre(id).isEmpty()); }
}
