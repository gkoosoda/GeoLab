package lab;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import blusunrize.immersiveengineering.api.excavator.ExcavatorHandler;
import static lab.Field.*;
import static lab.Geo.*;
import java.util.*;

final class Physics {
 // Each shot uses a local subsurface model. No columns are read when opening a PC.
 record Layer(double rho,double speed,double ohms){}
 static Layer[] column(ServerLevel l,BlockPos surface){
  int n=Math.max(0,Math.min(160,y(surface)-l.m_141937_()));
  Layer[] layers=new Layer[n];
  int top=oil(l,surface);
  boolean vein=ExcavatorHandler.getMineralWorldInfo(l,surface).getAllVeins().stream().anyMatch(pair->!pair.getFirst().isDepleted());
  for(int h=1;h<=n;h++){
   var b=block(l,surface.m_7918_(0,-h,0));
   String id=name(b);int k=kind(id),level=y(surface)-h;
   if(level<=top&&level>top-5&&k==1)k=11;
   double rho=density[k],r=resist[k],v=k==0?.34:k==2?1.5:k==11?1.8:4.2;
   if(k==1){
    switch(id){
     case "dirt","grass_block","sand","gravel","clay","mud"->{rho=18;r=16;v=1.4;}
     case "deepslate","tuff"->{rho=29;r=58;v=5.7;}
     case "granite","andesite","diorite"->{rho=27;r=52;v=5.1;}
    }
    if(vein&&level>=-20&&level<-12){rho+=4;r*=.75;}
   }
   layers[h-1]=new Layer(rho,v,r);
  }
  return layers;
 }
 static void pulse(double[] wave,double center,double amplitude){
  for(int i=Math.max(0,(int)center-5);i<Math.min(96,(int)center+6);i++){
   double u=(i-center)*.74;
   wave[i]+=amplitude*(1-2*u*u)*Math.exp(-u*u);
  }
 }
 static void trace(Layer[] layers,int offset,int[] dst,int at){
  double[] wave=new double[96];
  pulse(wave,offset/4.0,24.0/(1+offset/25.0));
  double time=0,prev=0,peak=0;
  for(int i=0;i<layers.length;i++){
   Layer b=layers[i];double impedance=b.rho*b.speed;
   if(i>0&&prev+impedance>0){
    double coeff=(impedance-prev)/(impedance+prev);
    double travel=Math.hypot(time,offset/3.2);
    double strength=coeff*100/(1+.007*i+.01*offset);
    pulse(wave,travel/2,strength);
   }
   time+=2/b.speed;prev=impedance;
  }
  for(int i=0;i<96;i++){
   dst[at+4+i]=(int)Math.round(wave[i]);
   if(Math.abs(wave[i])>peak){peak=Math.abs(wave[i]);dst[at+2]=(int)Math.round(peak);dst[at+3]=2*i;}
  }
 }
 static Run record(ServerLevel l,Line line){
  var a=line.start();var b=line.end();var pts=line.nodes();
  if(line.mode()==0){
   int[] raw=new int[(pts.size()-1)*100];
   for(int i=1;i<pts.size();i++){
    var p=pts.get(i);int j=(i-1)*100,off=i*line.step();
    raw[j]=x(p);raw[j+1]=z(p);
    trace(column(l,line.along(off/2)),off,raw,j);
   }
   return new Run(0,x(a),y(a),z(a),x(b),z(b),raw);
  }
  // Sliding Wenner arrays. Larger spacings shift the sensitivity kernel deeper.
  ArrayList<Integer> values=new ArrayList<>();
  Map<Integer,Layer[]> columns=new HashMap<>();
  for(int k=1;3*k<pts.size();k++)for(int i=0;i+3*k<pts.size();i++){
   int spacing=k*line.step(),mid=i*line.step()+3*spacing/2;
   double sum=0,weight=0;
   for(int j=-1;j<=1;j++){
    int u=mid+j*spacing/2;
    var c=columns.computeIfAbsent(u,index->column(l,line.along(index)));
    for(int h=0;h<c.length;h++){
     double t=(h+.5)/(spacing*2.5),w=t*Math.exp(-t)*(j==0?2:1);
     sum+=w*Math.log(c[h].ohms);weight+=w;
    }
   }
   var center=line.along(mid);
   Collections.addAll(values,x(center),z(center),(int)Math.round(100*Math.exp(sum/Math.max(.001,weight))),spacing);
  }
  return new Run(1,x(a),y(a),z(a),x(b),z(b),values.stream().mapToInt(v->v).toArray());
 }
 static Run gravity(ServerLevel l,BlockPos q){
  double g=0;
  for(int i=-3;i<=3;i++)for(int j=-3;j<=3;j++){
   var p=q.m_7918_(i,0,j);check(l.m_46805_(p),"Участок ещё не загружен.");
   Layer[] layers=column(l,p);
   for(int h=0;h<layers.length;h++){
    double depth=h+1.5;
    g+=(layers[h].rho-26)*depth/Math.pow(i*i+j*j+depth*depth,1.5);
   }
  }
  return new Run(2,x(q),y(q),z(q),x(q),z(q),new int[]{x(q),z(q),(int)Math.round(g*10),0});
 }
}
