package do.claro.api.client;
import do.claro.api.exception.ApiException;
import java.net.URI;import java.net.http.*;import java.time.Duration;
public class ExternalClient {
 private final HttpClient http=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
 public String send(HttpRequest r){try{var out=http.send(r,HttpResponse.BodyHandlers.ofString());if(out.statusCode()/100!=2)throw new ApiException(502,"Proveedor externo respondió con error");return out.body();}catch(InterruptedException e){Thread.currentThread().interrupt();throw new ApiException(502,"Llamada interrumpida");}catch(java.io.IOException e){throw new ApiException(502,"Proveedor externo no disponible");}}
 public HttpRequest get(String url){return HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(6)).GET().build();}
}
