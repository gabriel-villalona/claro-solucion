package com.claro.api.repository;
import com.claro.api.domain.Cliente;
import com.claro.api.conf.Database;

import java.sql.*;
import java.util.*;
public class ClienteRepository {
 private Cliente map(ResultSet r) throws SQLException { return new Cliente(r.getLong("id"),r.getString("nombre"),r.getString("email"),r.getString("pais")); }
 public List<Cliente> all() throws SQLException { var items=new ArrayList<Cliente>(); try(var c=Database.connection();var s=c.prepareStatement("SELECT * FROM clientes ORDER BY id");var r=s.executeQuery()){while(r.next()) items.add(map(r));} return items; }
 public Optional<Cliente> find(long id) throws SQLException { try(var c=Database.connection();var s=c.prepareStatement("SELECT * FROM clientes WHERE id=?")){s.setLong(1,id); try(var r=s.executeQuery()){return r.next()?Optional.of(map(r)):Optional.empty();}} }
 public Cliente create(Cliente v) throws SQLException { try(var c=Database.connection();var s=c.prepareStatement("INSERT INTO clientes(nombre,email,pais) VALUES(?,?,?)",new String[]{"id"})){s.setString(1,v.nombre());s.setString(2,v.email());s.setString(3,v.pais());s.executeUpdate();try(var k=s.getGeneratedKeys()){if(!k.next()) throw new SQLException("No se generó el identificador");return new Cliente(k.getLong(1),v.nombre(),v.email(),v.pais());}} }
 public boolean update(long id,Cliente v) throws SQLException {try(var c=Database.connection();var s=c.prepareStatement("UPDATE clientes SET nombre=?,email=?,pais=? WHERE id=?")){s.setString(1,v.nombre());s.setString(2,v.email());s.setString(3,v.pais());s.setLong(4,id);return s.executeUpdate()>0;}}
 public boolean delete(long id) throws SQLException {try(var c=Database.connection();var s=c.prepareStatement("DELETE FROM clientes WHERE id=?")){s.setLong(1,id);return s.executeUpdate()>0;}}
}
