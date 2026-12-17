# Payloads de prueba

Catálogo de solicitudes para probar las tres aplicaciones: qué enviar, qué estado HTTP esperar y qué cuerpo devuelve el servicio. Las respuestas se capturaron ejecutando los servicios; los ids pueden variar en su entorno.

Las mismas pruebas están automatizadas en:

| Herramienta | Archivo | Qué cubre |
|---|---|---|
| Postman / Newman | [`pruebas/postman/claro-apis.postman_collection.json`](../pruebas/postman/claro-apis.postman_collection.json) + [`claro-local.postman_environment.json`](../pruebas/postman/claro-local.postman_environment.json) | Clientes, integraciones, planes, SOAP básico, salud (44 solicitudes, 83 aserciones) |
| SoapUI 5.x | [`pruebas/soapui/claro-productos-soapui-project.xml`](../pruebas/soapui/claro-productos-soapui-project.xml) | Servicio SOAP de productos: 11 pasos con aserciones y un MockService |
| Navegador | [`frontend/`](../frontend/) → http://localhost:8083, pestaña **Escenarios** | 20 escenarios con estado esperado, ejecutables con un clic |

**URLs base (Docker Compose):**

| Servicio | URL |
|---|---|
| API de clientes (vía Nginx, 3 instancias) | `http://localhost:8080` |
| API de planes (REST) | `http://localhost:8081` |
| Productos (SOAP 1.1) | `http://localhost:8082` |

---

## 1. API de clientes

### Modelo `Cliente`

| Campo | Tipo | Regla | Normalización |
|---|---|---|---|
| `id` | número | Lo asigna el servidor. Si se envía en POST/PUT, **se ignora**. | — |
| `nombre` | texto | Obligatorio, no vacío, máximo 100 caracteres (tras recortar espacios) | Se recortan espacios |
| `email` | texto | Obligatorio, máximo 150, formato `algo@dominio.ext`, único | Se recorta y pasa a minúsculas |
| `pais` | texto | Obligatorio, exactamente 2 letras (ISO 3166-1 alfa-2) | Se pasa a mayúsculas |

No se aceptan campos adicionales (por ejemplo `telefono`): Jackson responde 400.

**Formato de error** (todas las respuestas de error salvo JSON mal formado o campo desconocido):

```json
{ "status": 400, "error": "Mensaje legible" }
```

### 1.1 Crear cliente — `POST /api/clientes`

Header: `Content-Type: application/json`

#### ✅ Válido (normaliza datos) → `201 Created`

```json
{
  "nombre": "  Ana Pérez ",
  "email": "ANA@Example.com",
  "pais": "do"
}
```

Respuesta (header `Location: http://localhost:8080/api/clientes/1`):

```json
{ "id": 1, "nombre": "Ana Pérez", "email": "ana@example.com", "pais": "DO" }
```

#### ✅ Con `id` en el cuerpo → `201` (el id se ignora)

```json
{ "id": 500, "nombre": "Id ignorado", "email": "id@example.com", "pais": "US" }
```

Respuesta: `{"id":3,"nombre":"Id ignorado","email":"id@example.com","pais":"US"}`

#### ❌ Correo ya registrado → `409 Conflict`

```json
{ "nombre": "Otra persona", "email": "ana@example.com", "pais": "DO" }
```

```json
{ "status": 409, "error": "El correo ya está registrado" }
```

La comparación es tras normalizar: `ANA@example.com` también choca con `ana@example.com`.

#### ❌ Validaciones → `400 Bad Request`

Todas devuelven:

```json
{ "status": 400, "error": "Nombre, correo válido y código de país ISO de dos letras son obligatorios" }
```

