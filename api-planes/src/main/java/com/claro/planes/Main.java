package com.claro.planes;
import java.net.URI;import org.glassfish.jersey.grizzly2.httpserver.GrizzlyHttpServerFactory;import org.glassfish.jersey.server.ResourceConfig;import org.glassfish.jersey.jackson.JacksonFeature;
public class Main {
 public static ResourceConfig config(){return new ResourceConfig().register(new PlanesResource(new PlanCatalog())).register(DocsResource.class).register(CorsFilter.class).register(JacksonFeature.class);}
 public static void main(String[] args) throws Exception {var server=GrizzlyHttpServerFactory.createHttpServer(URI.create("http://0.0.0.0:8080/"),config());Runtime.getRuntime().addShutdownHook(new Thread(server::shutdownNow));Thread.currentThread().join();}
}
