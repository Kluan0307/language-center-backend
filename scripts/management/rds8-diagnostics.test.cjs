const {test}=require('node:test'),assert=require('node:assert/strict');
const c=require('../docker/data-common.cjs'),collect=require('./rds8-diagnostics.cjs');
test('isolated SQL and Redis counters are parsed, including CTE query population',async()=>{
 const original=c.docker;try{
  c.docker=()=> 'keyspace_hits:12\r\nkeyspace_misses:3\r\nevicted_keys:0\r\n';
  const snapshot=await collect({names:{redis:'isolated-fixture'},sql:query=>{if(query.startsWith('SHOW'))return 'Threads_connected\t5\nThreads_running\t1';assert.ok(query.includes("LIKE 'WITH%'"));return '100\t250.5\t5000';}});
  assert.equal(snapshot.complete,true);assert.deepEqual(snapshot.mysql,[100,250.5,5000]);assert.equal(snapshot.redis.keyspace_hits,12);assert.equal(snapshot.mysqlConnections.Threads_connected,5);
 }finally{c.docker=original;}
});
test('unavailable or malformed diagnostics cannot be reported complete',async()=>{
 const original=c.docker;try{c.docker=()=> 'invalid';assert.equal((await collect({names:{redis:'isolated-fixture'},sql:q=>q.startsWith('SHOW')?'Threads_connected\t1':'1\t2\t3'})).complete,false);assert.equal((await collect({sql:()=>{throw Error('offline');}})).complete,false);}finally{c.docker=original;}
});