| Caso | Payload |
|---|---|
| Nombre vacío | `{"nombre":"","email":"a@example.com","pais":"DO"}` |
| Nombre solo espacios | `{"nombre":"   ","email":"a@example.com","pais":"DO"}` |
| Nombre > 100 caracteres | `{"nombre":"NNNN…(101 caracteres)","email":"a@example.com","pais":"DO"}` |
| Falta nombre | `{"email":"a@example.com","pais":"DO"}` |
| Correo sin `@` | `{"nombre":"Ana","email":"ana.example.com","pais":"DO"}` |
| Correo sin dominio | `{"nombre":"Ana","email":"ana@example","pais":"DO"}` |
| Correo con espacios | `{"nombre":"Ana","email":"ana perez@example.com","pais":"DO"}` |
| Correo > 150 caracteres | `{"nombre":"Ana","email":"aaaa…@example.com","pais":"DO"}` |
| Falta país | `{"nombre":"Ana","email":"a@example.com"}` |
| País de 1 letra | `{"nombre":"Ana","email":"a@example.com","pais":"D"}` |
| País de 3 letras | `{"nombre":"Ana","email":"a@example.com","pais":"DOM"}` |
| País numérico | `{"nombre":"Ana","email":"a@example.com","pais":"12"}` |
| Objeto vacío | `{}` |

#### ❌ Errores de formato

| Caso | Solicitud | Respuesta |
|---|---|---|
| JSON mal formado | `{"nombre":"Ana",` | `400`, **texto plano** de Jackson (`Unexpected end-of-input…`) |
| Campo desconocido | `{"nombre":"Ana","email":"a@example.com","pais":"DO","telefono":"8095550000"}` | `400`, texto plano (`Unrecognized field "telefono"…`) |
| Content-Type incorrecto | `Content-Type: text/plain`, cuerpo `nombre=Ana` | `415` `{"status":415,"error":"Solicitud inválida"}` |

### 1.2 Listar — `GET /api/clientes` → `200`

```json
[
  { "id": 1, "nombre": "Ana Pérez", "email": "ana@example.com", "pais": "DO" },
  { "id": 3, "nombre": "Id ignorado", "email": "id@example.com", "pais": "US" }
]
```

Ordenado por `id`. Con la base vacía devuelve `[]`. La semilla de Compose crea `Cliente Demo` (`demo@example.com`).

### 1.3 Obtener — `GET /api/clientes/{id}`

| Caso | URL | Respuesta |
|---|---|---|
| Existe | `/api/clientes/1` | `200` `{"id":1,"nombre":"Ana Pérez","email":"ana@example.com","pais":"DO"}` |
| No existe | `/api/clientes/999999` | `404` `{"status":404,"error":"Cliente no encontrado"}` |
| Id no numérico | `/api/clientes/abc` | `404` `{"status":404,"error":"Solicitud inválida"}` |

### 1.4 Actualizar — `PUT /api/clientes/{id}`

Mismas reglas y normalización que en la creación; se reemplazan los tres campos.

| Caso | Payload | Respuesta |
|---|---|---|
| Válido | `{"nombre":"Ana P. Pérez","email":"ana@example.com","pais":"US"}` | `200` `{"id":1,"nombre":"Ana P. Pérez","email":"ana@example.com","pais":"US"}` |
| No existe (`/999999`) | cuerpo válido | `404` `{"status":404,"error":"Cliente no encontrado"}` |
| Correo de otro cliente | `{"nombre":"Ana","email":"id@example.com","pais":"DO"}` | `409` `{"status":409,"error":"El correo ya está registrado"}` |
| Datos inválidos | cualquiera de la tabla de validaciones | `400` |

### 1.5 Eliminar — `DELETE /api/clientes/{id}`

| Caso | Respuesta |
|---|---|
| Existe | `204 No Content`, sin cuerpo |
| Ya eliminado / no existe | `404` `{"status":404,"error":"Cliente no encontrado"}` |

### 1.6 Integraciones (la API de clientes llama a los proveedores)

