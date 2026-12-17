package com.claro.api.controller;
import jakarta.ws.rs.*;import jakarta.ws.rs.core.*;import java.io.InputStream;
@Path("openapi.yaml") public class DocsResource { @GET @Produces("application/yaml") public Response get(){InputStream in=getClass().getResourceAsStream("/openapi.yaml");return in==null?Response.status(404).build():Response.ok(in).build();} }
