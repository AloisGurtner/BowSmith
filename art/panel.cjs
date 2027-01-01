// Coordinates relative to the vanilla chest. Keep the outside bevel and inventory.
module.exports=({root,write,set,rgbaColor})=>{
 const w=170,h=123,buf=Buffer.alloc(w*h*4);
 const bg='c6c6c6',light='ffffff',dark='555555',edge='868686';
 function rect(x,y,width,height,hex){
   let c=rgbaColor(hex);
   for(let j=0;j<height;j++)for(let i=0;i<width;i++)
      set(buf,(y-3+j)*w+x-3+i,c);
 }
 rect(3,3,w,h,bg);
 // Recessed toolbar with seven raised tabs, matching the native 18 px pitch.
 rect(7,16,162,20,edge);rect(7,35,162,1,light);
 for(let i=0;i<7;i++){
   let x=25+i*18;
   rect(x,16,18,19,dark);rect(x,16,17,18,light);rect(x+1,17,16,17,bg);
   rect(x,16,1,1,edge);rect(x+17,16,1,1,edge);
 }
 for(let x of [16,160]){
   rect(x-3,24,7,3,'656565');rect(x-1,22,3,7,'656565');
   rect(x-1,24,3,3,'b4e2df');
 }
 // Four rows of wells and a separate footer for navigation.
 rect(7,35,162,72,light);
 for(let row=0;row<4;row++)for(let col=0;col<9;col++){
    let x=7+18*col,y=35+18*row;
    rect(x,y,17,17,'373737');rect(x+1,y+1,16,16,'8b8b8b');
    rect(x+17,y,1,1,edge);rect(x,y+17,1,1,edge);
 }
 rect(7,108,162,16,'b0b0b0');
 for(let i=0;i<5;i++){
   let x=7+i*36;
   rect(x,107,18,18,edge);rect(x,107,17,17,light);rect(x+1,108,16,16,bg);
 }
 write(root+'/textures/font/panel.png',buf,w,h);
};