| Caso | Solicitud | Respuesta |
|---|---|---|
| Planes | `GET /api/integraciones/planes` | `200` (mismo cuerpo que `GET :8081/api/planes`) |
| Producto existente | `GET /api/integraciones/productos/1` | `200` `{"id":"1","nombre":"Internet hogar"}` |
| Producto existente | `GET /api/integraciones/productos/2` | `200` `{"id":"2","nombre":"Telefonía móvil"}` |
| Producto inexistente | `GET /api/integraciones/productos/99` | `502` `{"status":502,"error":"Proveedor externo respondió con error"}` |
| Id no positivo | `GET /api/integraciones/productos/0` | `400` `{"status":400,"error":"El id debe ser positivo"}` |
| Proveedor caído | cualquiera, con `planes` o `productos` detenido | `502` `{"status":502,"error":"Proveedor externo no disponible"}` |

Nota: en la respuesta de producto, `id` es **texto** (`"1"`), no número.

### 1.7 Salud y operación

| Solicitud | Respuesta |
|---|---|
| `GET /health/live` | `200` `{"status":"UP"}` |
| `GET /health/ready` | `200` `{"status":"UP"}`; `503` `{"status":"DOWN"}` si no hay base de datos |
| `GET /metrics` | `200`, texto Prometheus (`app_http_requests_total{method="GET",status_class="2xx"} …`) |
| `GET /openapi.yaml` | `200`, contrato OpenAPI |
| `OPTIONS /api/clientes` | `200` con headers CORS |

---

## 2. API de planes (REST, `:8081`)

| Caso | Solicitud | Respuesta |
|---|---|---|
| Listar | `GET /api/planes` | `200` ver abajo |
| Plan existente | `GET /api/planes/1` | `200` `{"id":1,"nombre":"Esencial","precioMensual":999.00,"moneda":"DOP"}` |
| Plan inexistente | `GET /api/planes/99` | `404` `{"status":404,"error":"Plan no encontrado"}` |
| Id no positivo | `GET /api/planes/0` | `400` `{"status":400,"error":"El id debe ser positivo"}` |
| Id no numérico | `GET /api/planes/abc` | `404`, sin cuerpo |

```json
[
  { "id": 1, "nombre": "Esencial",  "precioMensual": 999.00,  "moneda": "DOP" },
  { "id": 2, "nombre": "Ilimitado", "precioMensual": 1499.00, "moneda": "DOP" }
]
```

---

## 3. Servicio SOAP de productos (`:8082`)

- Endpoint: `POST http://localhost:8082/soap/productos`
- WSDL: `GET http://localhost:8082/soap/productos?wsdl`
- Headers: `Content-Type: text/xml; charset=utf-8` y `SOAPAction: "urn:claro:productos/GetProduct"`
- Namespace de la operación: `urn:claro:productos` (obligatorio en `GetProduct` e `id`)
- Tamaño máximo del cuerpo: 16 KB (más → `413`)

### ✅ Producto existente → `200`

```xml
<soap:Envelope xmlns:soap="http://schemas.xmlsoap.org/soap/envelope/">
  <soap:Body>
    <GetProduct xmlns="urn:claro:productos">
      <id>1</id>
    </GetProduct>
  </soap:Body>
</soap:Envelope>
```

```xml
<soap:Envelope xmlns:soap="http://schemas.xmlsoap.org/soap/envelope/">
  <soap:Body>
    <GetProductResponse xmlns="urn:claro:productos">
      <id>1</id>
      <nombre>Internet hogar</nombre>
    </GetProductResponse>
  </soap:Body>
</soap:Envelope>
```

Con prefijo (formato que genera SoapUI) también es válido:

```xml
<soapenv:Envelope xmlns:soapenv="http://schemas.xmlsoap.org/soap/envelope/" xmlns:urn="urn:claro:productos">
  <soapenv:Header/>
  <soapenv:Body>
    <urn:GetProduct>
      <urn:id>2</urn:id>
    </urn:GetProduct>
  </soapenv:Body>
</soapenv:Envelope>
```

→ `<nombre>Telefonía móvil</nombre>`

### ❌ Faults → `500` con `soap:Fault`

