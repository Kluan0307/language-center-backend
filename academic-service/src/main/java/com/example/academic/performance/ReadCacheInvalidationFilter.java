package com.example.academic.performance;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.Set;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
/** Local successful writes invalidate only after service transactions have returned. Cross-service writes use bounded TTL. */
@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(name="app.cache-invalidation.transaction-enabled",havingValue="false",matchIfMissing=true)
@Component @Order(org.springframework.core.Ordered.HIGHEST_PRECEDENCE+20)
public class ReadCacheInvalidationFilter extends OncePerRequestFilter {
 private final ReadCache cache;
 public ReadCacheInvalidationFilter(ReadCache cache){this.cache=cache;}
 @Override protected boolean shouldNotFilter(HttpServletRequest r){return !r.getRequestURI().startsWith("/api/v1/academic/") || !Set.of("POST","PUT","PATCH","DELETE").contains(r.getMethod());}
 @Override protected void doFilterInternal(HttpServletRequest request,HttpServletResponse response,FilterChain chain)throws ServletException,IOException{
   chain.doFilter(request,response);
   if(response.getStatus()>=200 && response.getStatus()<300)cache.invalidate();
 }
}
