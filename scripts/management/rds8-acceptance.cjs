// Pure acceptance rules: missing measurements must never become a passing zero.
const finite=n=>typeof n==='number'&&Number.isFinite(n);
function evaluate(stage,{soak=false}={}){
 const reasons=[];
 if(!soak||stage.seconds!==600)reasons.push('requires-600-second-soak');
 if(stage.exitCode!==0||stage.aborted||stage.generatorOomKilled!==false)reasons.push('runner-incomplete-or-aborted');
 const scheduled=stage.targetRps*600;
 if(!finite(stage.targetRps)||stage.targetRps<1||!finite(stage.requests)||stage.requests<scheduled*0.99)reasons.push('insufficient-completed-requests');
 if(!finite(stage.requestRate)||stage.requestRate<stage.targetRps*0.99)reasons.push('achieved-rate-too-low');
 if(!finite(stage.failedRate)||stage.failedRate>=0.001)reasons.push('http-errors');
 if(!finite(stage.contentFailureRate)||stage.contentFailureRate>=0.001)reasons.push('content-errors');
 if(!finite(stage.dropped)||stage.dropped/scheduled>=0.01)reasons.push('dropped-iterations');
 if(!finite(stage.duration?.['p(95)'])||stage.duration['p(95)']>=500)reasons.push('p95');
 if(!finite(stage.duration?.['p(99)']))reasons.push('missing-p99');
 for(let i=0;i<6;i++){const route=stage.routes?.['route_'+i+'_duration'];if(!finite(route?.['p(95)'])||!finite(route?.['p(99)']))reasons.push('missing-route-'+i);}
 for(const name of ['probe_sql_ms','probe_pool_ms','probe_auth_ms','probe_queries'])if(!finite(stage.probes?.[name]?.['p(95)']))reasons.push('missing-'+name);
 if(stage.diagnostics?.before?.complete!==true||stage.diagnostics?.after?.complete!==true)reasons.push('missing-diagnostics');
 return {passed:reasons.length===0,reasons};
}
module.exports={evaluate};
