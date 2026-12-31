// Three socket designs. Generate the 16 px sources with node art/expansion.cjs.
const {execFileSync}=require('node:child_process');
const rim=[
'....kkkkkkkk....',
'...klllllmmdk...',
'..klhmmmmmmddk..',
'.klmmdddddddssk.',
'klmddssssssssssk',
'klmdssssssssssdk',
'kmddssssssssssdk',
'kmddssssssssssdk',
'klddssssssssssdk',
'kmddssssssssssdk',
'kmddssssssssssdk',
'kddssssssssssddk',
'.kddssssssssddk.',
'..ksddddddddsk..',
'...kssssssssk...',
'....kkkkkkkk....'];
function icon(name,palette,rows){
 const colors=Object.fromEntries([...('klhmdsABCD')].map((c,i)=>[c,palette.split(' ')[i]]));
 const raw=Buffer.alloc(1024);
 for(let y=0;y<16;y++)for(let x=0;x<16;x++){
  const glyph=rows[y-2]?.[x-3];
  const c=glyph && glyph!=='.'?glyph:rim[y][x];
  if(c!=='.')raw.writeUInt32BE(parseInt(colors[c]+'ff',16),4*(16*y+x));
 }
 execFileSync('convert',['-size','16x16','-depth','8','rgba:-','-strip','PNG32:art/templates/'+name+'.png'],{input:raw});
}
icon('hook','16232d 93d3cb d7ffff 51989a 2b6068 173541 ffffee bcefff 72badb 457499',[
'......kkk.','.....kAABk','.....kBkCk','......kBk.','.......Bk.','..k....Bk.',
'.kAk...BC.','.kABk..BC.','.kB...ABC.','..BAAABC..','...CCCD...']);
icon('signal_fire','291427 ffab68 fff1a6 ca5d33 89313a 451d30 bfffed 39fcec 169db9 e5843d',[
'....B.....','....BB....','..B.CBB...','..BCCAB.B.','.CBAAABBC.','.BAAAAABC.',
'..CBABBC..','...CCCC...','DD......DD','.ADD..DDA.','...DDDD...','.DD....DD.']);
icon('ironclad','20212a fcf5dc ffffff b4aea0 65646b 32343e fffce3 d7d5c6 909497 ce4a36',[
'..AAAAAA..','.ABBBBBBB.','ABBBBBBBBC','BCCBBBBCCB','BDDCBBCDDB','BBCABBACBB',
'.BBAAAABB.','.CBABBABC.','..BABBAA..','..CACBAC..','...CCCC...']);
