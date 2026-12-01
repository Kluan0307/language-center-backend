const c=require('../docker/data-common.cjs'),path=require('path');
c.compose(['-f',path.join(c.root,'compose.performance.yaml'),'config','--quiet']);
console.log('Merged performance Compose configuration valid');
