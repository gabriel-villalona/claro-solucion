package com.claro.api.controller;

import com.claro.api.client.ExternalClient;
import com.claro.api.exception.ApiException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.net.URI;
import java.net.http.HttpRequest;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class IntegrationResourceTest {
    static final String OK = "<soap:Envelope xmlns:soap=\"http://schemas.xmlsoap.org/soap/envelope/\"><soap:Body>"
        + "<GetProductResponse xmlns=\"urn:claro:productos\"><id>1</id><nombre>Internet hogar</nombre></GetProductResponse>"
        + "</soap:Body></soap:Envelope>";

    @Mock ExternalClient client;
    IntegrationResource resource;

    @BeforeEach void setUp() {
        System.setProperty("PLANES_URL", "http://planes.test");
        System.setProperty("PRODUCTOS_URL", "http://productos.test");
        resource = new IntegrationResource(client);
    }

    @AfterEach void tearDown() {
        System.clearProperty("PLANES_URL");
        System.clearProperty("PRODUCTOS_URL");
    }

    @Test void planesDevuelveElCuerpoDelProveedor() {
        var request = HttpRequest.newBuilder(URI.create("http://planes.test/api/planes")).build();
        when(client.get("http://planes.test/api/planes")).thenReturn(request);
        when(client.send(request)).thenReturn("[{\"id\":1}]");
        assertEquals("[{\"id\":1}]", resource.planes());
    }

    @Test void planesPropaga502() {
        when(client.get(any())).thenReturn(HttpRequest.newBuilder(URI.create("http://planes.test")).build());
        when(client.send(any())).thenThrow(new ApiException(502, "Proveedor externo no disponible"));
        assertEquals(502, assertThrows(ApiException.class, resource::planes).status);
    }

    @Test void productoConstruyeSobreSoapYMapeaRespuesta() {
        when(client.send(any())).thenReturn(OK);

        assertEquals(Map.of("id", "1", "nombre", "Internet hogar"), resource.producto(1));

        var captor = ArgumentCaptor.forClass(HttpRequest.class);
        verify(client).send(captor.capture());
        var sent = captor.getValue();
        assertEquals("POST", sent.method());
        assertEquals(URI.create("http://productos.test/soap/productos"), sent.uri());
        assertEquals("\"urn:claro:productos/GetProduct\"", sent.headers().firstValue("SOAPAction").orElseThrow());
        assertTrue(sent.headers().firstValue("Content-Type").orElseThrow().startsWith("text/xml"));
    }

    @ParameterizedTest @ValueSource(ints = {0, -1, Integer.MIN_VALUE})
    void idNoPositivoEs400SinLlamarAlProveedor(int id) {
        assertEquals(400, assertThrows(ApiException.class, () -> resource.producto(id)).status);
        verifyNoInteractions(client);
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "no es xml",
        "<soap:Envelope xmlns:soap=\"http://schemas.xmlsoap.org/soap/envelope/\"><soap:Body/></soap:Envelope>",
        "<!DOCTYPE x [<!ENTITY e SYSTEM \"file:///etc/passwd\">]><x>&e;</x>"
    })
    void respuestaSoapInvalidaEs502(String body) {
        when(client.send(any())).thenReturn(body);
        assertEquals(502, assertThrows(ApiException.class, () -> resource.producto(1)).status);
    }
}
