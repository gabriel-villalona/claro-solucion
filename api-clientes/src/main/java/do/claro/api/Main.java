package do.claro.api;
import do.claro.api.controller.*;
import do.claro.api.exception.ErrorMapper;
import do.claro.api.filter.HttpMetricsFilter;
import org.glassfish.grizzly.http.server.HttpServer;
import org.glassfish.jersey.grizzly2.httpserver.GrizzlyHttpServerFactory;
import org.glassfish.jersey.server.ResourceConfig;
import org.glassfish.jersey.jackson.JacksonFeature;
import java.net.URI;
public class Main {
 public static ResourceConfig config(){return new ResourceConfig().register(ClientResource.class).register(IntegrationResource.class).register(HealthResource.class).register(MetricsResource.class).register(DocsResource.class).register(CorsFilter.class).register(HttpMetricsFilter.class).register(ErrorMapper.class).register(JacksonFeature.class);}
 public static void main(String[] args) throws Exception {HttpServer s=GrizzlyHttpServerFactory.createHttpServer(URI.create("http://0.0.0.0:8080/"),config());Runtime.getRuntime().addShutdownHook(new Thread(s::shutdownNow));Thread.currentThread().join();}
}
