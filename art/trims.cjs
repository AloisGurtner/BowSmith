// The client supplies all four bow sprites. Only added inlays are generated here.
module.exports=({json,write,root,defs})=>{
 const effects={
 tidal_wave:'00677e 25d6ea b0fffe',shatter:'78391c e3964d ffd493',hourglass:'bc6c1a ffb944 fff3ba',
 curse:'3e6125 87bf27 ddff73',frostbite:'287acc 87e1ff f8ffff',piercing:'756680 b1a5ce f9eaff',
 siege:'78201c f05f32 ffba88',ricochet:'25723a 73de51 d6ffb5',silence:'253143 476377 87b1b8',
 gust:'6c88a5 c3e7ff ffffff',seeker:'155349 2eb879 d1ff74',phase:'69358a bd6de7 f6cdff',
 soul_harvest:'9d2147 f75581 ffb3c1',gilded:'be7711 ffd027 fff68d',levitation:'ab5789 eb99d8 ffe1fd',
 heavy_impact:'45384f 9977bb d0b6ff',hook:'236e79 85c5c6 e1fffc',signal_fire:'c33712 ff7415 ffe074',
 ironclad:'595550 b9b5a3 fffff1',sonic:'043944 1bb4b3 9cfff0',soul_reaper:'113759 00cde5 b6faff',void_walker:'2f1149 8529cf e69fff'
 };
 const gems={ruby:'a31532 ff5576',sapphire:'2146aa 6daeff',jade:'0e823c 5df092',topaz:'cc8709 fff57c',
 amber:'bd410a ff953c',onyx:'201d2f 706c87',aquamarine:'0c9296 70ffec',amethyst:'7021ad d980ff'};
 const relief={sonic:[[7,2,1],[8,1,2],[9,1,0],[10,1,1],[10,0,2]],
 soul_reaper:[[7,2,0],[8,1,1],[8,0,2],[9,1,2],[10,1,1],[11,0,1]],
 void_walker:[[7,2,1],[8,1,2],[9,1,0],[9,0,1],[10,1,2],[11,1,0]]};
 const pixels=Buffer.alloc(256*256*4),palette=new Map();
 function faces(c){
   if(!palette.has(c)){
     const i=palette.size;palette.set(c,i);// Separate palette colours even at mip level four.
     const value=parseInt(c+'ff',16);
     for(let v=0;v<16;v++)for(let u=0;u<16;u++)
       pixels.writeUInt32BE(value,4*((16*(i>>4)+v)*256+16*(i%16)+u));
   }
   const i=palette.get(c),u=i%16,v=i>>4;
   return Object.fromEntries(['north','south','east','west','up','down'].map(f=>[f,{texture:'#trim',uv:[u+.25,v+.25,u+.75,v+.75]}]));
 }
 const model=m=>({type:'minecraft:model',model:m});
 const select=(index,cases,fallback={type:'minecraft:empty'})=>({type:'minecraft:select',property:'minecraft:custom_model_data',index,cases,fallback});
 // Functional alignment with the standard held-item poses. Avoid coplanar faces.
 const display={ground:{translation:[0,2,0],scale:[.5,.5,.5]},fixed:{rotation:[0,180,0]},head:{rotation:[0,180,0],translation:[0,13,7]}};
 for(const [side,y,angle] of [['right',260,-90],['left',-280,90]]){
   display['thirdperson_'+side+'hand']={rotation:[-80,y,angle*4/9],translation:[-1,-2,2.5],scale:[.9,.9,.9]};
   display['firstperson_'+side+'hand']={rotation:[0,angle,-angle*25/90],translation:[1.13,3.2,1.13],scale:[.68,.68,.68]};
 }
 const texture='bowsmith:item/trims';
 json(root+'/models/item/trims.json',{gui_light:'front',display,textures:{particle:texture,trim:texture}});
 // Extrude the outline by 1/16 of a sprite pixel, including along X and Y.
 // Split at outline corners to keep neighbouring colours from overlapping.
 function mesh(dots,lower,colors){
   const parts=[];
   const cells=dots.map(([a,b,i])=>({x:lower?b:a,y:15-(lower?a:b),c:colors[i]}));
   const cuts=axis=>[...new Set(cells.flatMap(p=>[p[axis]-.0625,p[axis],p[axis]+1,p[axis]+1.0625]))].sort((a,b)=>a-b);
   const xs=cuts('x'),ys=cuts('y');
   const grid=ys.slice(1).map((top,j)=>xs.slice(1).map((right,i)=>{
     const x=(xs[i]+right)/2,y=(ys[j]+top)/2;
     const dist=p=>Math.max(0,Math.abs(x-p.x-.5)-.5)**2+Math.max(0,Math.abs(y-p.y-.5)-.5)**2;
     let best,score=Infinity;
     for(const p of cells){
       if(Math.abs(x-p.x-.5)>.5625 || Math.abs(y-p.y-.5)>.5625)continue;
       if(dist(p)<score){score=dist(p);best=p.c;}
     }
     return best;
   }));
   // Merge top and bottom faces into colour runs. Only the perimeter gets sides.
   const seen=new Set();
   for(let j=0;j<grid.length;j++)for(let i=0;i<grid[j].length;i++){
     const c=grid[j][i];if(!c)continue;
     const id=(x,y)=>y*xs.length+x;
     const free=(x,y)=>grid[y]?.[x]===c&&!seen.has(id(x,y));
     if(!free(i,j))continue;
     let r=i+1,t=j+1;
     while(free(r,j))r++;
     outer:while(t<grid.length){
       for(let x=i;x<r;x++)if(!free(x,t))break outer;
       t++;
     }
     for(let y=j;y<t;y++)for(let x=i;x<r;x++)seen.add(id(x,y));
     const {north,south}=faces(c);
     parts.push({from:[xs[i],ys[j],7.4375],to:[xs[r],ys[t],8.5625],faces:{north,south}});
   }
   for(const [name,dx,dy] of [['west',-1,0],['east',1,0],['down',0,-1],['up',0,1]]){
     const u=dx?ys:xs,v=dx?xs:ys;
     const color=(i,j)=>dx?grid[i]?.[j]:grid[j]?.[i];
     for(let j=0;j<v.length-1;j++){
       const edge=i=>color(i,j+dx+dy)?null:color(i,j);
       for(let i=0;i<u.length-1;){
         const c=edge(i);if(!c){i++;continue;}
         let r=i+1;while(r<u.length-1 && edge(r)===c)r++;
         const k=v[j+(dx+dy>0?1:0)];
         const point=(a,z)=>dx?[k,a,z]:[a,k,z];
         parts.push({from:point(u[i],7.4375),to:point(u[r],8.5625),faces:{[name]:faces(c)[name]}});
         i=r;
       }
     }
   }
   return parts;
 }
 function layer(slot,full=false){
    const lower=slot%2===0,gem=slot>2;
    const cases=Object.entries(gem?gems:effects).map(([when,colors])=>{
      const filename='item/trims/'+(lower?'lower_':'upper_')+when+(full?'_drawn':'');
      const dots=gem?[[13,full?2:1,1],[13,full?3:2,0]]:[[8,3,0],[9,2,2],[9,3,1],[10,2,1],...(relief[when]||[])];
      for(const [,,i] of dots)faces(colors.split(' ')[i]); // Preserve the 0.12.2 palette order.
      const elements=mesh(dots,lower,colors.split(' '));
      json(root+'/models/'+filename+'.json',{parent:'bowsmith:item/trims',elements});
      return {when,model:model('bowsmith:'+filename)};
    });
    return select(slot,cases);
 }
 require('fs').mkdirSync(root+'/models/item/trims',{recursive:true});
 const draw=(fallback,entries)=>({type:'minecraft:condition',property:'minecraft:using_item',on_false:fallback,
   on_true:{type:'minecraft:range_dispatch',property:'minecraft:use_duration',scale:.05,fallback:entries[0],entries:entries.slice(1).map(([threshold,model])=>({threshold,model}))}});
 const bow=i=>model('minecraft:item/bow'+(i<0?'':'_pulling_'+i));
 const vanilla=draw(bow(-1),[bow(0),[.65,bow(1)],[.9,bow(2)]]);
 const sockets=slot=>{const base=layer(slot);return draw(base,[base,[.9,layer(slot,true)]])};
 const trims={type:'minecraft:composite',models:[layer(1),layer(2),sockets(3),sockets(4)]};
 json(defs+'/bow.json',{model:{type:'minecraft:composite',models:[vanilla,select(0,[{when:'bowsmith:trims',model:trims}])]}});
 write(root+'/textures/item/trims.png',pixels,256,256);
};
