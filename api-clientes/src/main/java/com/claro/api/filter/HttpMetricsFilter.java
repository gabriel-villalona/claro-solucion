package com.claro.api.filter;

import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.container.ContainerResponseContext;
import jakarta.ws.rs.container.ContainerResponseFilter;
import jakarta.ws.rs.ext.Provider;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.LongAdder;
import java.util.logging.Logger;

@Provider
public class HttpMetricsFilter implements ContainerRequestFilter, ContainerResponseFilter {
 private static final Logger LOG=Logger.getLogger(HttpMetricsFilter.class.getName());
 private static final String START=HttpMetricsFilter.class.getName()+".start";
 public static final ConcurrentHashMap<String,LongAdder> COUNTS=new ConcurrentHashMap<>();
 public static final ConcurrentHashMap<String,LongAdder> DURATION_NS=new ConcurrentHashMap<>();
 @Override public void filter(ContainerRequestContext request) { request.setProperty(START,System.nanoTime()); }
 @Override public void filter(ContainerRequestContext request,ContainerResponseContext response) {
  Object start=request.getProperty(START);
  long duration=start instanceof Long n?Math.max(0,System.nanoTime()-n):0;
  String method=request.getMethod();
  if(!method.matches("[A-Z]{1,10}")) method="OTHER";
  int status=response.getStatus();
  String key=method+":"+(status/100)+"xx";
  COUNTS.computeIfAbsent(key,k->new LongAdder()).increment();
  DURATION_NS.computeIfAbsent(key,k->new LongAdder()).add(duration);
  // No URI, parámetros ni cuerpo: evita registrar datos personales.
  LOG.info("http_request method="+method+" status="+status+" duration_ms="+(duration/1_000_000));
 }
}
