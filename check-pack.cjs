const fs=require('node:fs'),assert=require('node:assert/strict');
const read=f=>JSON.parse(fs.readFileSync('pack/'+f));
const path='assets/bowsmith/',ids=new Set();
function png(f,w,h){
    const b=fs.readFileSync('pack/'+path+'textures/'+f+'.png');
    assert.equal(b.readUInt32BE(16),w);
    assert.equal(b.readUInt32BE(20),h);
    return b;
}
read('pack.mcmeta');
for(const f of fs.readdirSync('pack/assets/minecraft/items')){
    if(f==='bow.json')continue;
    const root=read('assets/minecraft/items/'+f).model;
    if(f==='clock.json'){
        assert.equal(root.property,'minecraft:custom_model_data');
        assert.equal(root.cases[0].when,'bowsmith:geode_finder');
        assert.equal(root.cases[0].model.model,'bowsmith:item/geode_finder');
        const base=root.fallback;
        assert.equal(base.property,'minecraft:context_dimension');
        assert.equal(base.cases[0].when,'minecraft:overworld');
        for(const [clock,source] of [[base.cases[0].model,'daytime'],[base.fallback,'random']]){
            assert.equal(clock.source,source);assert.equal(clock.scale,64);
            assert.equal(clock.entries.length,65);
            clock.entries.forEach(({threshold,model},i)=>{
                assert.equal(threshold,Math.max(0,i-.5));
                assert.equal(model.model,'minecraft:item/clock_'+String(i%64).padStart(2,'0'));
            });
        }
        continue;
    }
    assert.equal(root.fallback.model,'minecraft:item/'+f.slice(0,-5));
    assert.equal(root.property,'minecraft:custom_model_data');
    for(const entry of root.cases){
        assert(!ids.has(entry.when));ids.add(entry.when);
        if(entry.when==='bowsmith:background'){assert.equal(entry.model.type,'minecraft:empty');continue;}
        const name='item/'+entry.when.slice(9);
        assert.equal(entry.model.model,'bowsmith:'+name);
        const model=read(path+'models/'+name+'.json');
        if(f==='netherite_upgrade_smithing_template.json')assert.deepEqual(model.display.gui.scale,[1,1,1]);
        assert.equal(model.textures.layer0,'bowsmith:'+name);
        png(name,16,16);
    }
}
assert.equal(ids.size,63);
assert.equal(read(path+'lang/en_us.json')['menu.bowsmith.table'],'%s');
const [space,bitmap]=read(path+'font/table.json').providers;
assert.equal(space.type,'space');assert.equal(bitmap.type,'bitmap');
assert.equal(space.advances['\ue000']+8,3);
assert.equal(6+7-bitmap.ascent,3);
assert.equal(bitmap.chars[0],'\ue001');
png('font/table',170,bitmap.height);
console.log('Verified 57 items, 6 menu selectors and table glyph');
const wave=JSON.parse(require('fs').readFileSync('pack/assets/bowsmith/sounds.json')).tidal_wave;
if(JSON.stringify(wave.sounds)!=='["minecraft:liquid/splash"]') throw Error('Tidal Wave must use the single splash');
assert(!fs.existsSync('pack/assets/minecraft/blockstates/mushroom_stem.json'));
for(const name of ['blood','storm','pulse','zephyr','feather','fracture','wind','echo','prism'])
    assert.deepEqual(png('crystal/'+name,64,64),fs.readFileSync('art/heads/'+name+'.png'));
console.log('Verified 9 Crystal Core skins');
assert.equal(read(path+'items/geode_finder.json').model.model,'bowsmith:item/geode_finder');
assert.equal(read(path+'models/item/geode_finder.json').textures.layer0,'bowsmith:item/geode_finder');
png('item/geode_finder',16,16);
assert(!fs.existsSync('pack/assets/minecraft/items/recovery_compass.json'));

