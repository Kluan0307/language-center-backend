// Local two-service update only, with automatic image rollback on readiness failure.
const c=require('../docker/data-common.cjs'),{assert,fs,path,root}=c;
const services=['academic-service','finance-service'],states=c.context().states;
const old=services.map(service=>{const s=states.find(s=>s.Config.Labels['com.docker.compose.service']===service);assert.ok(s?.State.Running);assert.match(s.Config.Image,new RegExp('^language-center/'+service+':[a-zA-Z0-9_.-]+$'));const candidate=JSON.parse(c.docker(['image','inspect','language-center/'+service+':p123']))[0];assert.equal(candidate.Config.Labels['org.opencontainers.image.title'],'language-center-'+service);return {service,oldImage:s.Image,target:s.Config.Image,newImage:candidate.Id};});
const wait=ms=>new Promise(r=>setTimeout(r,ms)),keepAlive=setInterval(()=>{},1000);
async function ready(){for(let i=0;i<45;i++){const ids=c.compose(['ps','-q',...services]).split(/\s+/).filter(Boolean);if(ids.length===2){const now=JSON.parse(c.docker(['inspect',...ids]));if(now.every(s=>s.State.Health?.Status==='healthy'))return now;}await wait(2000);}throw Error('Local candidate readiness failed');}
async function install(){
 for(const s of old){c.docker(['image','tag',s.oldImage,'language-center/'+s.service+':before-p123']);c.docker(['image','tag',s.newImage,s.target]);}
 try{c.compose(['up','-d','--no-deps',...services]);const running=await ready();for(const s of running){assert.ok(s.Config.Env.includes('READ_CACHE_ENABLED=true'));assert.ok(s.Config.Env.includes('PERFORMANCE_DIAGNOSTICS_ENABLED=false'));}
  fs.writeFileSync(path.join(root,'docs/performance/p123/install.json'),JSON.stringify({installedAt:new Date().toISOString(),services:old,healthy:true,cacheEnabled:true,diagnosticsEnabled:false},null,2));console.log('Academic/Finance updated locally; cache on, diagnostic headers off; both healthy');
 }catch(e){for(const s of old)c.docker(['image','tag',s.oldImage,s.target]);c.compose(['up','-d','--no-deps',...services]);await ready();throw Error('Previous local images restored: '+e.message);}
}
install().catch(e=>{console.error(e.message);process.exitCode=1;}).finally(()=>clearInterval(keepAlive));
