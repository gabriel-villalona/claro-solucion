package com.claro.productos;
import com.sun.net.httpserver.*;import java.net.InetSocketAddress;import java.nio.charset.StandardCharsets;import java.io.*;
public class Main {
 static void reply(HttpExchange x,int code,String type,String body)throws IOException{byte[] b=body.getBytes(StandardCharsets.UTF_8);x.getResponseHeaders().set("Content-Type",type);x.getResponseHeaders().set("Access-Control-Allow-Origin","*");x.getResponseHeaders().set("Access-Control-Allow-Headers","Content-Type, SOAPAction");x.getResponseHeaders().set("Access-Control-Allow-Methods","GET, POST, OPTIONS");x.sendResponseHeaders(code,b.length);try(var out=x.getResponseBody()){out.write(b);}}
 static String file(String name)throws IOException{try(var in=Main.class.getResourceAsStream("/"+name)){if(in==null)throw new IOException("recurso no encontrado");return new String(in.readAllBytes(),StandardCharsets.UTF_8);}}
 public static void main(String[] a)throws Exception{var server=HttpServer.create(new InetSocketAddress(8080),0);var processor=new SoapProcessor(new ProductoCatalog());
  server.createContext("/openapi.yaml",x->reply(x,200,"application/yaml",file("openapi.yaml")));
  server.createContext("/health/live",x->reply(x,200,"application/json","{\"status\":\"UP\"}"));
  server.createContext("/soap/productos",x->{try{
   if(x.getRequestMethod().equals("OPTIONS")){reply(x,200,"text/plain","");return;}
   if(x.getRequestMethod().equals("GET") && "wsdl".equalsIgnoreCase(x.getRequestURI().getRawQuery())){reply(x,200,"text/xml; charset=utf-8",file("productos.wsdl"));return;}
   if(!x.getRequestMethod().equals("POST")){reply(x,405,"text/plain","Método no permitido");return;}
   byte[] raw=x.getRequestBody().readNBytes(16385);if(raw.length>16384){reply(x,413,"text/plain","Solicitud demasiado grande");return;}
   var result=processor.process(raw);reply(x,result.status(),"text/xml; charset=utf-8",result.body());
  }catch(Exception e){reply(x,500,"text/xml; charset=utf-8",SoapProcessor.fault("Solicitud SOAP inválida"));}});
  server.start();Runtime.getRuntime().addShutdownHook(new Thread(()->server.stop(1)));}
}
