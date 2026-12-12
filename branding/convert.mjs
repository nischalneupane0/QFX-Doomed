import {readFileSync,writeFileSync} from "node:fs";
const svg=readFileSync(new URL("QFX_Doomed_Refined_Dark.svg",import.meta.url),"utf8");
const save=(key,content)=>writeFileSync(new URL("../res/"+key+".xml",import.meta.url),content+"\n");
const paths=[];
for(const [,fill,rule,group] of svg.matchAll(/<g id="[^"]+" fill="(#[a-f0-9]+)"(.*?)>(.*?)<\/g>/gs)){
  for(const [,d,offset] of group.matchAll(/<path d="([^"]+)"(?: transform="translate\((\d+) 0\)")?\/>/g)){
    paths.push('    <group android:translateX="'+(offset||0)+'"><path android:fillColor="'+fill+'" android:fillType="'+(rule.includes('evenodd')?'evenOdd':'nonZero')+'" android:pathData="'+d+'" /></group>');
  }
}
if(paths.length !== 12) throw Error("Unexpected SVG structure");
const bg=svg.match(/<rect [^>]*fill="(#[0-9a-f]+)"/)[1];
save("values/logo",'<resources><color name="logo_background">'+bg+'</color></resources>');
// Center the lettering around its visual center rather than the wider SVG canvas.
function vector(file,w,h,dw,dh,background=false){
  const lines=['<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="'+dw+'dp" android:height="'+dh+'dp" android:viewportWidth="'+w+'" android:viewportHeight="'+h+'">'];
  if(background)lines.push('  <path android:fillColor="@color/logo_background" android:pathData="M0,0H'+w+'V'+h+'H0Z" />');
  lines.push('  <group android:translateX="'+(w/2-395)+'" android:translateY="'+(h/2-208.5)+'">',...paths,'  </group>','</vector>');
  save(file,lines.join('\n'));
}
vector("drawable/qfx_wordmark",760,320,152,64);
vector("drawable/qfx_foreground",1296,1296,108,108);
vector("mipmap/qfx_launcher",920,920,48,48,true);
