// Additive migration: private backup and row-by-row fingerprints before deployment.
const c=require('../docker/data-common.cjs'),{fs,path,root,assert,mysql}=c;
const folder=path.join(root,'storage','tb45-migration-'+Date.now());fs.mkdirSync(folder,{recursive:true});
const before=c.dockerSnapshot();
fs.writeFileSync(path.join(folder,'database.sql'),c.compose(['exec','-T','mysql','sh','-c','MYSQL_PWD="$MYSQL_ROOT_PASSWORD" exec mysqldump --user=root --single-transaction --no-tablespaces --skip-comments --set-gtid-purged=OFF "$MYSQL_DATABASE"']));
mysql(fs.readFileSync(path.join(root,'docs/migrations/V035__management_notification_sources.sql'),'utf8'));
const after=c.dockerSnapshot(),old=new Set(before.tables.map(t=>t.name));
assert.deepEqual(after.tables.filter(t=>old.has(t.name)),before.tables,'Existing rows changed; inspect private backup');
assert.equal(mysql("SELECT COUNT(*) FROM management_notification_rollout WHERE code='due-events'").trim(),'1');
const report={checkedAt:new Date().toISOString(),migration:'V035',existingTablesVerified:before.tables.length,existingRowsUnchanged:true,privateBackupCreated:true,addedTables:after.tables.filter(t=>!old.has(t.name)).map(t=>t.name)};
fs.writeFileSync(path.join(folder,'migration.json'),JSON.stringify(report,null,2));fs.mkdirSync(path.join(root,'docs/management-notifications/tb45'),{recursive:true});fs.writeFileSync(path.join(root,'docs/management-notifications/tb45/migration.json'),JSON.stringify(report,null,2));console.log(JSON.stringify(report));
