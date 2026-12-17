package com.claro.api.service;

import com.claro.api.domain.Cliente;
import com.claro.api.exception.ApiException;
import com.claro.api.repository.ClienteRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ClienteServiceTest {
    @Mock ClienteRepository repo;
    ClienteService service;

    @BeforeEach void setUp() { service = new ClienteService(repo); }

    @Test @DisplayName("Crear normaliza nombre, correo y país antes de guardar")
    void crearNormalizaDatos() throws Exception {
        var expected = new Cliente(null, "Ana", "ana@example.com", "DO");
        when(repo.create(expected)).thenReturn(new Cliente(1L, "Ana", "ana@example.com", "DO"));

        var created = service.create(new Cliente(null, " Ana ", "ANA@example.com", "do"));

        assertEquals(1L, created.id());
        var captor = ArgumentCaptor.forClass(Cliente.class);
        verify(repo).create(captor.capture());
        assertNull(captor.getValue().id(), "el id del cuerpo se ignora");
        assertEquals("ana@example.com", captor.getValue().email());
        assertEquals("DO", captor.getValue().pais());
    }

    static Stream<Cliente> invalidos() {
        return Stream.of(
            null,
            new Cliente(null, null, "ana@example.com", "DO"),
            new Cliente(null, "   ", "ana@example.com", "DO"),
            new Cliente(null, "x".repeat(101), "ana@example.com", "DO"),
            new Cliente(null, "Ana", null, "DO"),
            new Cliente(null, "Ana", "sin-arroba", "DO"),
            new Cliente(null, "Ana", "ana@dominio", "DO"),
            new Cliente(null, "Ana", "a".repeat(140) + "@example.com", "DO"),
            new Cliente(null, "Ana", "ana@example.com", null),
            new Cliente(null, "Ana", "ana@example.com", "D"),
            new Cliente(null, "Ana", "ana@example.com", "DOM"),
            new Cliente(null, "Ana", "ana@example.com", "1A"));
    }

    @ParameterizedTest(name = "[{index}] {0}") @MethodSource("invalidos")
    @DisplayName("Datos inválidos devuelven 400 sin tocar el repositorio")
    void datosInvalidosSonRechazados(Cliente c) {
        var e = assertThrows(ApiException.class, () -> service.create(c));
        assertEquals(400, e.status);
        verifyNoInteractions(repo);
    }

    @Test void listarDelegaEnRepositorio() throws Exception {
        var items = List.of(new Cliente(1L, "Ana", "ana@example.com", "DO"));
        when(repo.all()).thenReturn(items);
        assertSame(items, service.all());
    }

    @Test void obtenerExistente() throws Exception {
        var ana = new Cliente(7L, "Ana", "ana@example.com", "DO");
        when(repo.find(7L)).thenReturn(Optional.of(ana));
        assertEquals(ana, service.get(7L));
    }

    @Test void clienteInexistenteEs404() throws Exception {
        when(repo.find(42L)).thenReturn(Optional.empty());
        assertEquals(404, assertThrows(ApiException.class, () -> service.get(42L)).status);
    }

    @Test void actualizarDevuelveDatosNormalizadosConId() throws Exception {
        when(repo.update(eq(5L), any())).thenReturn(true);
        var updated = service.update(5L, new Cliente(99L, "Luis ", "LUIS@Example.com", "us"));
        assertEquals(new Cliente(5L, "Luis", "luis@example.com", "US"), updated);
    }

    @Test void actualizarInexistenteEs404() throws Exception {
        when(repo.update(eq(8L), any())).thenReturn(false);
        var e = assertThrows(ApiException.class, () -> service.update(8L, new Cliente(null, "Ana", "ana@example.com", "DO")));
        assertEquals(404, e.status);
    }

    @Test void eliminarExistente() throws Exception {
        when(repo.delete(3L)).thenReturn(true);
        assertDoesNotThrow(() -> service.delete(3L));
        verify(repo).delete(3L);
    }

    @Test void eliminacionInexistenteEs404() throws Exception {
        when(repo.delete(99L)).thenReturn(false);
        assertEquals(404, assertThrows(ApiException.class, () -> service.delete(99L)).status);
    }

    @Test void erroresDeBaseDeDatosSePropagan() throws Exception {
        when(repo.all()).thenThrow(new SQLException("caída"));
        assertThrows(SQLException.class, () -> service.all());
    }
}
