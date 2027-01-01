// Run from the project root with Node.js, ImageMagick and zip.
const fs=require('node:fs'), {execFileSync:run}=require('node:child_process');
const root='pack/assets/bowsmith',tex=root+'/textures/item',defs='pack/assets/minecraft/items';
for(const path of [tex,defs,root+'/models/item',root+'/textures/font',root+'/font',root+'/lang'])
    fs.mkdirSync(path,{recursive:true});
const json=(name,value)=>fs.writeFileSync(name,JSON.stringify(value,null,2)+'\n');
const rgba=(name)=>run('convert',[name,'-depth','8','rgba:-']);
const write=(name,bytes,w=16,h=16)=>run('convert',['-size',w+'x'+h,'-depth','8','rgba:-','-strip','PNG32:'+name],{input:bytes});
const pixel=(buf,i)=>buf.subarray(i*4,i*4+4);
const set=(buf,i,v)=>buf.set(v,4*i);
const rgbaColor=s=>Buffer.from(s+'ff','hex');
const bright=p=>p[0]*.3+p[1]*.6+p[2]*.1;
const cases={};
function add(base,key,bytes){
    let model={type:'minecraft:empty'};
    if(bytes){
        if(bytes.length!==1024)throw Error(key);
        write(tex+'/'+key+'.png',bytes);
        json(root+'/models/item/'+key+'.json',{parent:'minecraft:item/generated',...(base==='netherite_upgrade_smithing_template'?{display:{gui:{scale:[1,1,1]}}}:{}),textures:{layer0:'bowsmith:item/'+key}});
        model={type:'minecraft:model',model:'bowsmith:item/'+key};
    }
    (cases[base]??=[]).push({when:'bowsmith:'+key,model});
}
json(root+'/sounds.json',{tidal_wave:{subtitle:'subtitles.entity.generic.splash',sounds:['minecraft:liquid/splash']}});
json('pack/pack.mcmeta',{pack:{description:'BowSmith 0.19.0  •  Interface Update',min_format:[84,0],max_format:[104,99]}});
for(const f of fs.readdirSync('art/templates').filter(f=>f.endsWith('.png')).sort())
    add('netherite_upgrade_smithing_template',f.slice(0,-4),rgba('art/templates/'+f));

function pattern(rows,colors){
    const out=Buffer.alloc(1024);
    rows.forEach((v,y)=>[...v].forEach((q,x)=>{
        if(q!=='.')set(out,16*(y+Math.floor((16-rows.length)/2))+x+1,colors[q]);
    }));
    return out;
}
// A separate item definition leaves ordinary recovery compasses untouched.
fs.mkdirSync(root+'/items',{recursive:true});
const finderPalette=Object.fromEntries(Object.entries({
    k:'19162a',s:'4c435d',m:'897b94',h:'e3dce2',b:'272043',v:'644198',
    p:'ac69eb',l:'e0a7ff',w:'fff6ff',g:'ebb456',a:'a46029'
}).map(([k,v])=>[k,rgbaColor(v)]));
write(tex+'/geode_finder.png',pattern([
    '.....kkkk.....',
    '....kgwwgk....',
    '...kkgkkakkk..',
    '..khhmgghmsk..',
    '.khmbbllbbmsk.',
    'khmbblwpvbbmsk',
    'khbblwwlpvbbsk',
    'kmblwwllppvbsk',
    'kggvllppvvmgak',
    'kmbbvpvvvbbssk',
    'ksmbbvvvbbmskk',
    '.ksmbbgbbmskk.',
    '..kssmgmsskk..',
    '...kksssskk...',
    '.....kkkk.....'
],finderPalette));
json(root+'/models/item/geode_finder.json',{parent:'minecraft:item/generated',textures:{layer0:'bowsmith:item/geode_finder'}});
json(root+'/items/geode_finder.json',{model:{type:'minecraft:model',model:'bowsmith:item/geode_finder'}});
cases.amethyst_shard=[{when:'bowsmith:geode_finder',model:{type:'minecraft:model',model:'bowsmith:item/geode_finder'}}];
// Resolve an ordinary clock through the client's 64 original frames.
// Keep the former shard selector available for old unconverted finders.
const clockCycle=source=>({
    type:'minecraft:range_dispatch',property:'minecraft:time',source,scale:64,
    entries:Array.from({length:65},(_,i)=>({threshold:Math.max(0,i-.5),
        model:{type:'minecraft:model',model:'minecraft:item/clock_'+String(i%64).padStart(2,'0')}}))
});
json(defs+'/clock.json',{model:{type:'minecraft:select',property:'minecraft:custom_model_data',index:0,
    cases:cases.amethyst_shard,fallback:{type:'minecraft:select',property:'minecraft:context_dimension',
        cases:[{when:'minecraft:overworld',model:clockCycle('daytime')}],fallback:clockCycle('random')}}});
