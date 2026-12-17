package com.claro.planes;
import java.math.BigDecimal;import java.util.List;import java.util.Optional;
/** Catálogo en memoria del proveedor simulado de planes. */
public class PlanCatalog {
 @lombok.Value public static class Plan {int id;String nombre;BigDecimal precioMensual;String moneda;}
 private static final List<Plan> PLANES=List.of(new Plan(1,"Esencial",new BigDecimal("999.00"),"DOP"),new Plan(2,"Ilimitado",new BigDecimal("1499.00"),"DOP"));
 public List<Plan> all(){return PLANES;}
 public Optional<Plan> find(int id){return PLANES.stream().filter(p->p.getId()==id).findFirst();}
}
