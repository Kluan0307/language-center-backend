// Disposable performance stack: private MySQL instance, Auth, Academic, Finance, Gateway.
// Nothing writes to or directs load at the running language-center database/services.
const c=require('../docker/data-common.cjs'),crypto=require('crypto');
const {fs,path,root,assert,docker}=c;
module.exports=(options={})=>{
 const stamp=Date.now(),prefix='lc-perf-'+stamp,folder=path.join(root,'storage',prefix),network=prefix+'-net',label='lc.acceptance=perf';fs.mkdirSync(folder,{recursive:true});
 const names={redis:prefix+'-redis',mysql:prefix+'-mysql','auth-service':prefix+'-auth','academic-service':prefix+'-academic','finance-service':prefix+'-finance','api-gateway':prefix+'-gateway'},created=[],envFiles=[];let net=false;
 const password=crypto.randomBytes(24).toString('hex'),jwt=crypto.randomBytes(64).toString('base64'),database='lc_performance',bases={};
 const wait=ms=>new Promise(r=>setTimeout(r,ms));const states=c.context().states;
 function safe(args,input){try{return docker(args,input);}catch(e){fs.writeFileSync(path.join(folder,'docker-error.txt'),String(e.stderr||''));throw Error('Performance stack Docker step failed; private diagnostics in '+folder);}}
 function original(service){return states.find(s=>s.Config.Labels['com.docker.compose.service']===service);}
 function envfile(service,env){const file=path.join(folder,service+'.env');fs.writeFileSync(file,Object.entries(env).map(([k,v])=>k+'='+v).join('\n'));envFiles.push(file);return file;}
 async function start(){
  const dump=c.compose(['exec','-T','mysql','sh','-c','MYSQL_PWD="$MYSQL_ROOT_PASSWORD" exec mysqldump --user=root --single-transaction --no-tablespaces --skip-comments --set-gtid-purged=OFF "$MYSQL_DATABASE"']);
  safe(['network','create','--label',label,network]);net=true;
  // Anonymous data volume belongs only to this new container and is removed by rm -v.
  safe(['create','--name',names.mysql,'--label',label,'--network',network,'--memory','768m','--cpus',process.env.PERF_P6==='true'?'2':'1','--volume','/var/lib/mysql','--env-file',envfile('mysql',{MYSQL_ROOT_PASSWORD:password,MYSQL_DATABASE:database,MYSQL_USER:'lc_perf',MYSQL_PASSWORD:password,TZ:'Asia/Ho_Chi_Minh'}),original('mysql').Image,'--character-set-server=utf8mb4','--collation-server=utf8mb4_0900_ai_ci','--default-time-zone=+07:00','--max-connections=100']);created.push(names.mysql);safe(['start',names.mysql]);
  let ready=false;for(let i=0;i<120;i++){try{safe(['exec',names.mysql,'sh','-c','MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysql --host=127.0.0.1 -uroot --batch --skip-column-names -e "SELECT 1"']);ready=true;break;}catch{}await wait(500);}assert.ok(ready,'isolated MySQL ready');
  safe(['exec','-i',names.mysql,'sh','-c','MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysql -uroot --default-character-set=utf8mb4 "$MYSQL_DATABASE"'],dump);
  if(process.env.PERF_REDIS==='true'){
   safe(['create','--name',names.redis,'--label',label,'--network',network,'--memory','256m','--cpus','0.5','--read-only','--cap-drop','ALL','--user','redis','--env-file',envfile('redis',{REDIS_PASSWORD:password}),'--entrypoint','/bin/sh',original('redis').Image,'-c','exec redis-server --requirepass "$REDIS_PASSWORD" --save "" --appendonly no --maxmemory 192mb --maxmemory-policy allkeys-lru']);created.push(names.redis);safe(['start',names.redis]);
  }
  if(options.onDatabaseReady)await options.onDatabaseReady(sql);
  for(const [service,port]of [['auth-service',8081],['academic-service',8082],['finance-service',8084],['api-gateway',8080]]){
   const source=original(service);assert.ok(source?.State.Running);const env=Object.fromEntries(source.Config.Env.map(v=>[v.slice(0,v.indexOf('=')),v.slice(v.indexOf('=')+1)]));
   for(const key of Object.keys(env))if(/SECRET|PASSWORD|TOKEN|API_KEY|VNPAY_TMN_CODE/.test(key))env[key]='';
   Object.assign(env,{DB_URL:'jdbc:mysql://'+names.mysql+':3306/'+database+'?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Ho_Chi_Minh',DB_USERNAME:'lc_perf',DB_PASSWORD:password,JWT_SECRET:jwt,AUTH_URL:'http://'+names['auth-service']+':8081',ACADEMIC_URL:'http://'+names['academic-service']+':8082',FINANCE_URL:'http://'+names['finance-service']+':8084',TEACHING_URL:'http://127.0.0.1:9',ASSISTANT_URL:'http://127.0.0.1:9',AUTH_BOOTSTRAP_ENABLED:'false',ACADEMIC_SEED_BRANCHES_ENABLED:'false',MANAGEMENT_NOTIFICATIONS_JOBS_ENABLED:'false',MANAGEMENT_NOTIFICATIONS_DUE_ENABLED:'false',NOTIFICATION_JOBS_ENABLED:'false',NOTIFICATIONS_PUSH_ENABLED:'false',PAYMENT_JOBS_ENABLED:'false',VNPAY_ENABLED:'false',CLOUDINARY_ENABLED:'false'});
   Object.assign(env,{CACHE_INVALIDATION_TRANSACTIONS_ENABLED:process.env.PERF_REDIS==='true'?'true':'false',READ_CACHE_ENABLED:process.env.PERF_CACHE_MODE==='off'?'false':'true',READ_CACHE_PROVIDER:process.env.PERF_REDIS==='true'?'redis':'caffeine',REDIS_HOST:process.env.PERF_REDIS==='true'?names.redis:'127.0.0.1',REDIS_PASSWORD:password,READ_CACHE_NAMESPACE:'lc:perf:'+stamp});
   Object.assign(env,options.env||{});
   if(service==='auth-service' && process.env.PERF_AUTH_P4==='true')options.images={...options.images,[service]:'language-center/auth-service:p4'};
   const args=['create','--name',names[service],'--label',label,'--network',network,'--read-only','--cap-drop','ALL','--security-opt','no-new-privileges:true','--memory','640m','--cpus',process.env.PERF_P6==='true'?({'auth-service':'2','academic-service':'1.5','finance-service':'2','api-gateway':'1'}[service]):'1','--tmpfs','/tmp:rw,size=67108864,mode=1777','--tmpfs','/app/data/documents:rw,uid=10001,gid=10001,size=16777216','-p','127.0.0.1::'+port,'--env-file',envfile(service,env),options.images?.[service]||source.Image];safe(args);created.push(names[service]);safe(['start',names[service]]);bases[service]='http://'+safe(['port',names[service],String(port)]).trim();
   ready=false;for(let i=0;i<150;i++){try{if((await fetch(bases[service]+'/actuator/health/readiness',{signal:AbortSignal.timeout(2000)})).ok){ready=true;break;}}catch{}await wait(500);}assert.ok(ready,service+' ready');console.log(service+' isolated ready');if(options.onReady)await options.onReady();
  }
  return {gateway:bases['api-gateway'],internalGateway:'http://'+names['api-gateway']+':8080'};
 }
 function sql(query){return safe(['exec','-i',names.mysql,'sh','-c','MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysql -uroot --default-character-set=utf8mb4 --batch --raw --skip-column-names "$MYSQL_DATABASE"'],query).trim();}
 function describe(){return {databaseIsolation:'separate MySQL instance and anonymous disk volume, copied source data',limits:Object.fromEntries(Object.entries(names).filter(([,name])=>created.includes(name)).map(([service,name])=>{const state=JSON.parse(safe(['inspect',name]))[0];return [service,{cpus:state.HostConfig.NanoCpus/1e9,memoryMiB:state.HostConfig.Memory/1048576}];})),services:['auth-service','academic-service','finance-service','api-gateway'],dbPoolSizes:Object.fromEntries(['auth-service','academic-service','finance-service'].map(s=>[s,original(s).Config.Env.find(v=>v.startsWith('DB_POOL_SIZE='))?.split('=')[1]??'default'])),images:Object.fromEntries(Object.entries(names).filter(([,name])=>created.includes(name)).map(([s,n])=>[s,JSON.parse(safe(['inspect',n]))[0].Image]))};}
 function logs(){for(const name of created)try{fs.writeFileSync(path.join(folder,name+'.log'),safe(['logs','--tail','150',name]));}catch{}}
 function cleanup(){for(const name of [...created].reverse()){const state=JSON.parse(safe(['inspect',name]))[0];assert.equal(state.Config.Labels['lc.acceptance'],'perf');safe(['rm','-f','-v',name]);}if(net){assert.equal(JSON.parse(safe(['network','inspect',network]))[0].Labels['lc.acceptance'],'perf');safe(['network','rm',network]);}for(const f of envFiles){assert.ok(path.resolve(f).startsWith(folder+path.sep));if(fs.existsSync(f))fs.unlinkSync(f);}}
 return {start,sql,describe,cleanup,logs,folder,network,names,created,bases,original};
};