const names=['blood','storm','pulse','zephyr','feather','fracture','wind','echo'];
require('./crystal-models.cjs')({root,json,write,names,rgba});
const dyes=['red','blue','lime','yellow','orange','black','light_blue','purple'];
for(const [i,name] of names.entries()){
    const k=name+'_gem',base=dyes[i]+'_dye',b=rgba('art/gems/'+k+'.png');
    const palette=Array.from(new Set(Array.from({length:256},(_,j)=>pixel(b,j).toString('hex'))))
        .map(h=>Buffer.from(h,'hex')).filter(p=>p[3]).sort((a,b)=>bright(a)-bright(b));
    const colors=Array.from({length:6},(_,j)=>palette[Math.round(j*(palette.length-1)/6)]);
    const raw=pattern(['.......00','....000430','...0543430','..054332210','.0443211230','.032214330','..0103320','....0000'],colors);
    add(base,'raw_'+k,raw);
    const cut=Buffer.alloc(1024),perfect=Buffer.from(b);
    let shine=0,score=-1;
    for(let y=0;y<16;y++)for(let x=0;x<16;x++){
        const j=y*16+x,p=pixel(b,j);
        if(x>=2&&x<=13&&y>=2&&y<=13){
            const q=pixel(b,16*Math.floor((y-1.5)*16/12)+Math.floor((x-1.5)*16/12));
            if(q[3])set(cut,j,colors[[0,1,2,3,3,4,4][Math.min(6,palette.findIndex(c=>c.equals(q)))]]);
        }
        if(!p[3])continue;
        if(x>=2&&x<=10&&y>=2&&y<=9&&bright(p)>score){score=bright(p);shine=j;}
        if(bright(p)>bright(colors[2]))set(perfect,j,p.map((v,a)=>a===3?255:Math.round(v+.15*(255-v))));
    }
    for(const delta of [0,1,-1,16,-16,2,-2,32,-32]){
        const j=shine+delta;
        if(pixel(b,j)[3])set(perfect,j,[2,32].includes(Math.abs(delta))?palette.at(-1):rgbaColor('ffffff'));
    }
    // Keep an unbroken rim on the smaller cut. Preserve the approved polished art.
    const before=Buffer.from(cut);
    for(let j=17;j<239;j++){
        if(pixel(before,j)[3]&&[-1,1,-16,16].some(d=>!pixel(before,j+d)[3]))set(cut,j,colors[0]);
    }
    // A small fixed glint on the highest grade, with no animated or enchanted layer.
    const glint=(i===1||i===2?3:12)+16*(i===1||i===2?3:2);
    for(const delta of [0,1,-1,16,-16])set(perfect,glint+delta,delta===0?rgbaColor('ffffff'):palette.at(-1));
    add(base,'cut_'+k,cut);
    add(base,'polished_'+k,b);
    add(base,'pristine_'+k,perfect);
}
const prism=pattern(['....000000','...05666330','..0565454230','.056544342230','05666666666630','01324566634810','.013245654810','..0132454810','...01234810','....012310','.....0110','......00'],
    ['45495e','727996','9baccc','c7d9ed','e1edff','f1ffff','ffffff','fff0b7','efc9ff'].map(rgbaColor));
add('white_dye','prism_gem',prism);
require('./art/bow-icon.cjs');

