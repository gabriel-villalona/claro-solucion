package do.claro.planes;
import jakarta.ws.rs.*;import jakarta.ws.rs.core.MediaType;import java.util.List;import java.math.BigDecimal;
@Path("api/planes") @Produces(MediaType.APPLICATION_JSON)
public class PlanesResource {
 @lombok.Value public static class Plan {int id;String nombre;BigDecimal precioMensual;String moneda;}
 @GET public List<Plan> all(){return List.of(new Plan(1,"Esencial",new BigDecimal("999.00"),"DOP"),new Plan(2,"Ilimitado",new BigDecimal("1499.00"),"DOP"));}
}
