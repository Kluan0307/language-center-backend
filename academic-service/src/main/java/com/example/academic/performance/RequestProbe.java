package com.example.academic.performance;
/** Only active in explicitly enabled diagnostics. No SQL text, parameters, tokens or identities are recorded. */
public final class RequestProbe {
 private RequestProbe(){}
 static final ThreadLocal<Sample> CURRENT=new ThreadLocal<>();
 public static final class Sample {public long sqlNanos,poolNanos,authNanos;public int statements;}
 public static Sample begin(){var s=new Sample();CURRENT.set(s);return s;}
 public static void end(){CURRENT.remove();}
 public static void auth(long nanos){var s=CURRENT.get();if(s!=null)s.authNanos+=nanos;}
 static void pool(long nanos){var s=CURRENT.get();if(s!=null)s.poolNanos+=nanos;}
 static void sql(long nanos){var s=CURRENT.get();if(s!=null){s.sqlNanos+=nanos;s.statements++;}}
}
