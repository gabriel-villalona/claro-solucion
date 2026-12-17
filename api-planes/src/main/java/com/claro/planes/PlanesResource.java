package com.claro.planes;
import jakarta.ws.rs.*;import jakarta.ws.rs.core.*;import java.util.List;import java.util.Map;
@Path("api/planes") @Produces(MediaType.APPLICATION_JSON)
public class PlanesResource {
 private final PlanCatalog catalog;
 public PlanesResource(PlanCatalog catalog){this.catalog=catalog;}
 @GET public List<PlanCatalog.Plan> all(){return catalog.all();}
 @GET @Path("{id}") public Response get(@PathParam("id") int id){
  if(id<1)return error(400,"El id debe ser positivo");
  return catalog.find(id).map(p->Response.ok(p).build()).orElseGet(()->error(404,"Plan no encontrado"));
 }
 private static Response error(int status,String message){return Response.status(status).type(MediaType.APPLICATION_JSON).entity(Map.of("status",status,"error",message)).build();}
}
