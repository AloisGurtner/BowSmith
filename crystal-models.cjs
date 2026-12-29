const fs=require('node:fs');
module.exports=function buildCrystals({root,names}){
    const dest=root+'/textures/crystal';
    fs.mkdirSync(dest,{recursive:true});
    for(const name of [...names,'prism'])
        fs.copyFileSync('art/heads/'+name+'.png',dest+'/'+name+'.png');
};
