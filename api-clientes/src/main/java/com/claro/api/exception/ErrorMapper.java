package com.claro.api.exception;
import com.claro.api.exception.ApiException;

import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.*;
import jakarta.ws.rs.ext.*;
import java.sql.SQLException;
import java.util.Map;
@Provider public class ErrorMapper implements ExceptionMapper<Throwable> {
 public Response toResponse(Throwable e){
  int status=e instanceof ApiException a?a.status:e instanceof WebApplicationException w?w.getResponse().getStatus():e instanceof SQLException s && "23505".equals(s.getSQLState())?409:500;
  String message=e instanceof ApiException?e.getMessage():status==409?"El correo ya está registrado":status>=500?"Error interno o servicio externo no disponible":"Solicitud inválida";
  return Response.status(status).type(MediaType.APPLICATION_JSON).entity(Map.of("status",status,"error",message)).build();
 }
}
