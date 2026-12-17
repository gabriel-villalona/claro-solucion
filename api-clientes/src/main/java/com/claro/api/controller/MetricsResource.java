package com.claro.api.controller;
import com.claro.api.filter.HttpMetricsFilter;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import java.lang.management.ManagementFactory;
import java.util.Map;
import java.util.TreeMap;
@Path("metrics")
public class MetricsResource {
 @GET @Produces("text/plain; version=0.0.4; charset=utf-8")
 public String metrics() {
  StringBuilder b=new StringBuilder();
  b.append("# HELP app_http_requests_total HTTP requests by method and status class.\n# TYPE app_http_requests_total counter\n");
  var counts=new TreeMap<>(HttpMetricsFilter.COUNTS);
  for(var e:counts.entrySet()) b.append("app_http_requests_total{").append(labels(e.getKey())).append("} ").append(e.getValue().sum()).append('\n');
  b.append("# HELP app_http_request_duration_seconds_total Total HTTP request duration in seconds.\n# TYPE app_http_request_duration_seconds_total counter\n");
  for(var e:new TreeMap<>(HttpMetricsFilter.DURATION_NS).entrySet()) b.append("app_http_request_duration_seconds_total{").append(labels(e.getKey())).append("} ").append(e.getValue().sum()/1_000_000_000.0).append('\n');
  b.append("# HELP app_jvm_heap_used_bytes JVM used heap bytes.\n# TYPE app_jvm_heap_used_bytes gauge\napp_jvm_heap_used_bytes ").append(ManagementFactory.getMemoryMXBean().getHeapMemoryUsage().getUsed()).append('\n');
  b.append("# HELP app_jvm_uptime_seconds JVM uptime in seconds.\n# TYPE app_jvm_uptime_seconds gauge\napp_jvm_uptime_seconds ").append(ManagementFactory.getRuntimeMXBean().getUptime()/1000.0).append('\n');
  return b.toString();
 }
 private String labels(String key) {String[] parts=key.split(":",2);return "method=\""+parts[0]+"\",status_class=\""+parts[1]+"\"";}
}
