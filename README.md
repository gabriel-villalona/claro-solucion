# API de clientes, planes REST y productos SOAP

Repositorio de **tres aplicaciones Java en un proyecto Maven multimódulo**: API de clientes (Jersey), proveedor externo simulado de planes REST (Jersey) y proveedor externo simulado de productos SOAP 1.1. Incluye además una **consola web de pruebas** (`frontend/`), colecciones de **Postman** y un proyecto de **SoapUI**. No se usa Spring Boot ni Quarkus. Lombok genera el constructor del servicio de clientes y el modelo de planes.

```mermaid
flowchart TB
    F["Consola web :8083"] --> N
    F -->|"REST"| R
    F -->|"SOAP 1.1"| S
    U["Cliente HTTP / Swagger / Postman"] -->|":8080"| N["Nginx: balanceador"]
    N --> C["API Clientes: 3 instancias"]
    C --> P[("PostgreSQL")]
    C -->|"REST"| R["API Planes :8081"]
    C -->|"SOAP 1.1"| S["SOAP Productos :8082"]
```

El balanceo usa tres contenedores explícitos `clientes-1`, `clientes-2`, `clientes-3`, conectados a la misma base. Las llamadas salen de clientes a cada proveedor por la red interna de Compose. REST y SOAP son **simuladores locales propios**; esto sirve para demostrar integración, pero por sí solo no satisface el requisito original de consumir servicios públicos de terceros. Para cumplirlo se requiere añadir o configurar integraciones contra proveedores públicos y verificar su disponibilidad.

## Estructura

```text
claro-solucion/
├── pom.xml                    # Maven padre
├── api-clientes/              # CRUD, clientes externos, unitarias e integración
├── api-planes/                # Servicio REST externo simulado
├── soap-productos/            # Servicio SOAP externo simulado y WSDL
├── frontend/                  # Consola web de pruebas (HTML/JS sin compilación, servida por Nginx)
├── docs/PAYLOADS.md           # Catálogo de payloads y respuestas esperadas
├── pruebas/postman/           # Colección y entorno de Postman (REST + SOAP básico)
├── pruebas/soapui/            # Proyecto SoapUI del servicio SOAP (TestSuite + MockService)
├── infra/nginx/               # Balanceador
├── infra/observability/       # Prometheus, Grafana, Loki y Alloy
├── sql/                       # Esquema y datos iniciales
└── compose.yaml
```

## Inicio con Docker

Requiere Docker con Compose, puertos 8080, 8081, 8082, 8083, 8090, 3000 y 9090 disponibles y acceso para descargar dependencias e imágenes.

```bash
docker compose up --build -d
docker compose ps
curl -i http://localhost:8080/health/ready
curl -i http://localhost:8081/api/planes
curl -i 'http://localhost:8082/soap/productos?wsdl'
```

Nginx está en `8080`; planes en `8081`; productos en `8082`; la consola web de pruebas en http://localhost:8083. Cada servicio Java escucha 8080 dentro de su contenedor. `sql/01-schema.sql` y `sql/02-seed.sql` se ejecutan automáticamente solo al crear un volumen PostgreSQL nuevo. `docker compose down` conserva los datos; `docker compose down -v` elimina datos y volúmenes de observabilidad. Si ya existe un volumen y se cambia la contraseña de entorno, es necesario actualizar también la contraseña almacenada en PostgreSQL.

## Operaciones y demostración

```bash
curl -i -X POST http://localhost:8080/api/clientes -H 'Content-Type: application/json' -d '{"nombre":"Ana Pérez","email":"ana@example.com","pais":"DO"}'
curl -i http://localhost:8080/api/clientes
curl -i http://localhost:8080/api/clientes/1
curl -i -X PUT http://localhost:8080/api/clientes/1 -H 'Content-Type: application/json' -d '{"nombre":"Ana P. Pérez","email":"ana@example.com","pais":"DO"}'
curl -i -X DELETE http://localhost:8080/api/clientes/1
curl -i http://localhost:8080/api/integraciones/planes
curl -i http://localhost:8081/api/planes/1
curl -i http://localhost:8080/api/integraciones/productos/1
```

Use el identificador devuelto por POST; el registro semilla puede ocupar el 1. SOAP directo:

```bash
curl -i 'http://localhost:8082/soap/productos' -H 'Content-Type: text/xml; charset=utf-8' -H 'SOAPAction: "urn:claro:productos/GetProduct"' --data '<soap:Envelope xmlns:soap="http://schemas.xmlsoap.org/soap/envelope/"><soap:Body><GetProduct xmlns="urn:claro:productos"><id>1</id></GetProduct></soap:Body></soap:Envelope>'
```

Las respuestas de la API principal son JSON, excepto `/metrics` (texto Prometheus) y 204 (sin cuerpo). Un fallo del proveedor SOAP se traduce en 502 en la API de clientes.

## Kubernetes local (opcional)

Se incluyen manifiestos en `infra/k8s/all.yaml` para PostgreSQL con PVC, tres réplicas de clientes, planes, productos, Nginx y servicios internos. Se necesita un clúster con StorageClass y las tres imágenes disponibles en sus nodos; los componentes de observabilidad y Swagger UI de Compose no se despliegan con estos manifiestos. Ejemplo con Minikube:

