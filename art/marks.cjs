// Monochrome 7 px glyphs tinted by the tooltip. No global font overrides.
module.exports=({root,write,set,rgbaColor,json})=>{
 const glyphs={
   '◎':[62,65,93,85,93,65,62],
   '➶':[7,3,5,8,52,40,16],
   '⌛':[127,34,28,8,28,62,127],
   '✧':[8,8,20,99,20,8,8],
   '❄':[8,42,28,107,28,42,8],
   '❤':[54,127,127,127,62,28,8],
   '↔':[0,34,65,127,65,34,0],
   '◷':[62,73,73,79,65,65,62],
   '☠':[62,127,73,73,127,42,42]
 };
 const chars=Object.keys(glyphs).join(''),width=8*chars.length;
 const bitmap=Buffer.alloc(width*8*4);
 Object.values(glyphs).forEach((rows,index)=>rows.forEach((bits,y)=>{
   for(let x=0;x<7;x++)if(bits & (64>>x))set(bitmap,y*width+8*index+x,rgbaColor('ffffff'));
 }));
 write(root+'/textures/font/marks.png',bitmap,width,8);
 json(root+'/font/marks.json',{providers:[{type:'bitmap',file:'bowsmith:font/marks.png',height:8,ascent:7,chars:[chars]}]});
};
