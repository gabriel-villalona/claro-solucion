package com.claro.api;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;
import java.net.*;import java.net.http.*;import java.sql.*;import java.time.Duration;
import com.sun.net.httpserver.HttpServer;
import org.glassfish.grizzly.http.server.NetworkListener;
import org.glassfish.jersey.grizzly2.httpserver.GrizzlyHttpServerFactory;
import com.claro.api.conf.Database;
class ClienteApiIntegrationTest {
 static org.glassfish.grizzly.http.server.HttpServer api; static HttpServer fake; static String base; static HttpClient client;
 @BeforeAll static void start() throws Exception {
  System.setProperty("DB_URL","jdbc:h2:mem:clientes;MODE=PostgreSQL;DB_CLOSE_DELAY=-1");System.setProperty("DB_USER","sa");System.setProperty("DB_PASSWORD","");
  Database.init();fake=HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);
  fake.createContext("/api/planes",e->{byte[] b="[{\"id\":1,\"nombre\":\"Esencial\"}]".getBytes();e.getResponseHeaders().set("Content-Type","application/json");e.sendResponseHeaders(200,b.length);try(var o=e.getResponseBody()){o.write(b);}});
  fake.createContext("/soap/productos",e->{byte[] b="<soap:Envelope xmlns:soap=\"http://schemas.xmlsoap.org/soap/envelope/\"><soap:Body><GetProductResponse xmlns=\"urn:claro:productos\"><id>1</id><nombre>Internet hogar</nombre></GetProductResponse></soap:Body></soap:Envelope>".getBytes();e.sendResponseHeaders(200,b.length);try(var o=e.getResponseBody()){o.write(b);}});fake.start();
  String fakeUrl="http://127.0.0.1:"+fake.getAddress().getPort();System.setProperty("PLANES_URL",fakeUrl);System.setProperty("PRODUCTOS_URL",fakeUrl);
  api=GrizzlyHttpServerFactory.createHttpServer(URI.create("http://127.0.0.1:0/"),Main.config());NetworkListener listener=api.getListeners().iterator().next();base="http://127.0.0.1:"+listener.getPort();client=HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).build();
 }
 @AfterAll static void stop(){if(api!=null)api.shutdownNow();if(fake!=null)fake.stop(0);for(String s:new String[]{"DB_URL","DB_USER","DB_PASSWORD","PLANES_URL","PRODUCTOS_URL"})System.clearProperty(s);}
 HttpResponse<String> request(String method,String path,String body)throws Exception{return client.send(HttpRequest.newBuilder(URI.create(base+path)).timeout(Duration.ofSeconds(5)).header("Content-Type","application/json").method(method,body==null?HttpRequest.BodyPublishers.noBody():HttpRequest.BodyPublishers.ofString(body)).build(),HttpResponse.BodyHandlers.ofString());}
 @Test void crudValidaPersisteYElimina()throws Exception{
  var created=request("POST","/api/clientes","{\"nombre\":\"Ana\",\"email\":\"ana@example.com\",\"pais\":\"DO\"}");assertEquals(201,created.statusCode());String location=created.headers().firstValue("Location").orElseThrow();String path=URI.create(location).getPath();assertEquals(200,request("GET",path,null).statusCode());
  assertEquals(409,request("POST","/api/clientes","{\"nombre\":\"Ana\",\"email\":\"ana@example.com\",\"pais\":\"DO\"}").statusCode());
  assertEquals(200,request("PUT",path,"{\"nombre\":\"Ana Pérez\",\"email\":\"ana@example.com\",\"pais\":\"DO\"}").statusCode());assertEquals(204,request("DELETE",path,null).statusCode());assertEquals(404,request("GET",path,null).statusCode());
 }
 @Test void llamaPlanesYProductos()throws Exception{var plans=request("GET","/api/integraciones/planes",null);assertEquals(200,plans.statusCode());assertTrue(plans.body().contains("Esencial"));var product=request("GET","/api/integraciones/productos/1",null);assertEquals(200,product.statusCode());assertTrue(product.body().contains("Internet hogar"));}
}
