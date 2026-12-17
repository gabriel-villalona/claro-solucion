package com.claro.planes;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class PlanCatalogTest {
    final PlanCatalog catalog = new PlanCatalog();

    @Test void contieneDosPlanesEnPesosDominicanos() {
        assertEquals(2, catalog.all().size());
        assertTrue(catalog.all().stream().allMatch(p -> "DOP".equals(p.getMoneda())));
    }

    @Test void buscaPorId() {
        var plan = catalog.find(2).orElseThrow();
        assertEquals("Ilimitado", plan.getNombre());
        assertEquals(new BigDecimal("1499.00"), plan.getPrecioMensual());
    }

    @ParameterizedTest @ValueSource(ints = {0, 3, -5, 999})
    void idInexistenteDevuelveVacio(int id) { assertTrue(catalog.find(id).isEmpty()); }

    @Test void listaInmutable() {
        assertThrows(UnsupportedOperationException.class, () -> catalog.all().clear());
    }
}
