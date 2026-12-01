const fs=require('node:fs'),path=require('node:path');
const root=path.resolve(__dirname,'../..'),app=path.resolve(root,'../../language-center-student-app');
const manifestPath=path.join(app,'app.json'),manifest=JSON.parse(fs.readFileSync(manifestPath,'utf8'));
if(!['1.1.0','1.2.0'].includes(manifest.expo.version))throw Error('Unexpected source version; review before changing release version.');
manifest.expo.version='1.2.0';manifest.expo.android.versionCode=3;
fs.writeFileSync(manifestPath,JSON.stringify(manifest,null,2)+'\n');
for(const name of ['package.json','package-lock.json']){
 const file=path.join(app,name),data=JSON.parse(fs.readFileSync(file,'utf8'));data.version='1.2.0';if(data.packages?.[''])data.packages[''].version='1.2.0';
 fs.writeFileSync(file,JSON.stringify(data,null,2)+'\n');
}
const previous=JSON.parse(fs.readFileSync(path.join(app,'artifacts/latest-android.json'),'utf8'));
const url=new URL(previous.apiBaseUrl);
if(url.protocol!=='https:'||url.pathname!=='/api/v1')throw Error('Previous HTTPS API URL is not valid for a release.');
const pending={version:'1.2.0',versionCode:3,apiBaseUrl:previous.apiBaseUrl,apiUrlSource:'previous APK metadata; no development env rewritten',tunnelStartedByAgent:false,deviceAcceptance:'PENDING',notes:'Public tunnel requires user approval. No ADB device attached.'};
fs.mkdirSync(path.join(root,'storage/mb6'),{recursive:true});fs.writeFileSync(path.join(root,'storage/mb6/config.json'),JSON.stringify(pending,null,2)+'\n');
console.log(JSON.stringify({version:'1.2.0',versionCode:3,package:previous.packageName,apiHost:url.hostname,environmentChanged:false}));