| Caso | Cambio en el sobre | `faultstring` |
|---|---|---|
| Id inexistente | `<id>99</id>`, `<id>0</id>`, `<id>-5</id>` | `Producto no encontrado` |
| Id no numérico | `<id>abc</id>` | `Solicitud SOAP inválida` |
| Id vacío | `<id></id>` | `Solicitud SOAP inválida` |
| Id decimal | `<id>1.5</id>` | `Solicitud SOAP inválida` |
| Sin namespace | `<GetProduct><id>1</id></GetProduct>` | `Solicitud SOAP inválida` |
| Body vacío | `<soap:Body/>` | `Solicitud SOAP inválida` |
| Dos `id` | `<id>1</id><id>2</id>` | `Solicitud SOAP inválida` |
| XML con DOCTYPE/entidades (XXE) | `<!DOCTYPE x [<!ENTITY e SYSTEM "file:///etc/passwd">]>…` | `Solicitud SOAP inválida` |
| Texto que no es XML | `hola` | `Solicitud SOAP inválida` |

```xml
<soap:Envelope xmlns:soap="http://schemas.xmlsoap.org/soap/envelope/">
  <soap:Body>
    <soap:Fault>
      <faultcode>soap:Client</faultcode>
      <faultstring>Producto no encontrado</faultstring>
    </soap:Fault>
  </soap:Body>
</soap:Envelope>
```

### Otros métodos

| Solicitud | Respuesta |
|---|---|
| `GET /soap/productos` (sin `?wsdl`) | `405` `Método no permitido` |
| `OPTIONS /soap/productos` | `200` con headers CORS |
| `GET /health/live` | `200` `{"status":"UP"}` |

---

## 4. Ejecutar las pruebas

### Postman

1. Importe la colección y el entorno desde `pruebas/postman/`.
2. Seleccione el entorno **Claro - local (Docker Compose)**.
3. Ejecute la colección completa con el *Collection Runner*. La carpeta *Clientes - CRUD* debe ir en orden: guarda `clienteId` y genera un correo único en cada ejecución.

Por línea de comandos con Newman:

```bash
npx newman run pruebas/postman/claro-apis.postman_collection.json \
  -e pruebas/postman/claro-local.postman_environment.json
```

### SoapUI

1. *File → Import Project* → `pruebas/soapui/claro-productos-soapui-project.xml`.
2. El endpoint se toma de la propiedad de proyecto `endpoint` (`http://localhost:8082/soap/productos`).
3. Ejecute el TestSuite **Productos - Pruebas funcionales** (TC01 existentes, TC02 inexistentes, TC03 inválidos).
4. **MockService sin backend:** inicie `ProductosMock` (puerto 8088) y cambie `endpoint` a `http://localhost:8088/mock/productos`. El mock responde según el `id` con la misma lógica que el servicio real.

Por línea de comandos: `testrunner.sh -s"Productos - Pruebas funcionales" pruebas/soapui/claro-productos-soapui-project.xml`.

### Unitarias (JUnit 5 + Mockito)

```bash
mvn clean verify
```

| Módulo | Clase de prueba | Qué se simula con Mockito |
|---|---|---|
| api-clientes | `ClienteServiceTest` | `ClienteRepository` (validación, normalización, 404) |
| api-clientes | `ClientResourceTest` | `ClienteService`, `UriInfo` (201 + Location, 204) |
| api-clientes | `IntegrationResourceTest` | `ExternalClient` (sobre SOAP enviado, mapeo, 400/502, XXE) |
| api-clientes | `ExternalClientTest` | `HttpClient`, `HttpResponse` (2xx, no 2xx, red caída, interrupción) |
| api-clientes | `ErrorMapperTest` | — (mapeo de excepciones a 400/404/409/500) |
| api-clientes | `ClienteApiIntegrationTest` | — (Jersey real + H2 + proveedores HTTP falsos) |
| api-planes | `PlanesResourceTest` | `PlanCatalog` (200/400/404) |
| api-planes | `PlanCatalogTest` | — |
| soap-productos | `SoapProcessorTest` | `ProductoCatalog` (respuesta, Fault, sobres inválidos) |
| soap-productos | `ProductoCatalogTest` | — |
