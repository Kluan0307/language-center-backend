package com.example.academic.performance;
import java.lang.reflect.*;
import java.sql.*;
import javax.sql.DataSource;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.*;
/** Opt-in JDBC timing; transparent delegates preserve exceptions and connection lifecycle. */
@Configuration(proxyBeanMethods=false)
@ConditionalOnProperty(name="app.performance.diagnostics-enabled",havingValue="true")
public class JdbcProbeConfiguration {
 @Bean static BeanPostProcessor jdbcTiming(){
   return new BeanPostProcessor(){@Override public Object postProcessAfterInitialization(Object bean,String name){
     if(!(bean instanceof DataSource ds))return bean;
     return Proxy.newProxyInstance(DataSource.class.getClassLoader(),new Class<?>[]{DataSource.class},(proxy,m,args)->{
       if(!m.getName().equals("getConnection"))return invoke(m,ds,args);
       long start=System.nanoTime();
       try{return connection((Connection)invoke(m,ds,args));}finally{RequestProbe.pool(System.nanoTime()-start);}
     });
   }};
 }
 private static Object invoke(Method m,Object target,Object[] args)throws Throwable{
   try{return m.invoke(target,args);}catch(InvocationTargetException e){throw e.getCause();}
 }
 static Connection connection(Connection target){
   return (Connection)Proxy.newProxyInstance(Connection.class.getClassLoader(),new Class<?>[]{Connection.class},(proxy,m,args)->{
     Object result=invoke(m,target,args);
     if(result instanceof Statement s){
       Class<?> type=s instanceof CallableStatement?CallableStatement.class:s instanceof PreparedStatement?PreparedStatement.class:Statement.class;
       return Proxy.newProxyInstance(type.getClassLoader(),new Class<?>[]{type},(p,method,values)->{
         if(!method.getName().startsWith("execute"))return invoke(method,s,values);
         long start=System.nanoTime();
         try{return invoke(method,s,values);}finally{RequestProbe.sql(System.nanoTime()-start);}
       });
     }
     return result;
   });
 }
}
