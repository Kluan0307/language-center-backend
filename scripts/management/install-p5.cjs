const c=require('../docker/data-common.cjs');c.compose(['build','web-admin']);c.compose(['up','-d','--no-deps','web-admin']);console.log('P5 web-admin rebuilt and started');
