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
    const root=read('assets/minecraft/items/'+f).model;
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
assert.equal(ids.size,59);
assert.equal(read(path+'lang/en_us.json')['menu.bowsmith.table'],'%s');
const [space,bitmap]=read(path+'font/table.json').providers;
assert.equal(space.type,'space');assert.equal(bitmap.type,'bitmap');
assert.equal(space.advances['\ue000']+8,3);
assert.equal(6+7-bitmap.ascent,3);
assert.equal(bitmap.chars[0],'\ue001');
png('font/table',170,bitmap.height);
console.log('Verified 53 items, 6 menu selectors and table glyph');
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
