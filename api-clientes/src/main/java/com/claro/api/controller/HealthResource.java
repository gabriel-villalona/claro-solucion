package com.claro.api.controller;
import com.claro.api.conf.Database;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.util.Map;
@Path("health") @Produces(MediaType.APPLICATION_JSON)
public class HealthResource {
 @GET @Path("live") public Map<String,String> live() {return Map.of("status","UP");}
 @GET @Path("ready") public Response ready() {
  if(!"api".equals(System.getenv().getOrDefault("SERVICE_ROLE","api"))) return Response.ok(Map.of("status","UP")).build();
  try(var c=Database.connection()) {if(c.isValid(2))return Response.ok(Map.of("status","UP")).build();}
  catch(java.sql.SQLException ignored) { }
  return Response.status(503).entity(Map.of("status","DOWN")).build();
 }
}
