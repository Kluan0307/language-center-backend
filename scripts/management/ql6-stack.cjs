// Disposable real-service acceptance stack. No business writes use the source DB.
const c=require('../docker/data-common.cjs'),crypto=require('node:crypto');
const {assert,fs,path,root,mysql,docker}=c;
module.exports=(options={})=>{
 const stamp=Date.now(),db='lc_dck6_restore_'+stamp,user='lc_q6_'+stamp,password=crypto.randomBytes(24).toString('hex'),network='lc-ql6-'+stamp;
 const folder=path.join(root,'storage/ql6-'+stamp);fs.mkdirSync(folder,{recursive:true});
 const created=[],bases={},ports={'auth-service':8081,'academic-service':8082,'teaching-service':8083,'finance-service':8084};let dbCreated=false,userCreated=false,networkCreated=false,mysqlAttached=false;
 const names=Object.fromEntries(Object.keys(ports).map(s=>[s,'lc-ql6-'+s+'-'+stamp]));
 const safe=args=>{try{return docker(args);}catch(e){fs.writeFileSync(path.join(folder,'docker-error.txt'),String(e.stderr||''));throw Error('QL6 Docker operation failed; private diagnostics in '+folder);}};
 const tables=['accounts','students','leads','lead_activities','lead_intake_receipts','enrollments','enrollment_periods','school_classes','class_sessions','attendances','tuition','payments','payment_corrections','placement_assessments','grading_marks','grading_releases','final_results'];
 function digest(){
  const accountColumns=mysql('SHOW COLUMNS FROM accounts').split(/\r?\n/)
   .map(row=>row.split('\t')[0]).filter(column=>column&&column!=='last_login').map(c.identifier);
  return c.sha(tables.map(t=>mysql('SELECT '+(t==='accounts'?accountColumns.join(','):'*')+
   ' FROM '+c.identifier(t)+' ORDER BY 1')).join('\n'));
 }
 const wait=ms=>new Promise(r=>setTimeout(r,ms));
 async function start(){
  const states=c.context().states;const mysqlState=states.find(s=>s.Config.Labels['com.docker.compose.service']==='mysql');
  const dump=c.compose(['exec','-T','mysql','sh','-c','MYSQL_PWD="$MYSQL_ROOT_PASSWORD" exec mysqldump --user=root --single-transaction --no-tablespaces --skip-comments --set-gtid-purged=OFF "$MYSQL_DATABASE"']);
  mysql('CREATE DATABASE `'+db+'` CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci');dbCreated=true;mysql(dump,db);
  for(const file of options.migrations??[])mysql(fs.readFileSync(path.join(root,file),'utf8'),db);
  mysql("CREATE USER '"+user+"'@'%' IDENTIFIED BY '"+password+"'; GRANT SELECT,INSERT,UPDATE,DELETE ON `"+db+"`.* TO '"+user+"'@'%'");userCreated=true;
  // Publish ephemeral loopback ports so the host can drive the acceptance APIs.
  safe(['network','create','--label','lc.acceptance=ql6',network]);networkCreated=true;
  safe(['network','connect','--alias','ql6-mysql',network,mysqlState.Name.slice(1)]);mysqlAttached=true;
  const jwt=crypto.randomBytes(64).toString('base64');
  for(const [service,port] of Object.entries(ports)){
   if(options.services&&!options.services.includes(service))continue;
   const original=states.find(s=>s.Config.Labels['com.docker.compose.service']===service);assert.ok(original?.State.Running,service+' must be running');
   const env=Object.fromEntries(original.Config.Env.map(v=>[v.slice(0,v.indexOf('=')),v.slice(v.indexOf('=')+1)]));
   Object.assign(env,{DB_URL:'jdbc:mysql://ql6-mysql:3306/'+db+'?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Ho_Chi_Minh',DB_USERNAME:user,DB_PASSWORD:password,DB_POOL_SIZE:'3',JWT_SECRET:jwt,AUTH_BOOTSTRAP_ENABLED:'false',ACADEMIC_SEED_BRANCHES_ENABLED:'false',NOTIFICATION_JOBS_ENABLED:'false',NOTIFICATIONS_PUSH_ENABLED:'false',PAYMENT_JOBS_ENABLED:'false',VNPAY_ENABLED:'false',VNPAY_TMN_CODE:'',VNPAY_HASH_SECRET:'',EXPO_PUSH_ACCESS_TOKEN:'',CLOUDINARY_API_SECRET:'',CLOUDINARY_API_KEY:'',CLOUDINARY_ENABLED:'false'});
   for(const [s,p] of Object.entries(ports))env[s.replace('-service','').toUpperCase()+'_URL']='http://'+names[s]+':'+p;
   // This network has no Redis instance. Keep acceptance traffic isolated from live cache generations.
   Object.assign(env,{READ_CACHE_ENABLED:'false',READ_CACHE_PROVIDER:'caffeine',CACHE_INVALIDATION_TRANSACTIONS_ENABLED:'false'});
   Object.assign(env,options.environment??{});
   const args=['create','--name',names[service],'--label','lc.acceptance=ql6','--network',network,'--read-only','--cap-drop','ALL','--security-opt','no-new-privileges:true','--memory','640m','--tmpfs','/tmp:rw,size=67108864,mode=1777','--tmpfs','/app/data/documents:rw,uid=10001,gid=10001,size=16777216','-p','127.0.0.1::'+port];
   for(const [k,v] of Object.entries(env))args.push('-e',k+'='+v);args.push(options.images?.[service]??original.Image);safe(args);created.push(names[service]);safe(['start',names[service]]);bases[service.split('-')[0]]='http://'+safe(['port',names[service],String(port)]).trim();
   let ready=false;for(let i=0;i<120;i++){try{if((await fetch(bases[service.split('-')[0]]+'/actuator/health/readiness',{signal:AbortSignal.timeout(2000)})).ok){ready=true;break;}}catch{}await wait(500);}assert.ok(ready,service+' readiness failed');console.log(service+' isolated ready');
  }
 }
 async function cleanup(){
  for(const name of [...created].reverse()){
   assert.match(name,/^lc-ql6-[a-z-]+-\d+$/);const state=JSON.parse(safe(['inspect',name]))[0];assert.equal(state.Config.Labels['lc.acceptance'],'ql6');safe(['rm','-f',name]);
  }
  if(mysqlAttached)safe(['network','disconnect',network,c.context().states.find(s=>s.Config.Labels['com.docker.compose.service']==='mysql').Name.slice(1)]);
  if(networkCreated){assert.equal(JSON.parse(safe(['network','inspect',network]))[0].Labels['lc.acceptance'],'ql6');safe(['network','rm',network]);}
  if(dbCreated){assert.match(db,/^lc_dck6_restore_\d+$/);mysql('DROP DATABASE `'+db+'`');}
  if(userCreated){assert.match(user,/^lc_q6_\d+$/);mysql("DROP USER '"+user+"'@'%'");}
 }
 function logs(){for(const name of created)try{fs.writeFileSync(path.join(folder,name+'.log'),safe(['logs',name]));}catch{}}
 return {start,cleanup,logs,bases,folder,db,digest,sql:q=>mysql(q,db),sourceTables:tables};
};
