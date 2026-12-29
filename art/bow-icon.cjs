// Original pixel art for the BowSmith pack list.
const N=64,b=Buffer.alloc(N*N*3);
function pt(x,y,c){if(x>=0&&y>=0&&x<N&&y<N)b.writeUIntBE(parseInt(c,16),3*(N*y+x),3)}
for(let y=0;y<N;y++)for(let x=0;x<N;x++){
    let d=Math.hypot(x-32,y-32);
    pt(x,y,d<14?'322163':d<21?'241849':d<28?'1b1336':d<34?'12112a':'090c1c');
}
function line(x,y,X,Y,c,r=0){
    let n=Math.max(Math.abs(X-x),Math.abs(Y-y),1);
    for(let i=0;i<=n;i++)for(let a=-r;a<=r;a++)for(let h=-r;h<=r;h++)
        if(Math.abs(a)+Math.abs(h)<=r)pt(Math.round(x+i*(X-x)/n)+a,Math.round(y+i*(Y-y)/n)+h,c);
}
function star(x,y,r,c){line(x-r,y,x+r,y,c);line(x,y-r,x,y+r,c);pt(x,y,'ffffff')}
for(let [x,y] of [[6,17],[54,8],[52,45],[11,47],[43,55],[26,19],[58,23],[6,55],[21,52],[8,37],[38,6],[12,7],[56,56]])star(x,y,1,'9367e7');
for(let [x,y] of [[43,12],[18,39],[50,54],[55,17]])star(x,y,2,'43e3ed');
for(let side of [-1,1]){
    let L=(x,y,X,Y,c,r=0)=>line(x,32+y*side,X,32+Y*side,c,r);
    L(8,0,18,26,'174a78',1);L(8,0,18,26,'68faff');
    const arc=[[33,0],[32,9],[30,14],[26,18],[19,22],[16,26],[14,27]];
    for(let [c,r] of [['07091a',5],['713055',4],['ffb443',3],['46218a',2],['9662ff',1]]){
        for(let i=1;i<arc.length;i++)L(...arc[i-1],...arc[i],c,r);
    }
    L(33,8,31,14,'efbcff');L(30,15,23,20,'deb2ff');L(20,21,16,25,'faf1bd');
    L(27,8,28,14,'120e31',2);L(27,8,28,14,'ffc055',1);
    L(35,12,39,20,'171335',2);L(34,12,39,20,'fac151',1);L(34,12,38,19,'fff6ab');
    L(32,13,35,16,'b36936',1);L(33,12,35,15,'fdde77');
    L(15,26,10,26,'dd7639',1);L(16,26,10,25,'ffe784');
    L(20,21,21,25,'823a34',1);L(20,21,21,24,'ffdd74');
    L(30,6,36,6,'0e0b21',2);L(30,6,36,6,'ffbe52',1);L(30,6,36,6,'fff68a');
    for(let [r,c] of [[3,'090b23'],[2,'1baac5'],[1,'86ffff'],[0,'ffffff']])L(32,11,32,12,c,r);
}
line(33,28,33,36,'161027',3);line(33,28,33,36,'9b4942',2);
for(let y=28;y<37;y+=3)line(31,y,35,y-1,'ffc450');
line(4,32,59,32,'137da6',2);line(5,32,58,32,'5ffffb',1);line(8,32,60,32,'ffffff');
for(let s of [-1,1]){
 for(let x=0;x<3;x++)line(4+x*3,32+4*s,8+x*3,32,'e0a1ff',1);
 for(let i=0;i<8;i++)line(45+i,32+s*i,60,32,'18b5d7');
 line(46,32+s*7,60,32,'7cffff',1);line(47,32+s*7,54,32,'ffffff');
}
line(48,32,60,32,'ffffff');star(53,32,3,'ffffff');
require('node:child_process').execFileSync('convert',['-size','64x64','-depth','8','rgb:-','-sample','256x256','-strip','pack/pack.png'],{input:b});
