package com.claro.api.controller;
import com.claro.api.client.ExternalClient;import com.claro.api.exception.ApiException;
import jakarta.ws.rs.*;import jakarta.ws.rs.core.MediaType;
import java.net.URI;import java.net.http.HttpRequest;import java.time.Duration;import java.util.Map;
import java.io.ByteArrayInputStream;import java.nio.charset.StandardCharsets;import javax.xml.parsers.DocumentBuilderFactory;
@Path("api/integraciones") @Produces(MediaType.APPLICATION_JSON)
public class IntegrationResource {
 private final ExternalClient client;
 public IntegrationResource(ExternalClient client){this.client=client;}
 private String url(String key,String fallback){return System.getProperty(key,System.getenv().getOrDefault(key,fallback));}
 @GET @Path("planes") public String planes(){return client.send(client.get(url("PLANES_URL","http://localhost:8081")+"/api/planes"));}
 @GET @Path("productos/{id}") public Map<String,String> producto(@PathParam("id") int id){
  if(id<1)throw new ApiException(400,"El id debe ser positivo");
  String xml="<soap:Envelope xmlns:soap=\"http://schemas.xmlsoap.org/soap/envelope/\"><soap:Body><GetProduct xmlns=\"urn:claro:productos\"><id>"+id+"</id></GetProduct></soap:Body></soap:Envelope>";
  String response=client.send(HttpRequest.newBuilder(URI.create(url("PRODUCTOS_URL","http://localhost:8082")+"/soap/productos")).timeout(Duration.ofSeconds(6)).header("Content-Type","text/xml; charset=utf-8").header("SOAPAction","\"urn:claro:productos/GetProduct\"").POST(HttpRequest.BodyPublishers.ofString(xml)).build());
  try{var f=DocumentBuilderFactory.newInstance();f.setNamespaceAware(true);f.setFeature("http://apache.org/xml/features/disallow-doctype-decl",true);f.setFeature("http://xml.org/sax/features/external-general-entities",false);f.setFeature("http://xml.org/sax/features/external-parameter-entities",false);var doc=f.newDocumentBuilder().parse(new ByteArrayInputStream(response.getBytes(StandardCharsets.UTF_8)));var nodes=doc.getElementsByTagNameNS("urn:claro:productos","nombre");if(nodes.getLength()!=1)throw new IllegalArgumentException();return Map.of("id",Integer.toString(id),"nombre",nodes.item(0).getTextContent());}catch(Exception e){throw new ApiException(502,"Respuesta SOAP inválida");}
 }
}
