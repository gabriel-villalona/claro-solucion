package com.claro.planes;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PlanesResourceTest {
    @Mock PlanCatalog catalog;
    PlanesResource resource;
    final PlanCatalog.Plan premium = new PlanCatalog.Plan(9, "Premium", new BigDecimal("2500.00"), "DOP");

    @BeforeEach void setUp() { resource = new PlanesResource(catalog); }

    @Test void listarDevuelveLoQueDaElCatalogo() {
        when(catalog.all()).thenReturn(List.of(premium));
        assertEquals(List.of(premium), resource.all());
        verify(catalog).all();
    }

    @Test void obtenerExistenteEs200() {
        when(catalog.find(9)).thenReturn(Optional.of(premium));
        var r = resource.get(9);
        assertEquals(200, r.getStatus());
        assertEquals(premium, r.getEntity());
    }

    @Test void obtenerInexistenteEs404() {
        when(catalog.find(77)).thenReturn(Optional.empty());
        var r = resource.get(77);
        assertEquals(404, r.getStatus());
        assertEquals(Map.of("status", 404, "error", "Plan no encontrado"), r.getEntity());
    }

    @ParameterizedTest @ValueSource(ints = {0, -1})
    void idNoPositivoEs400SinConsultarCatalogo(int id) {
        assertEquals(400, resource.get(id).getStatus());
        verifyNoInteractions(catalog);
    }
}
