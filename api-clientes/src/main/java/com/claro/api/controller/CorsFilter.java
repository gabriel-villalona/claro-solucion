package com.claro.api.controller;
import jakarta.ws.rs.container.*;import jakarta.ws.rs.ext.Provider;
@Provider public class CorsFilter implements ContainerResponseFilter, ContainerRequestFilter {
 @Override public void filter(ContainerRequestContext req){if("OPTIONS".equals(req.getMethod()))req.abortWith(jakarta.ws.rs.core.Response.ok().build());}
 @Override public void filter(ContainerRequestContext req,ContainerResponseContext res){res.getHeaders().putSingle("Access-Control-Allow-Origin","*");res.getHeaders().putSingle("Access-Control-Allow-Headers","Content-Type, SOAPAction");res.getHeaders().putSingle("Access-Control-Allow-Methods","GET, POST, PUT, DELETE, OPTIONS");}
}
