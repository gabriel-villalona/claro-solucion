package com.claro.productos;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.nio.charset.StandardCharsets;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SoapProcessorTest {
    @Mock ProductoCatalog catalog;
    SoapProcessor processor;

    @BeforeEach void setUp() { processor = new SoapProcessor(catalog); }

    static byte[] envelope(String idXml) {
        return ("<soap:Envelope xmlns:soap=\"http://schemas.xmlsoap.org/soap/envelope/\"><soap:Body>"
            + "<GetProduct xmlns=\"urn:claro:productos\">" + idXml + "</GetProduct></soap:Body></soap:Envelope>")
            .getBytes(StandardCharsets.UTF_8);
    }

    @Test void productoExistenteDevuelve200ConNombre() {
        when(catalog.nombre(5)).thenReturn(Optional.of("Televisión"));
        var r = processor.process(envelope("<id>5</id>"));
        assertEquals(200, r.status());
        assertTrue(r.body().contains("<GetProductResponse xmlns=\"urn:claro:productos\"><id>5</id><nombre>Televisión</nombre>"));
        verify(catalog).nombre(5);
    }

    @Test void idConEspaciosSeAcepta() {
        when(catalog.nombre(1)).thenReturn(Optional.of("Internet hogar"));
        assertEquals(200, processor.process(envelope("<id> 1 </id>")).status());
    }

    @Test void productoInexistenteDevuelveFault() {
        when(catalog.nombre(anyInt())).thenReturn(Optional.empty());
        var r = processor.process(envelope("<id>99</id>"));
        assertEquals(500, r.status());
        assertTrue(r.body().contains("<faultstring>Producto no encontrado</faultstring>"));
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "",
        "texto plano",
        "<soap:Envelope xmlns:soap=\"http://schemas.xmlsoap.org/soap/envelope/\"><soap:Body/></soap:Envelope>",
        "<soap:Envelope xmlns:soap=\"http://schemas.xmlsoap.org/soap/envelope/\"><soap:Body><GetProduct><id>1</id></GetProduct></soap:Body></soap:Envelope>",
        "<!DOCTYPE x [<!ENTITY e SYSTEM \"file:///etc/passwd\">]><x>&e;</x>"
    })
    void sobresInvalidosDevuelvenFaultSinConsultarCatalogo(String body) {
        var r = processor.process(body.getBytes(StandardCharsets.UTF_8));
        assertEquals(500, r.status());
        assertTrue(r.body().contains("Solicitud SOAP inválida"));
        verifyNoInteractions(catalog);
    }

    @ParameterizedTest @ValueSource(strings = {"<id>abc</id>", "", "<id>1</id><id>2</id>"})
    void idAusenteONoNumericoEsFault(String idXml) {
        assertEquals(500, processor.process(envelope(idXml)).status());
        verifyNoInteractions(catalog);
    }
}
