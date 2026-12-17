package com.claro.api.exception;

import jakarta.ws.rs.NotFoundException;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ErrorMapperTest {
    final ErrorMapper mapper = new ErrorMapper();

    @SuppressWarnings("unchecked")
    Map<String, Object> body(Throwable t) { return (Map<String, Object>) mapper.toResponse(t).getEntity(); }

    @Test void apiExceptionConservaEstadoYMensaje() {
        var r = mapper.toResponse(new ApiException(400, "mensaje"));
        assertEquals(400, r.getStatus());
        assertEquals("mensaje", body(new ApiException(400, "mensaje")).get("error"));
    }

    @Test void correoDuplicadoEs409() {
        var r = mapper.toResponse(new SQLException("dup", "23505"));
        assertEquals(409, r.getStatus());
        assertEquals("El correo ya está registrado", body(new SQLException("dup", "23505")).get("error"));
    }

    @Test void webApplicationExceptionUsaSuEstado() {
        assertEquals(404, mapper.toResponse(new NotFoundException()).getStatus());
        assertEquals("Solicitud inválida", body(new NotFoundException()).get("error"));
    }

    @Test void errorDesconocidoEs500SinDetalles() {
        var r = mapper.toResponse(new IllegalStateException("secreto interno"));
        assertEquals(500, r.getStatus());
        assertFalse(body(new IllegalStateException("secreto interno")).get("error").toString().contains("secreto"));
    }
}