```bash
docker build -f api-clientes/Dockerfile -t claro-clientes:1.0.0 .
docker build -f api-planes/Dockerfile -t claro-planes:1.0.0 .
docker build -f soap-productos/Dockerfile -t claro-productos:1.0.0 .
minikube image load claro-clientes:1.0.0
minikube image load claro-planes:1.0.0
minikube image load claro-productos:1.0.0
kubectl create namespace claro-demo
kubectl -n claro-demo create secret generic clientes-db --from-literal=password=clientes_local
kubectl apply -f infra/k8s/all.yaml
kubectl -n claro-demo rollout status statefulset/postgres --timeout=180s
kubectl -n claro-demo rollout status deployment/clientes --timeout=180s
kubectl -n claro-demo port-forward service/nginx 8080:8080
```

Para acceder a las otras aplicaciones, en terminales separadas use `kubectl -n claro-demo port-forward service/planes 8081:8080` y `kubectl -n claro-demo port-forward service/productos 8082:8080`. Nginx envía al Service de clientes; Kubernetes distribuye las conexiones entre los pods. Para un uso real se requieren gestión segura de secretos y respaldos. Los scripts SQL iniciales se aplican únicamente a un PVC nuevo; cambiar el Secret no cambia la contraseña de una base existente.

## Contratos

Swagger UI: http://localhost:8090 — selector de las tres descripciones.

- Clientes: http://localhost:8080/openapi.yaml
- Planes: http://localhost:8081/openapi.yaml
- Productos SOAP: http://localhost:8082/openapi.yaml describe transporte HTTP/XML; **no sustituye al WSDL**.
- WSDL real: http://localhost:8082/soap/productos?wsdl. La dirección del WSDL usa `localhost:8082` para consumo desde el host y debe modificarse al publicarlo bajo otro dominio.

## Pruebas

```bash
mvn clean verify
```

Hay 75 pruebas con JUnit 5 y Mockito en los tres módulos:

- **api-clientes (46):** pruebas unitarias del servicio, los recursos REST, el cliente HTTP externo y el mapeo de errores, con `ClienteRepository`, `ClienteService`, `ExternalClient` y `HttpClient` simulados con Mockito. También pruebas de integración que inician Jersey, usan H2 en memoria en modo PostgreSQL y simulan los proveedores REST/SOAP por HTTP.
- **api-planes (12):** `PlanesResource` con `PlanCatalog` simulado, más el catálogo.
- **soap-productos (17):** `SoapProcessor` con `ProductoCatalog` simulado (respuestas, faults, sobres inválidos y XXE), más el catálogo.

H2 no reemplaza una prueba contra PostgreSQL real; para eso ejecute el CRUD con Compose. Las imágenes se compilan con Maven dentro del Dockerfile y Docker omite los tests en la construcción, por lo que deben ejecutarse aparte.

### Pruebas de API

- **Payloads:** [docs/PAYLOADS.md](docs/PAYLOADS.md) describe cada solicitud válida e inválida con su respuesta esperada.
- **Postman:** importe `pruebas/postman/claro-apis.postman_collection.json` y el entorno `claro-local.postman_environment.json`. Desde la terminal: `npx newman run pruebas/postman/claro-apis.postman_collection.json -e pruebas/postman/claro-local.postman_environment.json`.
- **SoapUI:** importe `pruebas/soapui/claro-productos-soapui-project.xml`. Incluye el TestSuite *Productos - Pruebas funcionales* y el MockService `ProductosMock` (puerto 8088) para probar sin el servicio real.
- **Consola web:** http://localhost:8083. Tiene CRUD de clientes, integraciones, planes, un editor de sobres SOAP y la pestaña **Escenarios**, que ejecuta 20 casos con su estado esperado. Las URLs de los servicios se pueden cambiar en la parte superior y se guardan en el navegador.

## Observabilidad

- Grafana: http://localhost:3000 (`admin` / `admin_local` de ejemplo); tablero en carpeta Clientes.
- Prometheus: http://localhost:9090/targets. Recolecta métricas de las tres instancias y PostgreSQL Exporter.
- Grafana Explore → Loki: `{service="clientes-1"}`, `{service="clientes-2"}`, `{service="clientes-3"}`, `{service="planes"}` o `{service="productos"}`.

Alloy accede al socket de Docker con privilegios elevados aunque se monte en modo lectura. Esta configuración es para un entorno local de confianza; Alloy filtra por nombre de servicio Compose y podría recopilar otros proyectos con iguales nombres. Los accesos predeterminados son solo para demostración. Las métricas de planes y productos no están instrumentadas.

## Estado de validación

Verificado con JDK 25 y Maven 3.9.9 (el código compila para Java 21):

- `mvn clean verify`: 75 pruebas, todas correctas.
- Los tres JAR se ejecutaron localmente (clientes sobre H2). La colección de Postman pasó completa con Newman: 44 solicitudes, 83 aserciones.
- Los 11 pasos del proyecto SoapUI se reprodujeron contra el servicio real con el estado y contenido esperados. SoapUI no se ejecutó directamente.
- La consola web se probó en Chrome headless: 20 de 20 escenarios correctos.

No se ejecutó Docker Compose, Kubernetes ni la observabilidad. Tampoco se probaron PostgreSQL real ni el balanceo.
