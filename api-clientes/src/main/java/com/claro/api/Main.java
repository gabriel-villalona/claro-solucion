package com.claro.api;
import com.claro.api.client.ExternalClient;
import com.claro.api.controller.*;
import com.claro.api.exception.ErrorMapper;
import com.claro.api.filter.HttpMetricsFilter;
import com.claro.api.repository.ClienteRepository;
import com.claro.api.service.ClienteService;
import org.glassfish.grizzly.http.server.HttpServer;
import org.glassfish.jersey.grizzly2.httpserver.GrizzlyHttpServerFactory;
import org.glassfish.jersey.server.ResourceConfig;
import org.glassfish.jersey.jackson.JacksonFeature;
import java.net.URI;
public class Main {
 public static ResourceConfig config(){return new ResourceConfig().register(new ClientResource(new ClienteService(new ClienteRepository()))).register(new IntegrationResource(new ExternalClient())).register(HealthResource.class).register(MetricsResource.class).register(DocsResource.class).register(CorsFilter.class).register(HttpMetricsFilter.class).register(ErrorMapper.class).register(JacksonFeature.class);}
 public static void main(String[] args) throws Exception {HttpServer s=GrizzlyHttpServerFactory.createHttpServer(URI.create("http://0.0.0.0:8080/"),config());Runtime.getRuntime().addShutdownHook(new Thread(s::shutdownNow));Thread.currentThread().join();}
}
