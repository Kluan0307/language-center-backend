// Runs only against perf-stack's private database and Gateway. No raw SQL parameters or tokens are persisted.
const c=require('../docker/data-common.cjs'),{fs,path,assert}=c;
function normalized(value){if(Array.isArray(value))return value.map(normalized);if(value&&typeof value==='object')return Object.fromEntries(Object.keys(value).sort().filter(k=>k!=='generatedAt').map(k=>[k,normalized(value[k])]));return value;}
module.exports=async function profile(stack,base,tokens,output,variant){
 const today=new Intl.DateTimeFormat('en-CA',{timeZone:'Asia/Ho_Chi_Minh',year:'numeric',month:'2-digit',day:'2-digit'}).format(new Date());
 const common='?period=CUSTOM&from='+today.slice(0,4)+'-01-01&to='+today+'&comparison=NONE';
 const routes=[['academic','/stats/overview'],['finance','/reports/cash'+common+'&grouping=MONTH'],['finance','/reports/debt'],['academic','/reports/admissions'+common+'&grouping=MONTH'],['academic','/reports/training'+common+'&grouping=MONTH'],['academic','/reports/branches'+common]];
 const snapshot=()=>stack.sql("SELECT COALESCE(SUM(COUNT_STAR),0),COALESCE(SUM(SUM_TIMER_WAIT)/1000000000,0),COALESCE(SUM(SUM_ROWS_EXAMINED),0) FROM performance_schema.events_statements_summary_by_digest WHERE schema_name=DATABASE() AND (digest_text LIKE 'SELECT%' OR digest_text LIKE 'WITH%') AND digest_text NOT LIKE '%performance_schema%' AND digest_text NOT LIKE '%information_schema%'").split('\t').map(Number);
 const records=[],responses={};
 for(let actor=0;actor<tokens.length;actor++)for(const [service,route]of routes)for(let repeat=0;repeat<2;repeat++){
  const before=snapshot(),start=performance.now();const r=await fetch(base.gateway+'/api/v1/'+service+route,{headers:{Authorization:'Bearer '+tokens[actor]},signal:AbortSignal.timeout(30000)});const data=await r.json();assert.equal(r.status,200,service+route+' '+r.status);const elapsedMs=performance.now()-start,after=snapshot();
  records.push({actor,service,route:route.split('?')[0],repeat,elapsedMs,sqlStatements:after[0]-before[0],databaseMs:after[1]-before[1],rowsExamined:after[2]-before[2],serverTiming:r.headers.get('server-timing')});
  responses[actor+':'+service+route]=normalized(data);
 }
 const golden=path.join(c.root,'storage/p123-baseline-reports.json');let parity=null;
 if(variant==='baseline')fs.writeFileSync(golden,JSON.stringify(responses));else if(['p2','p3'].includes(variant)&&fs.existsSync(golden)){assert.deepEqual(responses,JSON.parse(fs.readFileSync(golden,'utf8')),'Reports changed after optimization');parity=true;}
 const checks=[];
 for(const [service,route]of routes){
  const foreign=await fetch(base.gateway+'/api/v1/'+service+route+(route.includes('?')?'&':'?')+'branchId=999999',{headers:{Authorization:'Bearer '+tokens[1]},signal:AbortSignal.timeout(10000)});await foreign.arrayBuffer();assert.ok([403,404].includes(foreign.status),'Foreign branch must remain inaccessible on a warmed cache');
  const anonymous=await fetch(base.gateway+'/api/v1/'+service+route,{signal:AbortSignal.timeout(10000)});await anonymous.arrayBuffer();assert.ok([401,403].includes(anonymous.status));checks.push({service,route:route.split('?')[0],foreignStatus:foreign.status,anonymousStatus:anonymous.status});
 }
 for(const route of ['/public/audiences','/public/catalog/COURSE','/public/catalog/PROGRAM']){
  const bodies=[];for(let i=0;i<2;i++){const r=await fetch(base.gateway+'/api/v1/academic'+route,{signal:AbortSignal.timeout(10000)});assert.equal(r.status,200);bodies.push(await r.json());}assert.deepEqual(bodies[0],bodies[1]);checks.push({route,publicRepeatedResponseEqual:true});
 }
 const index=stack.sql("SELECT table_name,index_name,GROUP_CONCAT(column_name ORDER BY seq_in_index) FROM information_schema.statistics WHERE table_schema=DATABASE() GROUP BY table_name,index_name ORDER BY table_name,index_name");fs.writeFileSync(path.join(output,'indexes.tsv'),index);
 const digest=stack.sql("SELECT digest_text,COUNT_STAR,SUM_TIMER_WAIT/1000000000 milliseconds,SUM_ROWS_EXAMINED FROM performance_schema.events_statements_summary_by_digest WHERE schema_name=DATABASE() AND (digest_text LIKE 'SELECT%' OR digest_text LIKE 'WITH%') AND digest_text NOT LIKE '%performance_schema%' AND digest_text NOT LIKE '%information_schema%' ORDER BY SUM_TIMER_WAIT DESC LIMIT 15");fs.writeFileSync(path.join(output,'sql-digests.tsv'),digest);
 // Explain the real session/roster join shape before/after the covering indexes.
 const plan=stack.sql("EXPLAIN FORMAT=JSON SELECT cs.class_id,COUNT(*) FROM class_sessions cs JOIN enrollments e ON e.class_id=cs.class_id LEFT JOIN attendances a ON a.class_session_id=cs.id AND a.enrollment_id=e.id WHERE cs.status='COMPLETED' AND cs.session_date>='"+today.slice(0,4)+"-01-01' AND cs.session_date<='"+today+"' AND EXISTS(SELECT 1 FROM enrollment_periods ep WHERE ep.enrollment_id=e.id AND ep.active_from<=cs.session_date AND (ep.active_until IS NULL OR ep.active_until>cs.session_date)) GROUP BY cs.class_id");fs.writeFileSync(path.join(output,'roster-explain.json'),plan);
 fs.writeFileSync(path.join(output,'profile.json'),JSON.stringify({checkedAt:new Date().toISOString(),variant,semanticParityWithBaseline:parity,records,checks,notes:'SQL count/time include real Auth SELECTs on the isolated shared database; diagnostic Server-Timing is per business service. Timings are sequential diagnostics, not capacity results.'},null,2));
 console.log('Query profile saved: '+variant+'; parity='+parity);
};
