// Fault injection is restricted to one disposable labelled Redis. Never stops the project Redis.
const c=require('../docker/data-common.cjs'),{spawn}=require('node:child_process'),{fs,path,root,assert}=c;
const name='lc-rds7-'+Date.now(),folder=path.join(root,'storage',name),out=path.join(root,'docs/performance/rds7');
fs.mkdirSync(folder,{recursive:true});fs.mkdirSync(out,{recursive:true});
const password=require('node:crypto').randomBytes(32).toString('hex'),envFile=path.join(folder,'redis.env');
fs.writeFileSync(envFile,'REDIS_PASSWORD='+password);let created=false,child,monitor;const events=[];
function own(){const s=JSON.parse(c.docker(['inspect',name]))[0];assert.equal(s.Config.Labels['lc.acceptance'],'rds7');return s;}
function ready(){for(let i=0;i<30;i++){try{const s=own();if(s.State.Running){const pong=c.docker(['exec',name,'sh','-c','REDISCLI_AUTH="$REDIS_PASSWORD" redis-cli PING']).trim();if(pong==='PONG')return;}}catch{}Atomics.wait(new Int32Array(new SharedArrayBuffer(4)),0,0,100);}throw Error('Temporary Redis not ready');}
async function run(){
 const hostPort=await new Promise((resolve,reject)=>{const server=require('node:net').createServer();server.on('error',reject);server.listen(0,'127.0.0.1',()=>{const port=server.address().port;server.close(e=>e?reject(e):resolve(port));});});
 c.docker(['create','--name',name,'--label','lc.acceptance=rds7','--memory','128m','--cpus','0.5','--read-only','--cap-drop','ALL','--user','redis','-p','127.0.0.1:'+hostPort+':6379','--env-file',envFile,'--entrypoint','/bin/sh','redis:7.4-alpine','-c','exec redis-server --requirepass "$REDIS_PASSWORD" --save "" --appendonly no --maxmemory 64mb']);created=true;
 c.docker(['start',name]);ready();const port=c.docker(['port',name,'6379']).trim().split(':').at(-1);
 const log=fs.openSync(path.join(folder,'maven.log'),'w');
 try{
  child=spawn('mvn.cmd',['-q','-pl','academic-service,finance-service','-Dtest=RedisResilienceTest','test'],{shell:true,windowsHide:true,cwd:root,env:{...process.env,RDS7_REDIS_PORT:port,RDS7_REDIS_PASSWORD:password,RDS7_COORD:folder},stdio:['ignore',log,log]});
  let fault;
  monitor=setInterval(()=>{try{for(const module of ['academic','finance']){const dir=path.join(folder,module);if(fs.existsSync(path.join(dir,'stop.request'))&&!fs.existsSync(path.join(dir,'stop.ready'))){own();c.docker(['stop','--time','1',name]);events.push({module,event:'stopped'});fs.writeFileSync(path.join(dir,'stop.ready'),'stopped');}if(fs.existsSync(path.join(dir,'start.request'))&&!fs.existsSync(path.join(dir,'start.ready'))){own();c.docker(['start',name]);ready();assert.equal(c.docker(['port',name,'6379']).trim().split(':').at(-1),port);events.push({module,event:'restarted'});fs.writeFileSync(path.join(dir,'start.ready'),'ready');}}}catch(e){fault=e;clearInterval(monitor);}},150);
  const code=await new Promise((resolve,reject)=>{child.on('error',reject);child.on('exit',resolve);});
  if(fault)throw fault;assert.equal(code,0,'RDS7 tests failed; inspect private '+path.relative(root,path.join(folder,'maven.log')));
  const modules=[];for(const module of ['academic','finance']){const xml=fs.readFileSync(path.join(root,module+'-service/target/surefire-reports/TEST-com.example.'+module+'.performance.RedisResilienceTest.xml'),'utf8');const attribute=n=>Number(xml.match(new RegExp('\\b'+n+'="([0-9]+)"'))?.[1]);const result={module,tests:attribute('tests'),failures:attribute('failures'),errors:attribute('errors'),skipped:attribute('skipped')};assert.equal(result.tests,8);assert.equal(result.failures+result.errors+result.skipped,0);modules.push(result);}
  assert.equal(events.length,4);fs.writeFileSync(path.join(out,'redis-resilience.json'),JSON.stringify({checkedAt:new Date().toISOString(),passed:true,realRedisStopRestart:true,modules,events,concurrentRequestsPerProcess:32,scope:'isolated Redis + H2 transactional fixture; not API throughput',checks:['single-process cold-miss coalescing','in-flight generation isolation','loader errors and null not cached','TTL expiry','corrupt JSON falls back','slow commands time out and bypass','identity and service namespace separation','committed writes and fresh database reads during Redis outage','same-process cache and pending invalidation recovery']},null,2));console.log('RDS7: 16 Redis concurrency/resilience tests passed');
 }finally{clearInterval(monitor);fs.closeSync(log);}
}
run().catch(e=>{console.error(e.message);process.exitCode=1;}).finally(()=>{clearInterval(monitor);if(created){own();c.docker(['rm','-f','-v',name]);}if(fs.existsSync(envFile))fs.unlinkSync(envFile);});
