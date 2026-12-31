const fs=require('node:fs');
// Pitch both UV nets forward one quarter turn. Vanilla wall heads supply yaw.
function wallNet(src){
    if(src.length!==64*64*4)throw Error('Expected 64 square head skin');
    const out=Buffer.from(src);
    for(const offset of [0,32]){
        function face(dx,dy,sx,sy,rot){
            for(let y=0;y<8;y++)for(let x=0;x<8;x++){
                const [u,v]=rot(x,y);
                const start=((sy+v)*64+offset+sx+u)*4;
                src.copy(out,((dy+y)*64+offset+dx+x)*4,start,start+4);
            }
        }
        face(8,8,8,0,(x,y)=>[x,y]);          // crown -> front
        face(24,8,16,0,(x,y)=>[7-x,y]);      // base -> support
        face(8,0,24,8,(x,y)=>[7-x,7-y]);
        face(16,0,8,8,(x,y)=>[x,7-y]);
        face(0,8,0,8,(x,y)=>[y,7-x]);
        face(16,8,16,8,(x,y)=>[7-y,x]);
    }
    return out;
}
module.exports=function buildCrystals({root,names,write,rgba}){
    const dest=root+'/textures/crystal';
    fs.mkdirSync(dest,{recursive:true});
    for(const name of [...names,'prism']){
        const source='art/heads/'+name+'.png';
        fs.copyFileSync(source,dest+'/'+name+'.png');
        write(dest+'/'+name+'_wall.png',wallNet(rgba(source)),64,64);
    }
};
