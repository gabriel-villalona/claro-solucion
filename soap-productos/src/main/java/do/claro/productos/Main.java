package do.claro.productos;
import com.sun.net.httpserver.*;import java.net.InetSocketAddress;import java.nio.charset.StandardCharsets;import java.io.*;import javax.xml.parsers.DocumentBuilderFactory;
public class Main {
 static void reply(HttpExchange x,int code,String type,String body)throws IOException{byte[] b=body.getBytes(StandardCharsets.UTF_8);x.getResponseHeaders().set("Content-Type",type);x.getResponseHeaders().set("Access-Control-Allow-Origin","*");x.getResponseHeaders().set("Access-Control-Allow-Headers","Content-Type, SOAPAction");x.getResponseHeaders().set("Access-Control-Allow-Methods","GET, POST, OPTIONS");x.sendResponseHeaders(code,b.length);try(var out=x.getResponseBody()){out.write(b);}}
 static String file(String name)throws IOException{try(var in=Main.class.getResourceAsStream("/"+name)){if(in==null)throw new IOException("recurso no encontrado");return new String(in.readAllBytes(),StandardCharsets.UTF_8);}}
 static String wrap(String body){return "<soap:Envelope xmlns:soap=\"http://schemas.xmlsoap.org/soap/envelope/\"><soap:Body>"+body+"</soap:Body></soap:Envelope>";}
 static String fault(String text){return wrap("<soap:Fault><faultcode>soap:Client</faultcode><faultstring>"+text+"</faultstring></soap:Fault>");}
 public static void main(String[] a)throws Exception{var server=HttpServer.create(new InetSocketAddress(8080),0);
  server.createContext("/openapi.yaml",x->reply(x,200,"application/yaml",file("openapi.yaml")));
  server.createContext("/health/live",x->reply(x,200,"application/json","{\"status\":\"UP\"}"));
  server.createContext("/soap/productos",x->{try{
   if(x.getRequestMethod().equals("OPTIONS")){reply(x,200,"text/plain","");return;}
   if(x.getRequestMethod().equals("GET") && "wsdl".equalsIgnoreCase(x.getRequestURI().getRawQuery())){reply(x,200,"text/xml; charset=utf-8",file("productos.wsdl"));return;}
   if(!x.getRequestMethod().equals("POST")){reply(x,405,"text/plain","Método no permitido");return;}
   byte[] raw=x.getRequestBody().readNBytes(16385);if(raw.length>16384){reply(x,413,"text/plain","Solicitud demasiado grande");return;}
   var f=DocumentBuilderFactory.newInstance();f.setNamespaceAware(true);f.setFeature("http://apache.org/xml/features/disallow-doctype-decl",true);f.setFeature("http://xml.org/sax/features/external-general-entities",false);f.setFeature("http://xml.org/sax/features/external-parameter-entities",false);
   var doc=f.newDocumentBuilder().parse(new ByteArrayInputStream(raw));var ops=doc.getElementsByTagNameNS("urn:claro:productos","GetProduct");if(ops.getLength()!=1)throw new IllegalArgumentException();var ids=((org.w3c.dom.Element)ops.item(0)).getElementsByTagNameNS("urn:claro:productos","id");if(ids.getLength()!=1)throw new IllegalArgumentException();int id=Integer.parseInt(ids.item(0).getTextContent().trim());String name=switch(id){case 1->"Internet hogar";case 2->"Telefonía móvil";default->null;};
   if(name==null){reply(x,500,"text/xml; charset=utf-8",fault("Producto no encontrado"));return;}
   reply(x,200,"text/xml; charset=utf-8",wrap("<GetProductResponse xmlns=\"urn:claro:productos\"><id>"+id+"</id><nombre>"+name+"</nombre></GetProductResponse>"));
  }catch(Exception e){reply(x,500,"text/xml; charset=utf-8",fault("Solicitud SOAP inválida"));}});
  server.start();Runtime.getRuntime().addShutdownHook(new Thread(()->server.stop(1)));}
}
