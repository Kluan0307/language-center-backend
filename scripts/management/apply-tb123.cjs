// Additive local Docker migration with private SQL backup and row-hash verification.
const c=require('../docker/data-common.cjs'),{fs,path,root,assert,mysql}=c;
const folder=path.join(root,'storage','tb123-migration-'+Date.now());fs.mkdirSync(folder,{recursive:true});
const before=c.dockerSnapshot();
const sql=c.compose(['exec','-T','mysql','sh','-c','MYSQL_PWD="$MYSQL_ROOT_PASSWORD" exec mysqldump --user=root --single-transaction --no-tablespaces --skip-comments --set-gtid-purged=OFF "$MYSQL_DATABASE"']);fs.writeFileSync(path.join(folder,'database.sql'),sql);
mysql(fs.readFileSync(path.join(root,'docs/migrations/V034__management_notifications.sql'),'utf8'));
const after=c.dockerSnapshot(),old=new Set(before.tables.map(t=>t.name));
assert.deepEqual(after.tables.filter(t=>old.has(t.name)),before.tables,'Existing rows changed while applying V034; inspect private backup');
for(const name of ['management_event_outbox','management_notifications'])assert.ok(after.tables.some(t=>t.name===name));
const column=mysql("SELECT data_type,character_maximum_length FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='management_event_outbox' AND column_name='resource_id'").trim();assert.equal(column,'varchar\t80');
const report={checkedAt:new Date().toISOString(),migration:'V034',existingTablesVerified:before.tables.length,existingRowsUnchanged:true,privateBackupCreated:true,addedTables:after.tables.filter(t=>!old.has(t.name)).map(t=>t.name)};
fs.writeFileSync(path.join(folder,'migration.json'),JSON.stringify(report,null,2));fs.mkdirSync(path.join(root,'docs/management-notifications'),{recursive:true});fs.writeFileSync(path.join(root,'docs/management-notifications/tb123-migration.json'),JSON.stringify(report,null,2));console.log(JSON.stringify(report));
