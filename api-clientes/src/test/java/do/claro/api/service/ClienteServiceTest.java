package do.claro.api.service;
import do.claro.api.domain.Cliente;
import do.claro.api.repository.ClienteRepository;
import do.claro.api.exception.ApiException;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import java.util.Optional;
class ClienteServiceTest {
 @Test void crearNormalizaDatos() throws Exception {var repo=mock(ClienteRepository.class);var service=new ClienteService(repo);var expected=new Cliente(null,"Ana","ana@example.com","DO");when(repo.create(expected)).thenReturn(new Cliente(1L,"Ana","ana@example.com","DO"));assertEquals(1L,service.create(new Cliente(null," Ana ","ANA@example.com","do")).id());verify(repo).create(expected);}
 @Test void datosInvalidosSonRechazados() throws Exception {var repo=mock(ClienteRepository.class);var service=new ClienteService(repo);var e=assertThrows(ApiException.class,()->service.create(new Cliente(null,"","incorrecto","D")));assertEquals(400,e.status);verifyNoInteractions(repo);}
 @Test void clienteInexistenteEs404() throws Exception {var repo=mock(ClienteRepository.class);when(repo.find(42)).thenReturn(Optional.empty());var e=assertThrows(ApiException.class,()->new ClienteService(repo).get(42));assertEquals(404,e.status);}
 @Test void eliminacionInexistenteEs404() throws Exception {var repo=mock(ClienteRepository.class);assertEquals(404,assertThrows(ApiException.class,()->new ClienteService(repo).delete(99)).status);}
}
