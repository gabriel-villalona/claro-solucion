package com.claro.api.client;

import com.claro.api.exception.ApiException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.IOException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ExternalClientTest {
    @Mock HttpClient http;
    @Mock HttpResponse<String> response;
    ExternalClient client;
    HttpRequest request;

    @BeforeEach void setUp() {
        client = new ExternalClient(http);
        request = client.get("http://proveedor.test/api");
    }

    @Test void getConstruyeSolicitudGet() {
        assertEquals("GET", request.method());
        assertTrue(request.timeout().isPresent());
    }

    @Test @SuppressWarnings("unchecked")
    void respuesta2xxDevuelveCuerpo() throws Exception {
        when(response.statusCode()).thenReturn(200);
        when(response.body()).thenReturn("ok");
        when(http.send(eq(request), any(HttpResponse.BodyHandler.class))).thenReturn(response);
        assertEquals("ok", client.send(request));
    }

    @Test @SuppressWarnings("unchecked")
    void respuestaNo2xxEs502() throws Exception {
        when(response.statusCode()).thenReturn(500);
        when(http.send(eq(request), any(HttpResponse.BodyHandler.class))).thenReturn(response);
        assertEquals(502, assertThrows(ApiException.class, () -> client.send(request)).status);
    }

    @Test @SuppressWarnings("unchecked")
    void errorDeRedEs502() throws Exception {
        when(http.send(eq(request), any(HttpResponse.BodyHandler.class))).thenThrow(new IOException("connection refused"));
        var e = assertThrows(ApiException.class, () -> client.send(request));
        assertEquals(502, e.status);
        assertEquals("Proveedor externo no disponible", e.getMessage());
    }

    @Test @SuppressWarnings("unchecked")
    void interrupcionRestauraBanderaYEs502() throws Exception {
        when(http.send(eq(request), any(HttpResponse.BodyHandler.class))).thenThrow(new InterruptedException());
        try {
            assertEquals(502, assertThrows(ApiException.class, () -> client.send(request)).status);
            assertTrue(Thread.currentThread().isInterrupted());
        } finally {
            Thread.interrupted();
        }
    }
}
