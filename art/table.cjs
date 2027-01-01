// The inventory stays native. Render only the header, five wells and routing arrows.
module.exports=function table({gui,pixel,set,rgbaColor}){
 const ink=rgbaColor('404040'),bg=rgbaColor('c6c6c6'),slot=rgbaColor('898989'),
       shade=rgbaColor('373737'),white=rgbaColor('ffffff'),mid=rgbaColor('8b8b8b');
 const src=Buffer.from(gui);
 const dot=(x,y,c)=>set(gui,176*y+x,c);
 function rect(x,y,w,h,c){for(let i=0;i<h;i++)for(let j=0;j<w;j++)dot(x+j,y+i,c)}
 rect(3,3,170,71,bg);
 // Reuse the English pixel lettering from our original workbench.
 function label(s,t,w,x,y){
  for(let i=0;i<(t===6?8:7);i++)for(let j=0;j<w;j++)if(pixel(src,176*(t+i)+s+j)[0]<110)dot(x+j,y+i,ink);
 }
 label(49,6,77,8,6);
 label(13,32,50,18,32);
 // Gems, centred above the right pair.
 const letters=[[14,17,16,23,17,17,14],[0,0,14,17,31,16,14],[0,0,26,21,21,21,21],[0,0,15,16,14,1,30]];
 letters.forEach((rows,k)=>rows.forEach((bits,y)=>{
   for(let x=0;x<5;x++)if(bits & (16>>x))dot(122+k*6+x,32+y,ink);
 }));
 function recess(x,y,w,h){
  rect(x,y,w,h,shade);rect(x+1,y+1,w-1,h-1,white);
  dot(x+w-1,y,mid);dot(x,y+h-1,mid);
  rect(x+1,y+1,w-2,h-2,slot);
 }
 // Anvil-style result frame. Item starts at x=80 y=18.
 rect(76,15,24,22,white);
 rect(77,16,23,21,rgbaColor('555555'));
 rect(77,16,22,20,bg);
 recess(79,17,18,18);
 for(const x of [25,43,115,133])recess(x,53,18,18);
 // Short bevelled arrows point from each pair toward the bow.
 for(let side=0;side<2;side++){
   const point=(x,y,c)=>dot(side?175-x:x,y,c);
   for(const [dy,c] of [[1,white],[0,rgbaColor('777777')]]){
    for(let i=0;i<10;i++)for(let j=0;j<4;j++)point(63+i,50-i+j+dy,c);
    for(let i=0;i<8;i++)for(let j=0;j<=i;j++)point(66+i,41+j+dy,c);
   }
 }
};
