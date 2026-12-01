// SQL/Redis engine counters on the isolated stack. Per-request SQL/Auth/pool timing comes from k6 Server-Timing.
module.exports=async function collect(stack){
 const c=require('../docker/data-common.cjs');const result={checkedAt:new Date().toISOString(),complete:true};
 try{
  result.mysql=stack.sql("SELECT COALESCE(SUM(COUNT_STAR),0),COALESCE(SUM(SUM_TIMER_WAIT)/1000000000,0),COALESCE(SUM(SUM_ROWS_EXAMINED),0) FROM performance_schema.events_statements_summary_by_digest WHERE schema_name=DATABASE() AND (digest_text LIKE 'SELECT%' OR digest_text LIKE 'WITH%') AND digest_text NOT LIKE '%performance_schema%' AND digest_text NOT LIKE '%information_schema%'").split('\t').map(Number);
  result.mysqlConnections=Object.fromEntries(stack.sql("SHOW GLOBAL STATUS WHERE Variable_name IN ('Threads_connected','Threads_running','Max_used_connections','Connection_errors_max_connections')").split(/\r?\n/).map(l=>{const [k,v]=l.split('\t');return [k,Number(v)];}));
  const info=c.docker(['exec',stack.names.redis,'sh','-c','REDISCLI_AUTH="$REDIS_PASSWORD" redis-cli --raw INFO stats']);const allowed=['keyspace_hits','keyspace_misses','evicted_keys','expired_keys','total_error_replies'];result.redis=Object.fromEntries(info.split(/\r?\n/).map(l=>l.split(':')).filter(([k])=>allowed.includes(k)).map(([k,v])=>[k,Number(v)]));
  c.assert.equal(result.mysql.length,3);c.assert.ok(result.mysql.every(Number.isFinite));c.assert.ok(Number.isFinite(result.redis.keyspace_hits)&&Number.isFinite(result.redis.keyspace_misses));
 }catch{result.complete=false;result.error='Isolated SQL/Redis diagnostics unavailable';}
 return result;
};