// The title origin is (8,6). Keep the native outer bevel and player inventory.
let gui=rgba('art/gui/menu.png');
// Align the mockup's recessed slots with the actual 18-pixel container grid.
for(const [x,y,w] of [[79,18,18],[25,54,36],[115,54,36]]){
    for(let row=y-1;row<y+17;row++)for(let col=x;col<x+w;col++)set(gui,row*176+col,pixel(gui,(row+1)*176+col));
    for(let col=x;col<x+w;col++)set(gui,(y+17)*176+col,rgbaColor(y===18?'dedede':'ababab'));
}
for(const [base,key,x,y] of [['gray','empty_bow',80,18],['light_blue','empty_template',26,54],['lime','empty_crystal',116,54]]){
    const icon=Buffer.alloc(1024);
    for(let j=0;j<256;j++){
        const idx=(Math.floor(j/16)+y)*176+x+j%16;
        const p=pixel(gui,idx);
        if(p[0]!==137)set(icon,j,p);
        set(gui,idx,rgbaColor('898989'));
        if(y===54)set(gui,idx+18,rgbaColor('898989'));
    }
    add(base+'_stained_glass_pane',key,icon);
}
require('./art/table.cjs')({gui,pixel,set,rgbaColor});
add('white_stained_glass_pane','background',null);
add('book','help',pattern([
    '..0000000000..',
    '.0111111111120',
    '.0122444442230',
    '.0124422244230',
    '.0122222244230',
    '.0122222442230',
    '.0122224422230',
    '.0122222222230',
    '.0122224422230',
    '.0122222222230',
    '.0233333333330',
    '..0000000000..',
    '..............',
    '..............',
    '..............',
    '..............'
],['616161','f3f3f3','bcbcbc','878787','424242'].map(rgbaColor)));
add('gray_stained_glass_pane','locked',pattern(['.....0000','....011110','....01..10','...00000000','...02222220','...02211220','...02211220','...02222220','...00000000'],['513434','ede0c5','a05a53'].map(rgbaColor)));
const glyph=Buffer.alloc(170*71*4);
for(let y=0;y<71;y++)for(let x=0;x<170;x++)set(glyph,y*170+x,pixel(gui,(y+3)*176+x+3));
write(root+'/textures/font/table.png',glyph,170,71);
require('./art/marks.cjs')({root,write,set,rgbaColor,json});
require('./art/panel.cjs')({root,write,set,rgbaColor});
json(root+'/lang/en_us.json',{'menu.bowsmith.table':'%s','menu.bowsmith.panel':'%s%s','tooltip.bowsmith.mark':'%s'});
json(root+'/font/table.json',{providers:[
    {type:'space',advances:{'\ue000':-5,'\ue003':-166}},
    {type:'bitmap',file:'bowsmith:font/table.png',height:71,ascent:10,chars:['\ue001']},
    {type:'bitmap',file:'bowsmith:font/panel.png',height:123,ascent:10,chars:['\ue002']}
]});
require('./art/broken.cjs')(add,pattern,rgbaColor);
for(const [id,list] of Object.entries(cases)){
    json(defs+'/'+id+'.json',{model:{type:'minecraft:select',property:'minecraft:custom_model_data',index:0,cases:list,
        fallback:{type:'minecraft:model',model:'minecraft:item/'+id}}});
}
require('./art/trims.cjs')({json,write,root,defs});
fs.mkdirSync('dist',{recursive:true});
const out='../dist/BowSmith-0.19.0-Resources.zip';
fs.rmSync('pack/'+out,{force:true});
// Stable file order and timestamps keep the hosted ZIP reproducible.
const entries=run('find',['pack.mcmeta','pack.png','assets','-type','f'],{cwd:'pack',encoding:'utf8'}).trim().split('\n').sort();
run('touch',['-t','202601010000.00',...entries],{cwd:'pack',env:{...process.env,TZ:'UTC'}});
run('zip',['-Xq',out,...entries],{cwd:'pack',env:{...process.env,TZ:'UTC'}});
const hash=require('node:crypto').createHash('sha1').update(fs.readFileSync('pack/'+out)).digest('hex');
// The published hash is pinned in src/main/resources/pack.sha1.
fs.writeFileSync('dist/BowSmith-0.19.0-Resources.sha1',hash+'\n');
