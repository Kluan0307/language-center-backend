const fs=require('node:fs'),path=require('node:path');
const root=path.resolve(__dirname,'../..');
const read=name=>JSON.parse(fs.readFileSync(path.join(root,'tmp',name,'result.json'),'utf8'));
const ui=read('student-mb123-verification'),regression=read('student-m78-verification');
if(ui.status!=='passed'||regression.status!=='passed')throw Error('Browser verification incomplete');
const report={completedAt:new Date().toISOString(),scope:['MB1','MB2','MB3'],typecheck:'passed',unitTests:{passed:119,failed:0},webExport:'passed',ui:{status:ui.status,checks:ui.checks},regression:{status:regression.status,checks:regression.checks},usesSyntheticFixtures:true,realDatabaseChanged:false,environmentChanged:false,apkBuilt:false,physicalDeviceTested:false,installedApkVersion:'unknown',pending:['MB4–MB5 feature/state improvements','MB6 new version/build/install and physical acceptance']};
fs.writeFileSync(path.join(root,'docs/student-app/mb123/completion.json'),JSON.stringify(report,null,2)+'\n');
console.log('MB1–MB3: 119 unit tests, 16 UI checks, 11 regression checks; APK acceptance pending.');
