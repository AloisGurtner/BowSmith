// Two limbs with a jagged split and hanging bowstring, at native inventory size.
module.exports=function(add,pattern,rgbaColor){
 const palette=Object.fromEntries(Object.entries({
 k:'281a19',b:'66381e',m:'aa5e2a',h:'e99f46',w:'ffe19c',s:'8d8a88',l:'e0ded1',g:'4b3b32'
 }).map(([key,col])=>[key,rgbaColor(col)]));
 add('stick','broken_bow',pattern([
 '...........kkk',
 '........kkkhmk',
 '......kkhhmbkk',
 '.....khmbkkkl.',
 '....khbkk..ls.',
 '....kmk...lg..',
 '....kwk..sg...',
 '.....k...g....',
 '..kwk.........',
 '..khwk........',
 '.khbkk........',
 '.kmkk.........',
 'khbk..........',
 'kmkllssg......',
 'kbkg..........',
 'kk............'
 ],palette));
};
