package com.claro.api.controller;

import com.claro.api.domain.Cliente;
import com.claro.api.exception.ApiException;
import com.claro.api.service.ClienteService;
import jakarta.ws.rs.core.UriBuilder;
import jakarta.ws.rs.core.UriInfo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.net.URI;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ClientResourceTest {
    @Mock ClienteService service;
    @Mock UriInfo uriInfo;
    ClientResource resource;

    @BeforeEach void setUp() { resource = new ClientResource(service); }

    @Test void listar() throws Exception {
        when(service.all()).thenReturn(List.of(new Cliente(1L, "Ana", "ana@example.com", "DO")));
        assertEquals(1, resource.all().size());
    }

    @Test void crearDevuelve201ConLocation() throws Exception {
        var entrada = new Cliente(null, "Ana", "ana@example.com", "DO");
        var creado = new Cliente(10L, "Ana", "ana@example.com", "DO");
        when(service.create(entrada)).thenReturn(creado);
        when(uriInfo.getAbsolutePathBuilder()).thenReturn(UriBuilder.fromUri("http://localhost:8080/api/clientes"));

        var response = resource.create(entrada, uriInfo);

        assertEquals(201, response.getStatus());
        assertEquals(URI.create("http://localhost:8080/api/clientes/10"), response.getLocation());
        assertEquals(creado, response.getEntity());
    }

    @Test void crearInvalidoPropagaError() throws Exception {
        when(service.create(any())).thenThrow(new ApiException(400, "inválido"));
        assertThrows(ApiException.class, () -> resource.create(new Cliente(null, "", "", ""), uriInfo));
        verifyNoInteractions(uriInfo);
    }

    @Test void obtenerYActualizarDelegan() throws Exception {
        var ana = new Cliente(2L, "Ana", "ana@example.com", "DO");
        when(service.get(2L)).thenReturn(ana);
        when(service.update(2L, ana)).thenReturn(ana);
        assertEquals(ana, resource.get(2L));
        assertEquals(ana, resource.update(2L, ana));
    }

    @Test void eliminarDevuelve204() throws Exception {
        assertEquals(204, resource.delete(4L).getStatus());
        verify(service).delete(4L);
    }
}
