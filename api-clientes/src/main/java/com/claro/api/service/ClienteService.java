package com.claro.api.service;
import com.claro.api.domain.Cliente;
import com.claro.api.repository.ClienteRepository;
import com.claro.api.exception.ApiException;

import java.sql.SQLException;
import java.util.List;
import java.util.Locale;
@lombok.RequiredArgsConstructor
public class ClienteService {
 private final ClienteRepository repo;
 private Cliente validate(Cliente c){
  if(c==null || c.nombre()==null || c.nombre().isBlank() || c.nombre().trim().length()>100 || c.email()==null || c.email().length()>150 || !c.email().matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$") || c.pais()==null || !c.pais().matches("[A-Za-z]{2}")) throw new ApiException(400,"Nombre, correo válido y código de país ISO de dos letras son obligatorios");
  return new Cliente(null,c.nombre().trim(),c.email().trim().toLowerCase(Locale.ROOT),c.pais().toUpperCase(Locale.ROOT));
 }
 public List<Cliente> all() throws SQLException{return repo.all();}
 public Cliente get(long id) throws SQLException{return repo.find(id).orElseThrow(()->new ApiException(404,"Cliente no encontrado"));}
 public Cliente create(Cliente c) throws SQLException{return repo.create(validate(c));}
 public Cliente update(long id, Cliente c) throws SQLException {var v=validate(c);if(!repo.update(id,v))throw new ApiException(404,"Cliente no encontrado");return new Cliente(id,v.nombre(),v.email(),v.pais());}
 public void delete(long id) throws SQLException{if(!repo.delete(id))throw new ApiException(404,"Cliente no encontrado");}
}
