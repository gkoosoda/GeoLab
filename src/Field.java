package lab;

import flaxbeard.immersivepetroleum.common.IPContent;
import flaxbeard.immersivepetroleum.common.util.survey.*;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.phys.shapes.*;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.registries.*;
import java.util.*;
import static lab.Geo.*;

final class Field {
 static class Meter extends Item {
  final String id;
  Meter(String id){super(new Item.Properties().m_41487_(1));this.id=id;}
  @Override public void m_7373_(ItemStack stack,net.minecraft.world.level.Level l,List<Component> tips,TooltipFlag flags){
   String help=switch(id){
    case "seismic"->"ПКМ по плите подключённой косы";
    case "electric"->"ПКМ по начальному электроду";
    case "gravity"->"ПКМ по грунту. Не двигайся 3 с";
    case "pump"->"ПКМ по буровой над вскрытой нефтью";
    default->"ПКМ по пробурённой скважине";
   };
   tips.add(Component.m_237113_("§7"+help));
   if(!List.of("seismic","electric","gravity").contains(id))return;
   var tag=stack.m_41783_();int count=tag==null?0:read(tag,MEMORY).size();
   tips.add(Component.m_237113_(count==0?"§8Нет полевых записей":"§bЗаписей "+count+" • ПКМ по ПК для передачи"));
  }
 }
 static class Unit extends Block {
  final VoxelShape shape;
  Unit(double width,double height,double depth){
   super(BlockBehaviour.Properties.m_284310_().m_60978_(0.4f).m_60955_().m_60910_());
   shape=Block.m_49796_(8-width/2,0,8-depth/2,8+width/2,height,8+depth/2);
  }
  public VoxelShape m_5940_(BlockState s,BlockGetter w,BlockPos p,CollisionContext c){return shape;}
 }
 static RegistryObject<Block> unit(String id,int w,int h,int d,boolean item){
  RegistryObject<Block> b=B.register(id,()->new Unit(w,h,d));
  if(item)I.register(id,()->new BlockItem(b.get(),new Item.Properties()));
  return b;
 }
 static final RegistryObject<Block> plate=unit("plate",14,5,14,true),phone=unit("geophone",9,12,9,true),
     rod=unit("electrode",7,16,7,true),mark=unit("benchmark",9,4,9,false),
     sx=unit("seis_x",16,3,4,false),sz=unit("seis_z",4,3,16,false),
     ex=unit("elec_x",16,3,4,false),ez=unit("elec_z",4,3,16,false);
 static final RegistryObject<Item> reel=I.register("reel",()->new Item(new Item.Properties().m_41487_(1)));
 static void register(){MinecraftForge.EVENT_BUS.addListener(Field::tick);}
 static boolean node(Block b){return b==plate.get()||b==phone.get()||b==rod.get()||b==mark.get();}
 static boolean wire(Block b){return b==sx.get()||b==sz.get()||b==ex.get()||b==ez.get();}
 static int x(BlockPos p){return p.m_123341_();}
 static int y(BlockPos p){return p.m_123342_();}
 static int z(BlockPos p){return p.m_123343_();}
 static int[] xyz(BlockPos p){return new int[]{x(p),y(p),z(p)};}
 static BlockPos pos(int[] a){return new BlockPos(a[0],a[1],a[2]);}
 static String at(BlockPos o){return "X "+x(o)+"  Z "+z(o);}
 static String archive(BlockPos o){return "gl2.archive."+key(o);}
 static class Invalid extends RuntimeException{Invalid(String s){super(s);}}
 static void check(boolean ok,String why){if(!ok)throw new Invalid(why);}
 static void kit(Player p){
  var d=p.getPersistentData();if(d.m_128471_("gl2.kit"))return;
  int free=0;for(int i=0;i<36;i++)if(p.m_150109_().m_8020_(i).m_41619_())free++;
  if(free<4){tell(p,"Полевой набор доступен в разделе инструментов. Освободи 4 ячейки и перезайди для выдачи.");return;}
  for(var s:List.of(new ItemStack(plate.get(),8),new ItemStack(phone.get(),48),new ItemStack(rod.get(),48),new ItemStack(reel.get()))){
   if(!p.m_36356_(s)){tell(p,"Освободи 4 ячейки для полевого набора и перезайди.");return;}
  }
  d.m_128379_("gl2.kit",true);
  tell(p,"Полевой набор в инвентаре. Линия по X или Z, шаг 2–8 м. Катушкой выбери оба конца.");
  tell(p,"Сейсмика — плита и 4+ приёмника. Электрика — 4+ электрода. ПКМ пустой рукой по ПК — справка.");
 }
 static Block block(ServerLevel l,BlockPos q){return l.m_8055_(q).m_60734_();}
 static boolean supported(ServerLevel l,BlockPos q){
  var s=q.m_7495_();return l.m_8055_(s).m_60783_(l,s,Direction.UP);
 }
 record Line(BlockPos start,BlockPos end,int mode,int dx,int dz,int step,int length,List<BlockPos> nodes){
  BlockPos along(int i){return start.m_7918_(dx*i,0,dz*i);}
 }
 // Validate the whole span before changing any blocks. Each shot rechecks every connector.
 static Line line(ServerLevel l,BlockPos a,BlockPos b,boolean lay){
  int dx=x(b)-x(a),dz=z(b)-z(a),n=Math.abs(dx)+Math.abs(dz);
  check(y(a)==y(b)&&(dx==0||dz==0)&&n>=2&&n<=64,"Одна высота, по X или Z, длина 2–64 м.");
  int mode=block(l,a)==plate.get()?0:1;
  check(mode==0||block(l,a)==rod.get(),"Начни от ударной плиты или крайнего электрода.");
  var sensor=mode==0?phone.get():rod.get();
  var cable=(mode==0?(dx==0?sz:sx):(dx==0?ez:ex)).get();
  dx=Integer.signum(dx);dz=Integer.signum(dz);
  List<BlockPos> nodes=new ArrayList<>(),empty=new ArrayList<>();
  int step=0;
  for(int i=0;i<=n;i++){
   var q=a.m_7918_(dx*i,0,dz*i);check(l.m_46805_(q),"Подойди ближе к линии.");
   var v=block(l,q);check(supported(l,q),"Нет опоры под линией • "+at(q));
   if(i==0||v==sensor){
    if(i>0&&step==0){step=i;check(i>=2&&i<=8,"Шаг между приборами от 2 до 8 м.");}
    check(i==nodes.size()*step,"Неравный шаг • "+at(q));
    nodes.add(q);
   }else{
    check(i<n,"Нет конечного датчика • "+at(q));
    if(v==cable)continue;
    if(!lay)throw new Invalid("Обрыв • "+at(q)+" • Соедини концы заново.");
    check(l.m_8055_(q).m_60795_(),"Освободи место под кабель • "+at(q));empty.add(q);
   }
  }
  check(nodes.size()>=(mode==0?5:4)&&nodes.size()<=(mode==0?17:16),
   mode==0?"Нужны плита и 4–16 геофонов.":"Нужны 4–16 электродов.");
  for(var q:empty)check(l.m_46597_(q,cable.m_49966_()),"Не удалось уложить кабель.");
  return new Line(a,b,mode,dx,dz,step,n,nodes);
 }
 static void connect(ServerLevel l,Player p,BlockPos q,ItemStack spool){
  var d=spool.m_41784_();int[] a=d.m_128465_("start");
  if(p.m_6144_()){d.m_128473_("start");tell(p,"Выбор начала сброшен.");return;}
  if(a.length!=3){
   check(block(l,q)==plate.get()||block(l,q)==rod.get(),"Начни с плиты или первого электрода.");
   d.m_128385_("start",xyz(q));tell(p,"Начало "+at(q)+" • ПКМ по последнему датчику.");return;
  }
  var start=pos(a);var line=line(l,start,q,true);
  p.getPersistentData().m_128385_("gl2.link."+key(start),xyz(q));
  d.m_128473_("start");
  tell(p,"Подключено "+line.length+" м. "+(line.mode==0?"Ударь по плите сейсмомолотом.":"Подключи измеритель к первому электроду."));
 }
 static final String MEMORY="geolab.field.v2";
 // Packet layout: header length/method/start XYZ/end XZ, then fixed-size traces or stations.
 record Run(int mode,int x,int y,int z,int ex,int ez,int[] data){
  int width(){return mode==0?100:4;}
  int count(){return data.length/width();}
  int[] encode(){
   int[] a=new int[data.length+7];a[0]=a.length;a[1]=mode;a[2]=x;a[3]=y;a[4]=z;a[5]=ex;a[6]=ez;
   System.arraycopy(data,0,a,7,data.length);return a;
  }
 }
 static List<Run> read(CompoundTag d,String id){
  var a=d.m_128465_(id);List<Run> list=new ArrayList<>();
  for(int i=0;i+7<=a.length;){
   int n=a[i],m=a[i+1];if(n<=7||n>a.length-i||m<0||m>5)break;
   if((m==0&&(n-7)%100==0)||(m>=1&&m<=2&&(n-7)%4==0)||(m==3&&n==4232)||(m==4&&n==11))
    list.add(new Run(m,a[i+2],a[i+3],a[i+4],a[i+5],a[i+6],Arrays.copyOfRange(a,i+7,i+n)));
   i+=n;
  }
  return list;
 }
 static void append(CompoundTag d,String id,Run run){
  int[] a=d.m_128465_(id),b=run.encode();
  check(a.length+b.length<=(id.equals(MEMORY)?12000:240000),id.equals(MEMORY)?"Память заполнена. Передай записи на ПК.":"Архив заполнен. Поставь второй ПК.");
  int[] c=Arrays.copyOf(a,a.length+b.length);System.arraycopy(b,0,c,a.length,b.length);d.m_128385_(id,c);
 }
 static void upload(Player p,BlockPos o,ItemStack s,int m){
  var d=s.m_41784_();var list=read(d,MEMORY);var dest=p.getPersistentData();
  check(!list.isEmpty(),"Память прибора пуста. Сначала выполни измерения на участке.");
  check(dest.m_128465_(archive(o)).length+d.m_128465_(MEMORY).length<=240000,"Архив заполнен. Поставь второй ПК.");
  for(var r:list)append(dest,archive(o),r);
  d.m_128473_(MEMORY);tell(p,"Передано записей на ПК — "+list.size());show(p,o,m);
 }
 static boolean paper(ItemStack s){return "minecraft:paper".equals(String.valueOf(ForgeRegistries.ITEMS.getKey(s.m_41720_())));}
 static void exportIP(ServerLevel l,Player p,BlockPos q){
  var d=p.getPersistentData();var pool=reservoir(l,q);
  check(pool!=null&&d.m_128451_("wx")==x(q)&&d.m_128451_("wy")==y(q)&&d.m_128451_("wz")==z(q)
   &&d.m_128451_("geoFlags")==3&&Arrays.stream(d.m_128465_("geoLog")).anyMatch(k->k==11),"Нужны вскрытая нефть и оба каротажа этой скважины.");
  check(p.m_150109_().m_36062_()>=0,"Освободи ячейку.");
  var result=new ItemStack(IPContent.Items.SURVEYRESULT.get());
  new IslandInfo(l,q,pool).writeToStack(result);
  check(p.m_36356_(result),"Нет места.");tell(p,"Отчёт Petroleum готов. Передай его на компьютер.");
 }
 static void importIP(Player p,BlockPos o,ItemStack s){
  var info=ISurveyInfo.from(s);Run r;
  if(info instanceof SurveyScan a && a.getData().length==4225){
   int[] raw=new int[4225];for(int i=0;i<raw.length;i++)raw[i]=a.getData()[4224-i]&255;
   r=new Run(3,a.getX(),0,a.getZ(),0,0,raw);
  }else if(info instanceof IslandInfo a){
   var id=String.valueOf(ForgeRegistries.FLUIDS.getKey(a.getFluid()));
   int type=switch(id){case "immersivepetroleum:crudeoil"->1;case "minecraft:water"->2;case "minecraft:lava"->3;default->0;};
   r=new Run(4,a.getX(),0,a.getZ(),0,0,new int[]{type,(int)Math.min(Integer.MAX_VALUE,a.getAmount()/1000),a.getExpected(),a.getStatus()});
  }else throw new Invalid("Повреждённый отчёт Petroleum.");
  append(p.getPersistentData(),archive(o),r);show(p,o,4);
 }
 static void interact(ServerLevel l,Player p,BlockPos q,ItemStack stack,int m){
  String id=String.valueOf(ForgeRegistries.ITEMS.getKey(stack.m_41720_()));
  if(id.equals("immersiveengineering:voltmeter")||id.equals("immersiveengineering:wirecutter")){
   int[] end=p.getPersistentData().m_128465_("gl2.link."+key(q));
   check(end.length==3,"Начни с первого узла профиля.");
   var a=line(l,q,pos(end),false);
   if(id.endsWith(":wirecutter")){
    check(p.m_6144_(),"Shift + ПКМ кусачками для демонтажа линии.");
    for(int i=1;i<a.length;i++){var u=a.along(i);if(wire(block(l,u)))l.m_7471_(u,false);}
    p.getPersistentData().m_128473_("gl2.link."+key(q));tell(p,"Кабель снят. Приборы остались на местах.");
   }else tell(p,"Цепь замкнута • "+a.length+" м • шаг "+a.step+" м • узлов "+a.nodes.size());
   return;
  }
  if(stack.m_41720_()==reel.get()||id.equals("immersiveengineering:wirecoil_copper_ins")){connect(l,p,q,stack);return;}
  if(m==2){startGravity(l,p,q,stack);return;}
  if(m==0||m==1){
   int[] end=p.getPersistentData().m_128465_("gl2.link."+key(q));
   check(end.length==3,"Сначала катушкой подключи линию. Измеряй с первого узла.");
   var a=line(l,q,pos(end),false);check(a.mode==m,"Выбери прибор для этой линии.");
   var r=Physics.record(l,a);
   append(stack.m_41784_(),MEMORY,r);
   l.m_46796_(m==0?2001:1000,q,Block.m_49956_(l.m_8055_(q)));
   tell(p,(m==0?"Сейсмотрасс — ":"Измерений КС — ")+r.count()+". Записано в прибор. ПКМ по ПК для передачи.");return;
  }
  if(stack.m_41619_())tell(p,"Катушка — соединить концы. Молот — по плите. Измеритель — по первому электроду.");
 }
 record Reading(Player p,ServerLevel l,BlockPos o,ItemStack s,double x,double y,double z,long start){}
 static Reading reading;
 static void startGravity(ServerLevel l,Player p,BlockPos q,ItemStack s){
  var o=block(l,q)==mark.get()?q:q.m_7918_(0,1,0);
  check(supported(l,o)&&(block(l,o)==mark.get()||l.m_8055_(o).m_60795_()),"Выбери открытый участок твёрдого грунта.");
  check(near(p,o),"Подойди к точке ближе чем на 2 м.");
  check(reading==null,"Идёт измерение.");
  reading=new Reading(p,l,o,s,p.m_20185_(),p.m_20186_(),p.m_20189_(),l.m_46467_());
  tell(p,"Не двигайся 3 секунды. "+at(o));
 }
 static boolean near(Player p,BlockPos q){return Math.hypot(p.m_20185_()-x(q)-.5,p.m_20189_()-z(q)-.5)<2&&Math.abs(p.m_20186_()-y(q))<1.6;}
 static void tick(TickEvent.PlayerTickEvent e){
  if(e.phase!=TickEvent.Phase.END||e.player.m_9236_().m_5776_()||reading==null)return;
  if(reading.p!=e.player){reading=null;return;}
  update(reading);
 }
 static void update(Reading a){
  var p=a.p;var l=a.l;var q=a.o;long t=l.m_46467_()-a.start;
  if(p.m_9236_()!=l||p.m_21205_()!=a.s||Math.hypot(p.m_20185_()-a.x,p.m_20189_()-a.z)>.14||Math.abs(p.m_20186_()-a.y)>.15||!supported(l,q)){
   reading=null;tell(p,"Замер отменён. Стой на месте с гравиметром в руке.");return;
  }
  if(t<60){if(t%5==0)p.m_5661_(Component.m_237113_("§bГравиметр  §f"+(t*100/60)+" %"),true);return;}
  reading=null;
  try{
   var result=Physics.gravity(l,q);
   append(a.s.m_41784_(),MEMORY,result);
   if(l.m_8055_(q).m_60795_())l.m_46597_(q,mark.get().m_49966_());
   tell(p,at(q)+" • Δg "+result.data[2]+" усл. ед. • точек в приборе "+read(a.s.m_41784_(),MEMORY).size());
  }catch(Invalid err){tell(p,err.getMessage());}
 }
}

