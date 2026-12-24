package lab;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import static lab.Geo.*;

@Mod.EventBusSubscriber(modid="geolab",value=Dist.CLIENT)
public class Panel extends Screen{
 @SubscribeEvent public static void tick(TickEvent.ClientTickEvent e){
  var r=pending;if(r!=null){pending=null;Minecraft.m_91087_().m_91152_(new Panel(r));}
 }
 final Report r;int tab,L,T,page;
 final java.util.List<java.util.List<Field.Run>> groups=new java.util.ArrayList<>();
 String[] tabs={"Сейсмо","Электро","Грави","План","Нефть","Ствол"};
 int mint=0xff56edc1,white=0xffecf5ff,dim=0xff95afc4,gold=0xffffbe58,blue=0xff69c7ff,grid=0xff1d3649,bg=0xff091521;
 int[] ink={gold,blue,mint};
 Panel(Report r){super(Component.m_237113_("GeoLab"));this.r=r;
  for(int i=0;i<6;i++)groups.add(new java.util.ArrayList<>());
  for(var a:r.runs()){
   if(a.mode()<=2){groups.get(a.mode()).add(a);groups.get(3).add(a);}
   else groups.get(4).add(a);
  }
  select(r.tab()<0?3:r.tab());
 }
 void select(int i){tab=i;page=Math.max(0,groups.get(i).size()-1);}
 GuiGraphics g;
 void box(int x,int y,int w,int h,int c){if(w>0&&h>0)g.m_280509_(L+x,T+y,L+x+w,T+y+h,c);}
 void txt(String s,int x,int y,int c){g.m_280056_(f_96547_,s,L+x,T+y,c,false);}
 public boolean m_6375_(double x,double y,int b){
  x-=L;y-=T;
  if(y>=22&&y<40&&x>=5&&x<305){select((int)(x-5)/50);return true;}
  if(y>=44&&y<63&&x>=223&&x<304&&tab!=3&&tab!=5){
   page=Math.max(0,Math.min(groups.get(tab).size()-1,page+(x<263?-1:1)));return true;
  }
  return false;
 }
 public void m_88315_(GuiGraphics gg,int mx,int my,float t){
  g=gg;L=(f_96543_-310)/2;T=(f_96544_-216)/2;mx-=L;my-=T;
  gg.m_280509_(0,0,f_96543_,f_96544_,0xad030b14);
  box(0,0,310,216,bg);box(0,0,310,2,mint);
  txt("GEO / LAB   02",8,8,mint);txt("ПОЛЕВОЙ АРХИВ",115,8,white);txt("ESC",281,8,dim);
  for(int i=0;i<6;i++){box(5+50*i,22,49,17,i==tab?0xff19514e:0xff172c3f);txt(tabs[i],9+i*50,27,i==tab?mint:white);}

  if(tab==5){
   box(160,44,144,150,0xff102435);
   int[] a=r.log();if(a.length==0){txt("ПКМ зондом по пробурённой скважине",10,80,white);return;}
   int h=Math.min(a.length-1,Math.max(0,my-44)*a.length/150);
   int first=-1;
   for(int i=0;i<a.length;i++)if(a[i]==11){first=i+1;break;}
   for(int i=0;i<150;i++){
    int k=a[i*a.length/150];box(6,44+i,150,1,k==11?0xff654820:0xff122c3c);
    if(i%25==0)box(6,44+i,150,1,0xff325264);
    if((r.flags()&1)>0)box(8,44+i,gamma[k]*7/10,1,mint);
    if((r.flags()&2)>0)box(82,44+i,resist[k]*7/10,1,gold);
   }
   box(6,44+h*150/a.length,150,1,white);
   txt("СТВОЛ   "+a.length+" м",168,52,mint);txt("X "+r.wx()+"  Z "+r.wz(),168,68,dim);
   txt("Глубина "+(h+1)+" м",168,87,white);txt(rocks[a[h]],168,102,white);
   txt("ГК   "+((r.flags()&1)>0?gamma[a[h]]:"—"),168,120,mint);
   txt("КС   "+((r.flags()&2)>0?resist[a[h]]:"—"),168,134,gold);
   txt(first<0?"Нефть не вскрыта":"Нефть с "+first+" м",168,164,gold);
   txt("Проведи мышью по разрезу  /  показания в усл. ед.",7,201,dim);return;
  }
  var group=groups.get(tab);
  if(group.isEmpty()){
   box(5,44,299,150,0xff102435);
   txt("НЕТ ЗАПИСЕЙ  /  "+tabs[tab],14,56,mint);
   String[][] guides={
    {"1   Плита и 4–16 геофонов на одной высоте","2   Равный шаг 2–8 м по X или Z, до 64 м","3   Катушка — плита, затем последний геофон","4   Сейсмомолотом ударь по плите"},
    {"1   Поставь 4–16 электродов по X или Z","2   Одна высота, шаг 2–8 м, длина до 64 м","3   Катушка — первый и последний электрод","4   Измерителем нажми на первый электрод"},
    {"1   Возьми гравиметр и подойди к точке","2   Нажми на грунт в радиусе двух метров","3   Стой на месте 3 секунды до записи","4   Повтори на следующей точке"},
    {"На плане появятся пройденные профили","и отдельные гравиметрические пункты.","Выбери вкладку метода для инструкции.","Старые сплошные сканы не используются."},
    {"Приложи к ПК результат съёмки Petroleum.","Подходит обзорная карта или отчёт залежи.","Свой отчёт — бумага по нефтяной буровой","после измерений зондами ГК и КС."}};
   for(int i=0;i<4;i++)txt(guides[tab][i],14,83+i*21,white);
   txt("Передача данных  /  ПКМ прибором по компьютеру",7,201,dim);return;
  }
  if(tab==3){plan(mx,my,group,null);return;}
  var a=group.get(page);
  txt((tab==4?"ОТЧЁТ  IP":"ЗАПИСЬ")+"   "+(page+1)+" / "+group.size(),7,49,mint);
  box(224,44,39,16,grid);box(265,44,39,16,grid);txt("<",240,48,white);txt(">",281,48,white);
  if(tab==2||a.mode()==3){plan(mx,my,tab==2?group:groups.get(3),a);return;}
  if(tab==4){
   box(6,65,298,128,0xff102435);txt("IMMERSIVE PETROLEUM",15,75,gold);
   txt("X "+a.x()+"    Z "+a.z(),15,93,white);
   txt(new String[]{"Флюид","Сырая нефть","Вода","Лава"}[a.data()[0]],15,113,mint);
   txt("Запас при съёмке   "+a.data()[1]+" вёдер",15,134,white);
   txt("Ожидаемый приток   "+a.data()[2]+" mB/t",15,153,white);
   txt("Для обновления передай новый отчёт",7,201,dim);return;
  }
  txt("X "+a.x()+"  Z "+a.z(),112,49,dim);
  if(tab==0)seismic(mx,my,a);else electric(mx,my,a);
 }
 void seismic(int mx,int my,Field.Run a){
  int n=a.count(),w=267;int[] d=a.data();
  int k=Math.max(0,Math.min(n-1,(mx-32)*n/w));
  box(32,65,w,115,0xff0d2232);box(32+k*w/n,65,w/n,115,0xff153648);
  for(int i=0;i<5;i++){int h=65+i*24;box(32,h,w,1,grid);txt(""+(i*40),7,h,dim);}
  for(int i=0;i<n;i++){
   int c=32+(2*i+1)*w/(2*n);box(c,65,1,115,grid);
   int prev=0;
   var pose=g.m_280168_();pose.m_85836_();pose.m_85841_(.5f,.5f,1);
   for(int j=0;j<230;j++){
    double kf=j*95.0/229;int h=(int)kf;double frac=kf-h;
    int base=i*100+4;
    double amp=d[base+h]*(1-frac)+d[base+Math.min(95,h+1)]*frac;
    int u=(int)Math.round(Math.tanh(amp/36.0)*(w/n-2));
    int x=(L+c)*2,y=(T+65)*2+j;
    if(u>0)g.m_280509_(x,y,x+u,y+1,0xff24756e);
    g.m_280509_(x+Math.min(prev,u),y,x+Math.max(prev,u)+2,y+1,i==k?gold:mint);
    prev=u;
   }
   pose.m_85849_();
  }
    int j=Math.min(95,Math.max(0,(my-65)*95/114));
  box(32,65+j*115/96,w,1,0x99b3def0);
  txt("Канал "+(k+1)+"   X "+d[k*100]+"   Z "+d[k*100+1]+"   "+(j*2)+" мс    A "+d[k*100+4+j],8,185,white);
  txt("Время вниз  /  2 мс на отсчёт  /  "+n+" трасс",8,201,dim);
 }
 void electric(int mx,int my,Field.Run a){
  var d=a.data();int n=a.count();int step=d[3],length=Math.abs(a.x()-a.ex())+Math.abs(a.z()-a.ez());
  int levels=d[d.length-1]/step,sel=0,best=Integer.MAX_VALUE;
  box(29,66,270,111,0xff102435);
  for(int i=0;i<levels;i++){int yy=66+(2*i+1)*111/(levels*2);txt(""+((i+1)*step),7,yy-4,dim);box(29,yy,270,1,grid);}
  int lo=Integer.MAX_VALUE,hi=0;
  for(int j=2;j<d.length;j+=4){lo=Math.min(lo,d[j]);hi=Math.max(hi,d[j]);}
  int[] gradient={0xff3880cf,0xff419ede,0xff51c6dc,0xff54d9ba,0xffbfdb85,0xfffbd56a,0xffffa854,0xffed754e};
  int cx=0,cy=0;
  for(int k=0;k<n;k++){
   int i=k*4;
   int x=29+270*(Math.abs(d[i]-a.x())+Math.abs(d[i+1]-a.z()))/length;
   int y=66+(2*d[i+3]/step-1)*111/(2*levels);
   int dist=(mx-x)*(mx-x)+(my-y)*(my-y);
   if(dist<best){sel=i;best=dist;cx=x;cy=y;}
   int w= Math.min(24,125*step/length),h=Math.min(13,50/levels);
   box(x-w,y-h,w*2,h*2,gradient[hi==lo?3:(d[i+2]-lo)*7/(hi-lo)]);
  }
  box(cx-3,cy-3,7,7,white);box(cx-1,cy-1,3,3,bg);
  txt("X "+d[sel]+"  Z "+d[sel+1]+"   a "+d[sel+3]+" м    КС "+String.format(java.util.Locale.ROOT,"%.2f",d[sel+2]/100.0),7,184,white);
  txt("Веннер   "+n+" зам.    "+(lo/100.0),7,201,dim);
  for(int i=0;i<8;i++)box(146+i*11,202,11,6,gradient[i]);txt(""+(hi/100.0),242,201,dim);
 }
 void plan(int mx,int my,java.util.List<Field.Run> runs,Field.Run focus){
  boolean ip=tab==4;
  int minX=Integer.MAX_VALUE,maxX=Integer.MIN_VALUE,minZ=minX,maxZ=maxX;
  for(var f:runs){
   minX=Math.min(minX,Math.min(f.x(),f.ex()));maxX=Math.max(maxX,Math.max(f.x(),f.ex()));
   minZ=Math.min(minZ,Math.min(f.z(),f.ez()));maxZ=Math.max(maxZ,Math.max(f.z(),f.ez()));
  }
  int span=ip?64:Math.max(8,Math.max(maxX-minX,maxZ-minZ)+2);
  int x0=ip?focus.x()-32:minX-(span-(maxX-minX))/2,z0=ip?focus.z()-32:minZ-(span-(maxZ-minZ))/2;
  int top=tab==3?48:65;
  box(5,top,151,130,0xff102435);
  if(ip){
   for(int i=0;i<4225;i++){
    int v=focus.data()[i];box(15+2*(i%65),top+2*(i/65),2,2,0xff000000|((12+v*2/3)<<16)|((28+v/2)<<8)|(45+v/8));
   }
  }else for(int j=0;j<=8;j++){box(16+16*j,top,1,130,grid);box(16,top+16*j,130,1,grid);}
  int best=Integer.MAX_VALUE,jj=-1;
  Field.Run near=null;
  for(var f:runs){
   int[] d=f.data();
   if(f.mode()!=2){
    int left=(Math.min(f.x(),f.ex())-x0)*128/span,right=(Math.max(f.x(),f.ex())-x0)*128/span;
    int up=(Math.min(f.z(),f.ez())-z0)*128/span,down=(Math.max(f.z(),f.ez())-z0)*128/span;
    if(left>=0&&right<=128&&up>=0&&down<=128)box(16+left,top+up,1+right-left,1+down-up,ink[f.mode()]);
   }
   for(int i=0;i<d.length;i+=f.width()){
    int u=d[i]-x0,v=d[i+1]-z0;if(u<0||u>span||v<0||v>span)continue;
    int x=16+u*128/span,y=top+v*128/span;
    int c=tab==2?(d[i+2]<-500?blue:d[i+2]<0?mint:gold):ink[f.mode()];
    int dist=(mx-x)*(mx-x)+(my-y)*(my-y);
    if(dist<=best){best=dist;near=f;jj=i;}
    box(x-2,y-2,5,5,bg);box(x-1,y-1,3,3,c);
   }
  }
  if(focus!=null&&tab==2&&!(mx>=15&&mx<146&&my>=top&&my<=top+130)){near=focus;jj=0;}
  txt("СЕВЕР  ^   "+(span+1)+" м",165,top+4,mint);
  if(ip){
   int ix=Math.min(64,Math.max(0,(mx-15)/2)),iz=Math.min(64,Math.max(0,(my-top)/2));
   if(mx>=15&&mx<145&&my>=top&&my<top+130){box(15,top+iz*2,130,1,0x96ffffff);box(15+ix*2,top,1,130,0x96ffffff);}
   txt("Обзор Petroleum",165,top+24,gold);txt("X "+(x0+ix)+"  Z "+(z0+iz),165,top+42,white);
   txt("Сигнал "+focus.data()[iz*65+ix]+" / 255",165,top+57,white);
   txt("Точки GeoLab поверх",165,top+87,dim);txt("штатного скана",165,top+101,dim);
  }else if(near!=null){
   int[] d=near.data();int x=16+(d[jj]-x0)*128/span,y=top+(d[jj+1]-z0)*128/span;
   box(x-3,y-3,7,7,white);box(x-2,y-2,5,5,ink[near.mode()]);
   txt(tabs[near.mode()],165,top+23,ink[near.mode()]);
   txt("X "+d[jj]+"  Z "+d[jj+1],165,top+40,white);
   txt(switch(near.mode()){case 0->"Пик "+d[jj+2]+" / "+d[jj+3]+" мс";case 1->"КС "+(d[jj+2]/100.0);default->"Δg  "+d[jj+2]+" усл. ед.";},165,top+57,white);
   if(tab==3){txt("Сейсмокоса",165,top+80,gold);txt("Электропрофиль",165,top+94,blue);txt("Гравиметрия",165,top+108,mint);}
   else {txt("Высота Y "+near.y(),165,top+81,dim);txt("Пунктов "+runs.size(),165,top+100,mint);}
  }
  txt(ip?"Яркость — сигнал IP, тип флюида не определён":tab==3?"План фактических измерений  /  наведи на точку":"Наведи на пункт или листай записи стрелками",7,201,dim);
 }
}
