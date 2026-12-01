// RDS8 uses only perf-stack's disposable copies. Preflight never creates a stack or sends load.
const c=require('../docker/data-common.cjs'),{spawn,execFileSync}=require('node:child_process'),{evaluate}=require('./rds8-acceptance.cjs');
const {fs,path,root,assert}=c,args=process.argv.slice(2),soak=args.includes('--soak'),preflightOnly=args.includes('--preflight');
assert.ok(args.every(a=>['--soak','--ramp','--preflight'].includes(a)||/^--rate=\d+$/.test(a)),'Unknown RDS8 argument');
assert.ok(!(soak&&args.includes('--ramp')),'Choose soak or ramp');
const rate=Number(args.find(a=>a.startsWith('--rate='))?.split('=')[1]||50);assert.ok(Number.isInteger(rate)&&rate>=10&&rate<=1000,'Rate must be 10–1000');
assert.ok(soak||!args.some(a=>a.startsWith('--rate=')),'--rate requires --soak');
const runId=String(Date.now()),folder=path.join(root,'docs/performance/rds8/runs',runId);fs.mkdirSync(folder,{recursive:true});
const save=(name,value)=>fs.writeFileSync(path.join(folder,name+'.json'),JSON.stringify(value,null,2));
let envInfo,dataset,states;const blockers=[];
try{
 const os=JSON.parse(execFileSync('powershell',['-NoProfile','-Command','Get-CimInstance Win32_OperatingSystem | Select-Object FreePhysicalMemory,TotalVisibleMemorySize | ConvertTo-Json -Compress'],{encoding:'utf8',windowsHide:true,timeout:15000}));
 const docker=JSON.parse(c.docker(['info','--format','{"cpus":{{.NCPU}},"memoryBytes":{{.MemTotal}}}']));
 envInfo={freeHostMemoryMiB:Math.round(os.FreePhysicalMemory/1024),hostMemoryMiB:Math.round(os.TotalVisibleMemorySize/1024),dockerCpus:docker.cpus,dockerMemoryMiB:Math.round(docker.memoryBytes/1048576)};
 if(envInfo.freeHostMemoryMiB<3072)blockers.push('Need at least 3072 MiB free host RAM for the additional isolated stack');
 if(c.docker(['ps','-aq','--filter','label=lc.acceptance=perf']).trim())blockers.push('Another isolated performance stack/container exists; finish or inspect its cleanup first');
 states=c.context().states;for(const service of ['auth-service','academic-service','finance-service','api-gateway','mysql','redis'])assert.ok(states.find(s=>s.Config.Labels['com.docker.compose.service']===service)?.State.Health?.Status==='healthy',service+' must be healthy');
 try{c.docker(['image','inspect','grafana/k6:1.4.2','--format','{{.Id}}']);}catch{blockers.push('Missing local grafana/k6:1.4.2 image; pull it before measuring');}
 const tables=['students','leads','school_classes','enrollments','class_sessions','attendances','tuition','payments','payment_corrections','final_results'];
 dataset=Object.fromEntries(c.mysql(tables.map(t=>"SELECT '"+t+"',COUNT(*) FROM `"+t+"`;").join('\n')).trim().split(/\r?\n/).map(l=>{const [table,count]=l.split('\t');return [table,Number(count)];}));
}catch{blockers.push('Host/Docker/source inspection failed; verify Docker and the running local stack');}
const representative=!!dataset&&dataset.students>=1000&&dataset.final_results>0&&dataset.payment_corrections>0;
const datasetWarnings=representative?[]:['Current copied dataset is not representative of larger report workloads; need >=1000 students plus legitimate result revisions and refund/void cases on a separate benchmark dataset'];
const protocol={version:'RDS8-v1',mode:soak?'600-second-soak':'short-ramp',cacheProvider:'redis',rate:soak?rate:null,rampRates:[25,50,100,200,500,1000],seconds:soak?600:20,criteria:{p95MsLessThan:500,httpErrorRateLessThan:0.001,contentErrorRateLessThan:0.001,droppedFractionLessThan:0.01,completedFractionAtLeast:0.99,achievedRateFractionAtLeast:0.99,requireP99AndAllSixRoutes:true,requireDiagnostics:true},scope:'Six read-only management report APIs; three preauthenticated manager accounts; does not accept all application workflows',datasetRepresentative:representative,datasetWarnings};
save('protocol',protocol);save('preflight',{checkedAt:new Date().toISOString(),status:blockers.length?'blocked-before-load':'ready',trafficSent:false,environment:envInfo??null,dataset:dataset??null,blockers,datasetWarnings});
if(blockers.length||preflightOnly){save('acceptance',{checkedAt:new Date().toISOString(),status:blockers.length?'blocked-before-load':'preflight-only',trafficSent:false,certifiedRps:null,blockers,datasetRepresentative:representative,datasetWarnings});console.log('RDS8 '+(blockers.length?'blocked before load':'preflight ready')+': '+path.relative(root,folder));process.exitCode=blockers.length?1:0;return;}
const env={...process.env,PERF_RDS8:'true',PERF_RDS:'false',PERF_REDIS:'true',PERF_CACHE_MODE:'redis',PERF_P6:'false',PERF_RUN_ID:runId,PERF_VARIANT:'original',PERF_AUTH_P4:'false',PERF_SOAK:String(soak),PERF_PROFILE_ONLY:'false',PERF_QUERY_VARIATION:'true',PERF_RATES:soak?String(rate):protocol.rampRates.join(','),PERF_SECONDS:soak?'600':'20',PERF_HOST_INFO:JSON.stringify(envInfo)};
const child=spawn(process.execPath,[path.join(__dirname,'run-report-load.cjs')],{env,stdio:'inherit',windowsHide:true});
child.on('error',()=>{save('acceptance',{status:'incomplete',certifiedRps:null,error:'Could not start isolated runner'});process.exitCode=1;});
child.on('exit',code=>{
 const file=path.join(folder,'load.json');const load=fs.existsSync(file)?JSON.parse(fs.readFileSync(file,'utf8')):null;
 const stages=(load?.stages||[]).map(stage=>({...stage,...evaluate(stage,{soak})}));
 const resourceFile=path.join(folder,'resources.json');const samples=fs.existsSync(resourceFile)?JSON.parse(fs.readFileSync(resourceFile,'utf8')):[];const resourcesValid=samples.length>0&&samples.every(s=>Number.isFinite(s.freeHostMemoryMB)&&s.containers?.length>0);
 const passed=resourcesValid&&code===0&&soak&&stages.length===1&&stages[0].passed&&load?.sourceBusinessUnchanged===true;
 const status=passed?(representative?'passed-report-workload':'passed-limited-dataset'):soak?'not-passed':code===0?'ramp-only':'incomplete';
 save('acceptance',{checkedAt:new Date().toISOString(),status,trafficSent:load?.trafficSent??false,certifiedRps:passed?rate:null,datasetRepresentative:representative,datasetWarnings,scope:protocol.scope,resourcesValid,stages,sourceBusinessUnchanged:load?.sourceBusinessUnchanged??false,stopReason:load?.stopReason??load?.error??null});
 console.log('RDS8 '+status+': '+path.relative(root,folder));process.exitCode=passed||(!soak&&code===0)?0:1;
});
