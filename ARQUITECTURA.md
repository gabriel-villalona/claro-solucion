# Arquitectura

```mermaid
flowchart TB
    Usuario["Cliente HTTP"] -->|"8080"| Nginx["Nginx"]
    Nginx --> C1["Clientes 1"]
    Nginx --> C2["Clientes 2"]
    Nginx --> C3["Clientes 3"]
    C1 & C2 & C3 --> BD[("PostgreSQL")]
    C1 & C2 & C3 --> REST["Planes REST"]
    C1 & C2 & C3 --> SOAP["Productos SOAP"]
```

```mermaid
flowchart TB
    Clientes["API clientes"] -->|"Métricas"| Prometheus["Prometheus"]
    Postgres["PostgreSQL exporter"] --> Prometheus
    Logs["Logs de contenedores"] --> Alloy["Grafana Alloy"] --> Loki["Loki"]
    Prometheus --> Grafana["Grafana"]
    Loki --> Grafana
```
