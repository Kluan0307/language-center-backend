const fs=require('fs'),path=require('path');const root=path.resolve(__dirname,'../..'),app=path.resolve(root,'../../language-center-student-app'),source=path.join(root,'tmp/mb123');
for(const [from,to] of [['connection.ts','src/features/account/connection.ts'],['ConnectionCheck.tsx','src/components/ConnectionCheck.tsx'],['navigation.ts','src/features/learning/navigation.ts'],['QuickLearning.tsx','src/features/learning/QuickLearning.tsx'],['AppVersion.tsx','src/components/AppVersion.tsx'],['learning.tsx','src/app/(tabs)/learning.tsx']])fs.copyFileSync(path.join(source,from),path.join(app,to));
function edit(file,fn){const p=path.join(app,file);fs.writeFileSync(p,fn(fs.readFileSync(p,'utf8')));}
edit('src/lib/query/client.ts',s=>s.replace('(grades|final-result|attendance|','(grades|grading-result|final-result|attendance|'));
edit('src/app/welcome.tsx',s=>{
 if(s.includes('ConnectionCheck'))return s;
 s="import {ConnectionCheck} from '../components/ConnectionCheck';\nimport {InlineNotice} from '../components/ui';\n"+s;
 s=s.replace('          <Field\n            label="Tên đăng nhập"','          {session.message&&<InlineNotice title="Vui lòng đăng nhập lại" description={session.message}/>}\n          <Field\n            label="Tên đăng nhập"');s=s.replace('          <Text style={textStyles.body}>\n            Dùng tài khoản','          <ConnectionCheck disabled={busy}/>\n          <Text style={textStyles.body}>\n            Dùng tài khoản');return s;
});
edit('src/components/SessionStatus.tsx',s=>{
 if(s.includes('ConnectionCheck'))return s;
 s=s.replace('import { useState }','import { useState,useEffect }');s="import {ConnectionCheck} from './ConnectionCheck';\n"+s;
 s=s.replace('  return (',"  const [slow,setSlow]=useState(false);useEffect(()=>{setSlow(false);if(session.status!=='loading')return;const timer=setTimeout(()=>setSlow(true),10000);return()=>clearTimeout(timer);},[session.status]);\n  return (");s=s.replace('{session.status === "error" && (','{(session.status === "error"||slow) && (');s=s.replace('      {error && (','      {session.status === "error"&&<ConnectionCheck/>}\n      {slow&&<Text style={{color:theme.colors.text}}>Việc mở phiên đang lâu hơn bình thường. Bạn có thể quay lại đăng nhập và thử lại.</Text>}\n      {error && (');return s;
});
edit('src/app/(tabs)/index.tsx',s=>s.includes('QuickLearning')?s:"import {QuickLearning} from '../../features/learning/QuickLearning';\n"+s.replace('    <Card><Row title="Lớp học của tôi"','    <QuickLearning/>\n    <Card><Row title="Lớp học của tôi"'));
edit('src/app/(tabs)/profile.tsx',s=>s.includes('AppVersion')?s:"import {AppVersion} from '../../components/AppVersion';\n"+s.replace('    <Button secondary title="Đăng xuất"','    <AppVersion/>\n    <Button secondary title="Đăng xuất"'));
edit('src/components/SessionGate.tsx',s=>s.includes("'/learning':")?s:s.replace("'/support': ['category'", "'/learning':['open','group','page'],\n    '/support': ['category'"));
edit('src/features/learning/utils.ts',s=>{
 const anchor='  if (value.startsWith("/schedule?")) {';if(s.includes("value.startsWith('/learning?')"))return s;
 return s.replace(anchor,`  if(value.startsWith('/learning?')){const p=new URLSearchParams(value.slice(value.indexOf('?')+1)),clean=new URLSearchParams();for(const key of p.keys())if(!['open','group','page'].includes(key)||p.getAll(key).length!==1)return null;const target=p.get('open');if(target&&!['grades','attendance','documents'].includes(target))return null;if(target)clean.set('open',target);const group=p.get('group');if(group&&!['CURRENT','HISTORY'].includes(group))return null;if(group)clean.set('group',group);const page=p.get('page');if(page!==null){if(!/^\\d+$/.test(page)||!Number.isSafeInteger(Number(page))||Number(page)>=100000)return null;clean.set('page',String(Number(page)));}return clean.size?'/learning?'+clean.toString():'/learning';}\n`+anchor);
});
console.log('MB1–MB3 connection, cache and quick learning UI installed.');
