// Recover only QL6-labelled resources from an interrupted disposable run.
const c=require('../docker/data-common.cjs'),{assert,docker,mysql}=c;
const stamp=process.argv[2];assert.match(stamp??'',/^\d{13}$/);
const network='lc-ql6-'+stamp,db='lc_dck6_restore_'+stamp,user='lc_q6_'+stamp;
const ids=docker(['ps','-aq','--filter','label=lc.acceptance=ql6']).trim().split(/\r?\n/).filter(Boolean);
for(const id of ids){const s=JSON.parse(docker(['inspect',id]))[0];if(!s.Name.endsWith('-'+stamp)&&!s.Name.endsWith('-'+stamp+'-replica'))continue;assert.match(s.Name,/^\/lc-ql6-[a-z-]+-\d+(-replica)?$/);assert.equal(s.Config.Labels['lc.acceptance'],'ql6');docker(['rm','-f',id]);}
const net=JSON.parse(docker(['network','inspect',network]))[0];assert.equal(net.Labels['lc.acceptance'],'ql6');for(const [id,item] of Object.entries(net.Containers??{})){assert.match(item.Name,/^language-center-mysql-1$/);docker(['network','disconnect',network,id]);}docker(['network','rm',network]);
mysql('DROP DATABASE IF EXISTS `'+db+'`');mysql("DROP USER IF EXISTS '"+user+"'@'%'");console.log('Recovered disposable QL6 resources for '+stamp);
