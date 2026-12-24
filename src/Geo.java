package lab;
import flaxbeard.immersivepetroleum.api.reservoir.*;
import flaxbeard.immersivepetroleum.common.items.SurveyResultItem;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.entity.player.Player;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.*;
import java.util.*;

@Mod("geolab")
public class Geo {
 static final DeferredRegister<Block> B=DeferredRegister.create(ForgeRegistries.BLOCKS,"geolab");
 static final DeferredRegister<Item> I=DeferredRegister.create(ForgeRegistries.ITEMS,"geolab");
 static RegistryObject<Block> machine(String n){
  var b=B.register(n,()->new Block(BlockBehaviour.Properties.m_284310_().m_60978_(2f).m_60955_()));
  I.register(n,()->new BlockItem(b.get(),new Item.Properties()));return b;
 }
 static final RegistryObject<Block> rig=machine("rig"),pc=machine("terminal"),pipe=machine("pipe");
 static final String[] ids={"seismic","electric","gravity","gamma","resistivity","pump"};
 static final List<RegistryObject<Item>> tools=new ArrayList<>();
 public Geo(){
  Field.register();
  for(String n:ids)tools.add(I.register(n,()->new Field.Meter(n)));
  var bus=FMLJavaModLoadingContext.get().getModEventBus();B.register(bus);I.register(bus);
  bus.addListener((net.minecraftforge.event.BuildCreativeModeTabContentsEvent e)->{
   if("tools_and_utilities".equals(e.getTabKey().m_135782_().m_135815_()))
    for(var entry:I.getEntries())e.accept(entry);
  });
  MinecraftForge.EVENT_BUS.register(this);
 }
 static void tell(Player p,String s){p.m_213846_(Component.m_237113_("§bGeoLab §7› §f"+s));}
 @SubscribeEvent public void login(PlayerEvent.PlayerLoggedInEvent e){
  var p=e.getEntity();
  if(!p.m_7500_())return;
  if(!p.getPersistentData().m_128471_("geoKit")){
   p.m_36356_(new ItemStack(pc.get(),8));p.m_36356_(new ItemStack(rig.get(),16));
   for(int i=0;i<6;i++)p.m_36356_(new ItemStack(tools.get(i).get()));
   p.getPersistentData().m_128379_("geoKit",true);
  }
  Field.kit(p);
 }
 static final String[] rocks={"Пустота","Порода","Вода","Уголь","Железо","Медь","Золото","Алмаз","Редстоун","Лазурит","Изумруд","Нефть","Лава","Прочая руда"};
 static final int[] density={0,26,10,14,48,41,53,35,36,27,28,9,25,38};
 static final int[] resist={85,40,2,68,7,5,8,80,13,29,63,97,12,19};
 static final int[] gamma={0,18,3,12,27,19,34,8,92,43,15,6,24,41};
 static int kind(String n){
  if(n.endsWith("air"))return 0;
  if(n.equals("water"))return 2;if(n.equals("lava"))return 12;
  if(!n.endsWith("_ore"))return 1;
  return switch(n.replace("deepslate_","")){
   case "coal_ore"->3;case "iron_ore"->4;case "copper_ore"->5;case "gold_ore"->6;
   case "diamond_ore"->7;case "redstone_ore"->8;case "lapis_ore"->9;case "emerald_ore"->10;default->13;};
 }
 static String name(Block b){return ForgeRegistries.BLOCKS.getKey(b).m_135815_();}
 static ReservoirIsland reservoir(ServerLevel l,BlockPos o){
  var r=ReservoirHandler.getIsland(l,o);
  return r!=null && !r.isEmpty() && "immersivepetroleum:crudeoil".equals(r.getType().fluidLocation.toString())?r:null;
 }
 // IP models a footprint. GeoLab assigns a synthetic vertical interval for logging.
 static int oil(ServerLevel l,BlockPos o){return reservoir(l,o)==null?-999:0;}
 static String key(BlockPos o){return "geo."+o.m_123341_()+"."+o.m_123342_()+"."+o.m_123343_()+".";}
 static volatile Report pending;
 record Report(List<Field.Run> runs,int[] log,int flags,int wx,int wz,int wy,int tab){}
 static void show(Player p,BlockPos o,int tab){
  var d=p.getPersistentData();
  pending=new Report(Field.read(d,Field.archive(o)),d.m_128465_("geoLog"),d.m_128451_("geoFlags"),d.m_128451_("wx"),d.m_128451_("wz"),d.m_128451_("wy"),tab);
 }
 static void well(ServerLevel l,Player p,BlockPos o,int m){
  var d=p.getPersistentData();String id=key(o);
  int[] a=d.m_128465_(id);int x=o.m_123341_(),y=o.m_123342_(),z=o.m_123343_(),top=oil(l,o);
  if(m<0){
   int old=a.length;
   for(int j=0;j<16 && a.length<256;j++){
    var q=o.m_7918_(0,-a.length-1,0);var st=l.m_8055_(q);String n=name(st.m_60734_());
    if(q.m_123342_()<l.m_141937_()||st.m_155947_()||st.m_60792_(l,q)<0||!(st.m_60795_()||kind(n)!=1||n.endsWith("_leaves")||n.endsWith("_log")||n.endsWith("_ore")||Set.of("grass","fern","tall_grass","seagrass","tall_seagrass","kelp","kelp_plant","lily_pad","moss_carpet","mossy_cobblestone","dandelion","poppy","copper_ore","deepslate_copper_ore","stone","deepslate","dirt","grass_block","gravel","sand","sandstone","tuff","clay","andesite","diorite","granite","calcite","mud","coarse_dirt","dripstone_block","moss_block","snow","snow_block","podzol","terracotta","red_sand","rooted_dirt").contains(n))){
     tell(p,"Остановка на "+n);break;
    }
    if(!l.m_46597_(q,pipe.get().m_49966_()))break;
    a=Arrays.copyOf(a,a.length+1);int k=kind(n);
    a[a.length-1]=k==1&&y-a.length<=top&&y-a.length>top-5?11:k;
   }
   d.m_128385_(id,a);tell(p,"Ствол "+a.length+" м (+"+(a.length-old)+"). ПКМ зондом — каротаж.");return;
  }
  if(a.length==0){tell(p,"Сначала пробури ствол пустой рукой.");return;}
  if(m==5){
   if(Arrays.stream(a).noneMatch(k->k==11)){tell(p,"Нефтяной пласт не вскрыт.");return;}
   var pool=reservoir(l,o);
   if(pool==null||pool.extract(1000,FluidAction.SIMULATE)<1000){tell(p,"Нет доступной нефти.");return;}
   if(p.m_150109_().m_36062_()<0){tell(p,"Освободи ячейку.");return;}
   if(p.m_36356_(new ItemStack(pool.getFluid().m_6859_()))){
    pool.extract(1000,FluidAction.EXECUTE);tell(p,"Нефть IP +1000 мВ. Остаток "+pool.getAmount()+" мВ");
   }return;
  }
  if(m==3||m==4){
   int f=d.m_128451_("wx")==x&&d.m_128451_("wz")==z&&d.m_128451_("wy")==y&&d.m_128465_("geoLog").length==a.length?d.m_128451_("geoFlags"):0;
   d.m_128405_("geoFlags",f|(1<<(m-3)));d.m_128405_("wx",x);d.m_128405_("wz",z);d.m_128405_("wy",y);d.m_128385_("geoLog",a);
   tell(p,"Каротаж "+a.length+" м передан на компьютер.");return;
  }
  tell(p,"Для скважины возьми зонд или насос.");
 }
 @SubscribeEvent public void use(RightClickBlock e){
  var l=e.getLevel();var o=e.getPos();var b=l.m_8055_(o).m_60734_();var p=e.getEntity();
  if(e.getHand()!=net.minecraft.world.InteractionHand.MAIN_HAND)return;
  ItemStack stack=e.getItemStack();
  int m=-1;for(int i=0;i<6;i++)if(stack.m_41720_()==tools.get(i).get())m=i;
  boolean field=Field.node(b)||Field.wire(b)||stack.m_41720_()==Field.reel.get()||m==2;
  if(!field&&b!=pc.get()&&b!=rig.get())return;
  if(p.m_6144_()&&stack.m_41720_() instanceof BlockItem)return;
  e.setCanceled(true);e.setCancellationResult(InteractionResult.SUCCESS);
  if(!(l instanceof ServerLevel s))return;
  if(!p.m_7500_()||l.m_46472_()!=net.minecraft.world.level.Level.f_46428_||!s.m_7654_().m_129792_()){tell(p,"Тестовый режим — одиночный творческий мир, Верхний мир.");return;}
  try{
   if(b==pc.get()){
    if(stack.m_41619_())show(p,o,-1);
    else if(m>=0&&m<3)Field.upload(p,o,stack,m);
    else if(stack.m_41720_() instanceof SurveyResultItem)Field.importIP(p,o,stack);
    else tell(p,"Пустая рука — открыть. Прибор или отчёт IP — загрузить.");
   }else if(b==rig.get()){
    if(Field.paper(stack))Field.exportIP(s,p,o);
    else if(m>=0||stack.m_41619_())well(s,p,o,m);
   }else Field.interact(s,p,o,stack,m);
  }catch(Field.Invalid err){tell(p,err.getMessage());}
 }
}
