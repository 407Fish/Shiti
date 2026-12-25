package cn.potatofish.shiti;
import java.util.Arrays;
final class Lines {
 // Ignore solid vertical margins and separators before projecting rows.
 static boolean[] project(int[] px,int w,int h,boolean dark,boolean retry){
  int[] columns=new int[w];boolean[] rows=new boolean[h];
  int threshold=retry?135:180;
  for(int i=0;i<w*h;i++){
   int v=dark?255-px[i]:px[i];
   px[i]=v<threshold?1:0;
   if(px[i]!=0)columns[i%w]++;
  }
  for(int y=0;y<h;y++){
   int ink=0;
   for(int x=0;x<w;x++){
    int i=y*w+x;
    if(columns[x]*10>h*8 || (retry&&(x<w/60||x>=w-w/60)))px[i]=0;
    ink+=px[i];
   }
   if(retry&&ink>w*.85)Arrays.fill(px,y*w,(y+1)*w,0);
   else rows[y]=ink>=(retry?Math.max(2,w/180):1);
  }
  return rows;
 }
}
