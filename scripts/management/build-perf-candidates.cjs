// Package first with Maven. Build isolated candidate tags from the exact running runtime images.
const c=require('../docker/data-common.cjs'),{fs,path,root,assert}=c,states=c.context().states;
const tag=process.env.PERF_BUILD_TAG||'p123';assert.match(tag,/^[a-zA-Z0-9_.-]+$/);
const selected=(process.env.PERF_BUILD_SERVICES||'academic-service,finance-service').split(',');assert.ok(selected.length>0&&selected.every(s=>['auth-service','academic-service','finance-service','teaching-service'].includes(s)));
for(const service of [...new Set(selected)]){
 const source=states.find(s=>s.Config.Labels['com.docker.compose.service']===service);assert.ok(source?.State.Running);
 const jars=fs.readdirSync(path.join(root,service,'target')).filter(n=>n.endsWith('.jar'));assert.equal(jars.length,1);
 const folder=path.join(root,'storage/p123-build',service);fs.mkdirSync(folder,{recursive:true});
 fs.copyFileSync(path.join(root,service,'target',jars[0]),path.join(folder,'app.jar'));
 const base='language-center/'+service+':p123-base';c.docker(['image','tag',source.Image,base]);
 fs.writeFileSync(path.join(folder,'Dockerfile'),'FROM '+base+'\nCOPY --chown=10001:10001 app.jar /app/app.jar\n');
 c.docker(['build','--network','none','-t','language-center/'+service+':'+tag,folder]);console.log('Candidate built: '+service);
}
