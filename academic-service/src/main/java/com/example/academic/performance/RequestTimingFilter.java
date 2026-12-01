package com.example.academic.performance;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingResponseWrapper;
/** Small JSON reports only; exports/files/streaming responses are never buffered. */
@Component @Order(org.springframework.core.Ordered.HIGHEST_PRECEDENCE+10)
@ConditionalOnProperty(name="app.performance.diagnostics-enabled",havingValue="true")
public class RequestTimingFilter extends OncePerRequestFilter {
 private static final Set<String> PATHS=Set.of("/api/v1/academic/stats/overview","/api/v1/academic/reports/admissions","/api/v1/academic/reports/training","/api/v1/academic/reports/branches","/api/v1/academic/reports/cash","/api/v1/academic/reports/debt");
 @Override protected boolean shouldNotFilter(HttpServletRequest r){return !r.getMethod().equals("GET")||!PATHS.contains(r.getRequestURI());}
 @Override protected void doFilterInternal(HttpServletRequest request,HttpServletResponse response,FilterChain chain)throws ServletException,IOException{
   var sample=RequestProbe.begin();long start=System.nanoTime();var wrapped=new ContentCachingResponseWrapper(response);
   try{chain.doFilter(request,wrapped);}
   finally{
     wrapped.setHeader("Server-Timing",String.format(Locale.ROOT,"app;dur=%.3f, sql;dur=%.3f, pool;dur=%.3f, auth;dur=%.3f, queries;desc=\"%d\"", (System.nanoTime()-start)/1e6,sample.sqlNanos/1e6,sample.poolNanos/1e6,sample.authNanos/1e6,sample.statements));
     RequestProbe.end();wrapped.copyBodyToResponse();
   }
 }
}
