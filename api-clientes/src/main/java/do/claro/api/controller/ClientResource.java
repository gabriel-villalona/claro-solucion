package do.claro.api.controller;
import do.claro.api.domain.Cliente;
import do.claro.api.repository.ClienteRepository;
import do.claro.api.service.ClienteService;

import jakarta.ws.rs.*;
import jakarta.ws.rs.core.*;
import java.sql.SQLException;
import java.util.List;
@Path("api/clientes") @Produces(MediaType.APPLICATION_JSON) @Consumes(MediaType.APPLICATION_JSON)
public class ClientResource {
 private final ClienteService service=new ClienteService(new ClienteRepository());
 @GET public List<Cliente> all() throws SQLException{return service.all();}
 @GET @Path("{id}") public Cliente get(@PathParam("id") long id) throws SQLException{return service.get(id);}
 @POST public Response create(Cliente c,@Context UriInfo uri) throws SQLException{var created=service.create(c);return Response.created(uri.getAbsolutePathBuilder().path(created.id().toString()).build()).entity(created).build();}
 @PUT @Path("{id}") public Cliente update(@PathParam("id") long id,Cliente c) throws SQLException{return service.update(id,c);}
 @DELETE @Path("{id}") public Response delete(@PathParam("id") long id) throws SQLException{service.delete(id);return Response.noContent().build();}
}
