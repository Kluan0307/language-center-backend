// Additive schema-only migration on the existing Docker database. Safe to rerun.
const c=require('../docker/data-common.cjs'),{fs,path,root,assert}=c;
const tables=['students','leads','enrollments','class_sessions','attendances','tuition','payments','payment_corrections','final_results'];
const digest=()=>c.sha(tables.map(t=>c.mysql('SELECT * FROM `'+t+'` ORDER BY 1')).join('\n'));
c.context();const before=digest();c.mysql(fs.readFileSync(path.join(root,'docs/migrations/V036__report_performance_indexes.sql'),'utf8'));const after=digest();assert.equal(after,before,'Concurrent business data change; inspect before claiming data unchanged');
const indexes=c.mysql("SELECT table_name,index_name,GROUP_CONCAT(column_name ORDER BY seq_in_index) FROM information_schema.statistics WHERE table_schema=DATABASE() AND index_name LIKE 'idx_report_%' GROUP BY table_name,index_name ORDER BY table_name,index_name");
assert.equal(indexes.split(/\r?\n/).filter(Boolean).length,9);
const out=path.join(root,'docs/performance/p123');fs.mkdirSync(out,{recursive:true});fs.writeFileSync(path.join(out,'migration.json'),JSON.stringify({appliedAt:new Date().toISOString(),migration:'V036__report_performance_indexes.sql',indexes:indexes.split('\n'),businessDataUnchanged:true,sha256:after},null,2));console.log('Nine report indexes present; business data unchanged');