// Validate all paths used by the bow. No vanilla sprites should be shipped.
const [bow,overlay]=read('assets/minecraft/items/bow.json').model.models;
assert.equal(bow.on_false.model,'minecraft:item/bow');
assert.equal(bow.on_true.fallback.model,'minecraft:item/bow_pulling_0');
assert.deepEqual(bow.on_true.entries.map(x=>[x.threshold,x.model.model]),[[.65,'minecraft:item/bow_pulling_1'],[.9,'minecraft:item/bow_pulling_2']]);
assert.equal(overlay.cases[0].when,'bowsmith:trims');
assert.equal(overlay.fallback.type,'minecraft:empty');
const trimLayers=overlay.cases[0].model.models;
const names=fs.readdirSync('art/templates').filter(f=>f.endsWith('.png')).map(x=>x.slice(0,-4)).sort();
assert.equal(names.length,22);
const stones=['ruby','sapphire','jade','topaz','amber','onyx','aquamarine','amethyst'].sort();
const loaded=new Set();
function checkLayer(layer,index,full){
 assert.equal(layer.index,index);
 assert.equal(layer.fallback.type,'minecraft:empty');
 assert.deepEqual(layer.cases.map(c=>c.when).sort(),index<3?names:stones);
 for(const entry of layer.cases){
  const key=entry.model.model.split(':')[1];loaded.add(key);
  const shape=read(path+'models/'+key+'.json');
  assert.equal(shape.parent,'bowsmith:item/trims');
  const extra=['sonic','soul_reaper','void_walker'].includes(entry.when);
  // Rasterise at 16 subpixels per texel and verify the closed boundary.
  const inside=new Set(),walls=new Set(),expected=new Set();
  for(const part of shape.elements){
   const [x,y,z]=part.from.map(n=>16*n),[X,Y,Z]=part.to.map(n=>16*n);
   assert.equal(z,119);assert.equal(Z,137);
   if(part.faces.north){
     assert(part.faces.south && X>x && Y>y);
     for(let i=x;i<X;i++)for(let j=y;j<Y;j++){
       const k=i*512+j;assert(!inside.has(k));inside.add(k);
     }
   }else{
     const [face]=Object.keys(part.faces);
     const vertical=['west','east'].includes(face);
     const plane=vertical?x:y;
     assert.equal(plane,vertical?X:Y);
     assert([1,15].includes((plane+512)%16),'Side coincides with wood: '+key);
     for(let k=vertical?y:x;k<(vertical?Y:X);k++){
       const name=[face,plane,k].join('/');
       assert(!walls.has(name));walls.add(name);
     }
   }
  }
  const centers=[];
  for(const k of inside){
   const x=Math.floor(k/512),y=k-512*x;
   if(!inside.has(k-512))expected.add(['west',x,y].join('/'));
   if(!inside.has(k+512))expected.add(['east',x+1,y].join('/'));
   if(!inside.has(k-1))expected.add(['down',y,x].join('/'));
   if(!inside.has(k+1))expected.add(['up',y+1,x].join('/'));
   if(x%16===8 && y%16===8){
     const u=Math.floor(x/16),v=15-Math.floor(y/16);
     centers.push(index%2===0?[v,u]:[u,v]);
   }
  }
  assert.deepEqual(walls,expected);
  if(extra)assert(centers.length>4);
  else assert.equal(centers.length,index<3?4:2);
  for(const [x,y] of centers){
    if(index>=3){assert.equal(x,13);assert([1,2].includes(y-(full?1:0)))}
    else if(!extra)assert(['8,3','9,2','9,3','10,2'].includes([x,y].join(',')));
  }

 }
}
for(let i=0;i<4;i++){
 let part=trimLayers[i];
 if(i<2)checkLayer(part,i+1,false);
 else {
  assert.deepEqual(part.on_false,part.on_true.fallback);
  assert.equal(part.on_true.entries[0].threshold,.9);
  checkLayer(part.on_false,i+1,false);
  checkLayer(part.on_true.entries[0].model,i+1,true);
 }
}
assert.equal(loaded.size,76);
png('item/trims',256,256);
console.log('Verified 76 overlay models, four bow states, 19 inlays and 3 reliefs.');
// Confirm that the five live 16 px slots align with the container item coordinates.
const table=require('node:child_process').execFileSync('convert',['pack/'+path+'textures/font/table.png','-depth','8','rgba:-']);
const at=(x,y)=>table.readUInt32BE(((y-3)*170+x-3)*4);
for(const slot of [4,19,20,24,25]){
 const x=8+18*(slot%9),y=18+18*Math.floor(slot/9);
 for(let i=0;i<16;i++){
   for(let j=0;j<16;j++)assert.equal(at(x+i,y+j),0x898989ff);
   assert.equal(at(x-1,y+i),0x373737ff);
   assert.equal(at(x+16,y+i),0xffffffff);
   assert.equal(at(x+i,y-1),0x373737ff);
   assert.equal(at(x+i,y+16),0xffffffff);
 }
}
console.log('Verified all five Fletching Table wells against inventory coordinates.');
const rawSkin=key=>require('node:child_process').execFileSync('convert',['pack/'+path+'textures/crystal/'+key+'.png','-depth','8','rgba:-']);
for(const name of ['blood','storm','pulse','zephyr','feather','fracture','wind','echo','prism']){
 const original=rawSkin(name),wall=rawSkin(name+'_wall');
 assert.notDeepEqual(wall,original);
 for(const offset of [0,32]){
  const values=(buf,x,y)=>buf.readUInt32BE(4*(64*y+x+offset));
  const src=[],dst=[];
  for(let y=0;y<16;y++)for(let x=0;x<32;x++){
    src.push(values(original,x,y));dst.push(values(wall,x,y));
    if(y<8 && x<8){
      assert.equal(values(wall,x+8,y+8),values(original,x+8,y));
      assert.equal(values(wall,x+24,y+8),values(original,23-x,y));
    }
  }
  assert.deepEqual(src.sort(),dst.sort());
 }
}
console.log('Verified crown, wall contact and both skin layers of all nine wall variants.');

assert.equal(read(path+'lang/en_us.json')['menu.bowsmith.panel'],'%s%s');
const panel=read(path+'font/table.json').providers[2];
assert.equal(panel.chars[0],'\ue002');
assert.equal(6+7-panel.ascent,3);
assert.equal(space.advances['\ue000']+171+space.advances['\ue003'],0);
png('font/panel',170,123);
const marks=read(path+'font/marks.json').providers[0];
assert.equal(marks.chars[0],'◎➶⌛✧❄❤↔◷☠');
png('font/marks',marks.chars[0].length*8,8);
