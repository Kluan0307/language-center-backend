const c=require('../docker/data-common.cjs');
const tables=['class_sessions','enrollments','enrollment_periods','attendances','final_results','leads','lead_activities','students','payments','payment_corrections','tuition'];
const rows=c.mysql("SELECT table_name,index_name,non_unique,GROUP_CONCAT(column_name ORDER BY seq_in_index) FROM information_schema.statistics WHERE table_schema=DATABASE() AND table_name IN ("+tables.map(t=>"'"+t+"'").join(',')+") GROUP BY table_name,index_name,non_unique ORDER BY table_name,index_name");
c.fs.mkdirSync(c.path.join(c.root,'docs/performance/p123'),{recursive:true});
c.fs.writeFileSync(c.path.join(c.root,'docs/performance/p123/indexes-before.tsv'),rows);
console.log(rows);
