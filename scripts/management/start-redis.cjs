const c=require('../docker/data-common.cjs');c.compose(['up','-d','--no-deps','redis']);console.log('Redis started without changing application containers');
