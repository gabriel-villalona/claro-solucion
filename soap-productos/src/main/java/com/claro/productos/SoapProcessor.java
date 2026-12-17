package com.claro.productos;
import java.io.ByteArrayInputStream;import javax.xml.parsers.DocumentBuilderFactory;
/** Convierte un sobre SOAP 1.1 GetProduct en la respuesta o el Fault correspondiente. */
public class SoapProcessor {
 public static final String NS="urn:claro:productos";
 public record Result(int status,String body){}
 private final ProductoCatalog catalog;
 public SoapProcessor(ProductoCatalog catalog){this.catalog=catalog;}
 static String wrap(String body){return "<soap:Envelope xmlns:soap=\"http://schemas.xmlsoap.org/soap/envelope/\"><soap:Body>"+body+"</soap:Body></soap:Envelope>";}
 static String fault(String text){return wrap("<soap:Fault><faultcode>soap:Client</faultcode><faultstring>"+text+"</faultstring></soap:Fault>");}
 public Result process(byte[] raw){
  int id;
  try{
   var f=DocumentBuilderFactory.newInstance();f.setNamespaceAware(true);f.setFeature("http://apache.org/xml/features/disallow-doctype-decl",true);f.setFeature("http://xml.org/sax/features/external-general-entities",false);f.setFeature("http://xml.org/sax/features/external-parameter-entities",false);
   var doc=f.newDocumentBuilder().parse(new ByteArrayInputStream(raw));var ops=doc.getElementsByTagNameNS(NS,"GetProduct");if(ops.getLength()!=1)throw new IllegalArgumentException();var ids=((org.w3c.dom.Element)ops.item(0)).getElementsByTagNameNS(NS,"id");if(ids.getLength()!=1)throw new IllegalArgumentException();id=Integer.parseInt(ids.item(0).getTextContent().trim());
  }catch(Exception e){return new Result(500,fault("Solicitud SOAP inválida"));}
  var name=catalog.nombre(id);
  if(name.isEmpty())return new Result(500,fault("Producto no encontrado"));
  return new Result(200,wrap("<GetProductResponse xmlns=\""+NS+"\"><id>"+id+"</id><nombre>"+name.get()+"</nombre></GetProductResponse>"));
 }
}
