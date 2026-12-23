package local.heritage;
import static local.heritage.Totemic.*;
import java.util.*;
import net.minecraft.block.*;
import net.minecraft.entity.*;
import net.minecraft.entity.item.ItemEntity;
import net.minecraft.entity.monster.CreeperEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.merchant.villager.VillagerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SUpdateTileEntityPacket;
import net.minecraft.particles.*;
import net.minecraft.potion.*;
import net.minecraft.tags.BlockTags;
import net.minecraft.tileentity.*;
import net.minecraft.util.*;
import net.minecraft.util.registry.Registry;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraft.util.math.*;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.*;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.registries.*;

public final class TotemicMusic extends TileEntity implements ITickableTileEntity {
    static final DeferredRegister<TileEntityType<?>> T=DeferredRegister.create(ForgeRegistries.TILE_ENTITIES,"totemic");
    static final RegistryObject<TileEntityType<TotemicMusic>> TYPE=T.register("music",()->
        TileEntityType.Builder.<TotemicMusic>func_223042_a(TotemicMusic::new,pieces.get(0).get(),pieces.get(8).get(),pieces.get(9).get()).func_206865_a(null));
    static final DeferredRegister<Effect> E=DeferredRegister.create(ForgeRegistries.POTIONS,"totemic");
    static final class Spirit extends Effect {
        Spirit(int color){super(EffectType.BENEFICIAL,color);}
    }
    static final RegistryObject<Effect> HORSE=E.register("horse",()->new Spirit(6376455));
    static final RegistryObject<Effect> BAT=E.register("bat",()->new Spirit(0xf2f2f0));
    static final RegistryObject<Effect> SPIDER=E.register("spider",()->new Spirit(5391188));
    static void init(net.minecraftforge.eventbus.api.IEventBus bus){
        T.register(bus);E.register(bus);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(TotemicMusic::fall);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(TotemicMusic::movement);
    }
    static void fall(LivingFallEvent e){
        if(e.getEntityLiving() instanceof PlayerEntity&&e.getEntityLiving().func_70644_a(BAT.get()))e.setCanceled(true);
    }
    static void movement(LivingEvent.LivingUpdateEvent e){
        if(!(e.getEntityLiving() instanceof PlayerEntity))return;
        PlayerEntity p=(PlayerEntity)e.getEntityLiving();
        boolean crouch=p.func_225608_bj_();
        if(p.func_70644_a(BAT.get())&&crouch&&!p.func_233570_aj_()&&!p.field_71075_bZ.field_75098_d)
            p.func_213309_a(.1f,new Vector3d(0,0,.5));
        if(p.func_70644_a(SPIDER.get())){
            if(p.field_70123_F&&!p.func_70617_f_()){
                Vector3d v=p.func_213322_ci();
                p.func_213293_j(MathHelper.func_151237_a(v.field_72450_a,-.15,.15),crouch?0:.2,MathHelper.func_151237_a(v.field_72449_c,-.15,.15));
                p.field_70143_R=0;
            }
            if(!crouch&&p.field_70138_W<1&&p.func_70660_b(SPIDER.get()).func_76459_b()>10){
                p.getPersistentData().func_74776_a("TotemicStep",p.field_70138_W);p.field_70138_W=1;
                return;
            }
            if(!crouch&&p.func_70660_b(SPIDER.get()).func_76459_b()>10)return;
        }
        if(p.getPersistentData().func_74764_b("TotemicStep")){
            if(p.field_70138_W==1)p.field_70138_W=p.getPersistentData().func_74760_g("TotemicStep");
            p.getPersistentData().func_82580_o("TotemicStep");
        }
    }
    static final int[] OUTPUT={7,5,6,7,6},CAP={80,70,90,60,100};
    static final int[] CODE={0,3,11,21,12,10,31},NEED={120,150,140,180,180,220,255},TIME={440,440,600,600,600,900,800};
    static final String[] RITES={"战舞","曼丹野牛舞","长笛灌注","祈雨舞","干旱","生长圆舞曲","召唤 Baykok"};
    // stage=0 为图腾增益，1 等待第二个起始音，2 蓄乐，3 持续效果。
    int stage,first,rite,elapsed,energy,ringing,cooldown;
    int[] points=new int[5],times=new int[5];
    public TotemicMusic(){super(TYPE.get());}
    @Override public CompoundNBT func_189515_b(CompoundNBT n){
        super.func_189515_b(n);
        n.func_74768_a("Stage",stage);n.func_74768_a("First",first);n.func_74768_a("Rite",rite);
        n.func_74768_a("Ticks",elapsed);n.func_74768_a("musicForTotemEffect",energy);
        n.func_74768_a("Ringing",ringing);n.func_74768_a("Cooldown",cooldown);
        // CompoundNBT 会保留 int[] 本身的引用，后续重置仪式不能清空已取出的存档快照。
        n.func_74783_a("Music",points.clone());n.func_74783_a("Played",times.clone());return n;
    }
    @Override public void func_230337_a_(BlockState st,CompoundNBT n){
        super.func_230337_a_(st,n);
        stage=Math.floorMod(n.func_74762_e("Stage"),4);first=Math.floorMod(n.func_74762_e("First"),5);
        rite=Math.floorMod(n.func_74762_e("Rite"),CODE.length);elapsed=n.func_74762_e("Ticks");
        energy=MathHelper.func_76125_a(n.func_74762_e("musicForTotemEffect"),0,128);
        ringing=n.func_74762_e("Ringing");cooldown=n.func_74762_e("Cooldown");
        points=Arrays.copyOf(n.func_74759_k("Music"),5);times=Arrays.copyOf(n.func_74759_k("Played"),5);
    }
    @Override public CompoundNBT func_189517_E_(){return func_189515_b(new CompoundNBT());}
    @Override public SUpdateTileEntityPacket func_189518_D_(){return new SUpdateTileEntityPacket(field_174879_c,0,func_189517_E_());}
    @Override public void onDataPacket(NetworkManager manager,SUpdateTileEntityPacket packet){func_230337_a_(func_195044_w(),packet.func_148857_g());}
    void sync(){func_70296_d();BlockState st=func_195044_w();field_145850_b.func_184138_a(field_174879_c,st,st,2);}
    void reset(){
        stage=first=elapsed=rite=0;Arrays.fill(points,0);Arrays.fill(times,0);sync();
    }
    int sum(){int n=0;for(int i:points)n+=i;return n;}
    int maxTime(){return limit(rite,field_145850_b.func_175659_aa());}
    static int limit(int rite,Difficulty d){
        return TIME[rite]*(d==Difficulty.HARD?9:d==Difficulty.NORMAL?10:11)/10;
    }
    String status(){
        if(stage==0)return "图腾乐力 "+energy+"/128 · 木材加成 "+woodBonus();
        if(stage==1)return "起始音 · "+rhythm[first];
        if(stage==3)return RITES[rite]+" · 生效中 "+((CODE[rite]==10?900:80)-elapsed+19)/20+" 秒";
        return RITES[rite]+"  "+sum()+"/"+NEED[rite]+"  剩余 "+Math.max(0,(maxTime()-elapsed+19)/20)+" 秒";
    }
    static void particles(ServerWorld w, BlockPos p,IParticleData kind,int n){
        w.func_195598_a(kind,p.func_177958_n()+.5,p.func_177956_o()+.8,p.func_177952_p()+.5,n,.45,.45,.45,.025);
    }
    boolean hit(PlayerEntity player){
        if(cooldown>0)return false;
        int note=piece(field_145850_b,field_174879_c)==8?0:3;
        if(player instanceof net.minecraftforge.common.util.FakePlayer)return false;
        cooldown=21;sync();
        play((ServerWorld)field_145850_b,player,field_174879_c,note,OUTPUT[note]);
        return true;
    }
    void accept(PlayerEntity player,int note,int value){
        ServerWorld w=(ServerWorld)field_145850_b;BlockPos p=field_174879_c;
        boolean select=player!=null&&player.func_225608_bj_()&&note!=4;
        if(select){
            if(stage==0){first=note;stage=1;elapsed=0;}
            else if(stage==1){
                int combo=first*10+note;rite=0;
                while(rite<CODE.length&&CODE[rite]!=combo)rite++;
                if(rite==CODE.length){
                    reset();particles(w,p,ParticleTypes.field_197594_E,8);tip(player,"起始音序无效");return;
                }
                elapsed=0;stage=2;particles(w,p,ParticleTypes.field_197629_v,12);
            }
            sync();tip(player,status());return;
        }
        boolean added=false;int amount=Math.min(value,OUTPUT[note]+(note==1||note==3?2:0));
        if(stage==0){
            int previous=energy;times[note]++;energy=Math.min(128,energy+amount/2);added=energy>previous;
        }else if(stage==2){
            if(++times[note]>=amount)amount=amount*3/4;
            int previous=points[note];points[note]=Math.min(previous+amount,CAP[note]);added=points[note]>previous;
        }
        particles(w,p,added?ParticleTypes.field_197597_H:ParticleTypes.field_197613_f,5);
        if(stage==2&&sum()>=NEED[rite]){
            particles(w,p,ParticleTypes.field_197632_y,24);
            elapsed=0;stage=3;
            if(player!=null)tip(player,RITES[rite]+" · 仪式完成");
            switch(CODE[rite]){
                case 0:
                    for(PlayerEntity pl:w.func_175647_a(PlayerEntity.class,new AxisAlignedBB(p).func_186662_g(8),x->true)){
                        pl.func_195064_c(new EffectInstance(Effects.field_76420_g,3600,1));
                        pl.func_195064_c(new EffectInstance(Effects.field_76424_c,1800,1));
                    }
                    break;
                case 3:
                    int n=buffaloDance(w,p);if(player!=null)tip(player,"曼丹野牛舞 · 转化 "+n+" 头牛");
                    break;
                case 11:infuse(w,p);break;
                case 21:w.func_241113_a_(0,12000,true,false);break;
                case 12:w.func_241113_a_(12000,0,false,false);break;
                case 31:case 10:sync();return;
            }
            reset();return;
        }
        if(player!=null&&note!=4&&stage==2)tip(player,status()+(added?"":" · 请换乐器"));
        sync();
    }
    static ItemStack infuseStack(ItemStack source){
        ItemStack out=new ItemStack(infused.get(),source.func_190916_E());
        if(source.func_77942_o())out.func_77982_d(source.func_77978_p().func_74737_b());
        return out;
    }
    static void infuse(ServerWorld w,BlockPos p){
        AxisAlignedBB area=new AxisAlignedBB(p).func_186662_g(5);
        for(ItemEntity it:w.func_175647_a(ItemEntity.class,area,e->e.func_92059_d().func_77973_b()==flute.get()))
            it.func_92058_a(infuseStack(it.func_92059_d()));
        for(PlayerEntity pl:w.func_175647_a(PlayerEntity.class,area,x->true)){
            for(int slot=0;slot<pl.field_71071_by.func_70302_i_();slot++){
                ItemStack item=pl.field_71071_by.func_70301_a(slot);
                if(item.func_77973_b()==flute.get())pl.field_71071_by.func_70299_a(slot,infuseStack(item));
            }
            pl.field_71070_bA.func_75142_b();
        }
    }
    static void tempt(ServerWorld w, PlayerEntity player){
        for(MobEntity m:w.func_175647_a(MobEntity.class,new AxisAlignedBB(player.func_233580_cy_()).func_186662_g(2),e->e instanceof AnimalEntity||e instanceof VillagerEntity))
            m.func_70661_as().func_75497_a(player,m instanceof AnimalEntity?1:.5);
    }
    static void grow(ServerWorld w,BlockPos p,boolean eggs){
        if(eggs){
            for(ItemEntity it:w.func_175647_a(ItemEntity.class,new AxisAlignedBB(p).func_186662_g(6),e->e.func_92059_d().func_77973_b()==Items.field_151110_aK)){
                if(w.field_73012_v.nextInt(4)!=0)continue;
                Entity chicken=EntityType.field_200795_i.func_200721_a(w);
                chicken.func_70012_b(it.func_226277_ct_(),it.func_226278_cu_(),it.func_226281_cx_(),0,0);
                if(w.func_217376_c(chicken)){
                    ItemStack eggsLeft=it.func_92059_d().func_77946_l();eggsLeft.func_190918_g(1);
                    if(eggsLeft.func_190926_b())it.func_70106_y();else it.func_92058_a(eggsLeft);
                }
            }
        }
        for(int x=-6;x<=6;x++)for(int y=-6;y<=6;y++)for(int z=-6;z<=6;z++){
            BlockPos q=p.func_177982_a(x,y,z);if(!w.func_175667_e(q))continue;
            BlockState old=w.func_180495_p(q);Block b=old.func_177230_c();
            if(b instanceof SaplingBlock&&"minecraft".equals(b.getRegistryName().func_110624_b())){
                w.func_175656_a(q,TotemicWood.SAPLING.get().func_176223_P());particles(w,q,ParticleTypes.field_197632_y,6);
            }else if(b instanceof IGrowable&&old.func_204519_t()&&w.field_73012_v.nextInt(4)<3){
                old.func_227034_b_(w,q,w.field_73012_v);
                if(old!=w.func_180495_p(q))particles(w,q,ParticleTypes.field_197632_y,2);
            }
        }
    }
    void chime(ServerWorld w,BlockPos p,long time){
        if(ringing>0){
            if(time%40==0){
                w.func_184133_a(null,p,sounds.get(3).get(),SoundCategory.BLOCKS,.5f,1f);
                particles(w,p,ParticleTypes.field_197597_H,1);
            }
            if(time%50==0&&w.field_73012_v.nextBoolean()){
                BlockPos base=find(w,p);
                if(base!=null&&w.func_175625_s(base) instanceof TotemicMusic){
                    int bonus=w.func_180495_p(p.func_177984_a()).func_235714_a_(BlockTags.field_206952_E)?w.field_73012_v.nextInt(3):0;
                    ((TotemicMusic)w.func_175625_s(base)).accept(null,3,7+bonus);
                }
            }
            if(--ringing==0)sync();
        }else if(time%20==0&&w.field_73012_v.nextInt(60)==0){
            ringing=240;sync();
            for(int x=-2;x<=2;x++)for(int z=-2;z<=2;z++)for(int y=-2;y<=2;y++){
                BlockPos q=p.func_177982_a(x,y,z);
                if(piece(w,q)==9&&w.field_73012_v.nextInt(3)==0&&w.func_175625_s(q) instanceof TotemicMusic){
                    TotemicMusic other=(TotemicMusic)w.func_175625_s(q);other.ringing=240;other.sync();
                }
            }
        }
    }
    @Override public void func_73660_a(){
        if(field_145850_b==null)return;
        if(field_145850_b.field_72995_K){if(stage>0)elapsed++;if(ringing>0)ringing--;if(cooldown>0)cooldown--;return;}
        ServerWorld w=(ServerWorld)field_145850_b;BlockPos p=field_174879_c;
        int type=((Pole)func_195044_w().func_177230_c()).idx;long time=w.func_82737_E();
        if(cooldown>0&&--cooldown==0)func_70296_d();
        if(type==9){chime(w,p,time);return;}
        if(type!=0)return;
        if(energy>0&&time%47==0){energy--;sync();}
        if(stage==0){
            if(time%600==0)Arrays.fill(times,0);
            if(time%10==0)passive(w,p,time);return;
        }
        ++elapsed;
        if(elapsed%20==0)func_70296_d();
        if(stage==1&&elapsed>1200||stage==2&&elapsed>maxTime()){
            particles(w,p,ParticleTypes.field_197594_E,12);reset();return;
        }
        if(stage!=3)return;
        if(CODE[rite]==31&&elapsed>=80){
            w.func_217378_a(null,1013,p,0);summon(w,p,null);reset();
        }else if(CODE[rite]==10){
            if(elapsed%5==0)grow(w,p,elapsed%20==0);
            if(elapsed%100==0){
                int cost=6;
                for(int i=0;i<points.length&&cost>0;i++){int n=Math.min(points[i],cost);points[i]-=n;cost-=n;}
                sync();
            }
            if(elapsed>=900||sum()<6)reset();
        }
    }
    static boolean biomeType(Biome biome,BiomeDictionary.Type type){
        ResourceLocation id=biome.getRegistryName();
        return id!=null&&BiomeDictionary.hasType(RegistryKey.func_240903_a_(Registry.field_239720_u_,id),type);
    }
    int woodBonus(){
        Biome b=field_145850_b.func_226691_t_(field_174879_c);float temp=b.func_242445_k();
        boolean snow=b.func_201851_b()==Biome.RainType.SNOW;
        switch(func_195044_w().func_177229_b(Pole.WOOD)){
            case 0:return 2;
            case 1:return temp<.2f?3+(snow?2:0):0;
            case 2:return biomeType(b,BiomeDictionary.Type.FOREST)?2:0;
            case 3:return temp>1&&!snow?4:0;
            case 4:return (temp>=1?3:0)+(biomeType(b,BiomeDictionary.Type.SPARSE)?2:0);
            case 5:return biomeType(b,BiomeDictionary.Type.SPOOKY)?4:0;
            case 6:return 5+(biomeType(b,BiomeDictionary.Type.MAGICAL)?2:0);
        }
        return 0;
    }
    void passive(ServerWorld w,BlockPos p,long time){
        int[] count=new int[8];int height=0;
        for(int i=1;i<=5;i++){
            int k=piece(w,p.func_177981_b(i));if(k<1||k>=8)break;count[k]++;height++;
        }
        if(height==0)return;
        int wood=woodBonus();
        int range=(energy>=115?5:energy>=96?4:energy>=64?3:energy>=32?2:energy>=10?1:0)+wood/3+(height==5?2:0);
        Effect[] effects={null,HORSE.get(),Effects.field_76427_o,Effects.field_76426_n,null,BAT.get(),SPIDER.get(),Effects.field_76429_m};
        for(int i=1;i<=7;i++){
            if(count[i]==0)continue;
            int interval=i<=2?80:i==5||i==4?10:60;
            if(time%interval!=0)continue;
            AxisAlignedBB zone=new AxisAlignedBB(p).func_186662_g((i==5?9:6)+range);
            if(i==4){
                for(CreeperEntity e:w.func_175647_a(CreeperEntity.class,zone,x->true)){
                    e.func_70829_a(-1);
                    // 强制点火会逐刻重新引燃。达到旧版阈值时清除已经累积的引信进度。
                    try {if(FUSE.getInt(e)>20-count[i])FUSE.setInt(e,0);}catch(IllegalAccessException ignored){}
                }
                continue;
            }
            for(PlayerEntity e:w.func_175647_a(PlayerEntity.class,zone,x->true)){
                int duration=(i<=2?60:i==5?20:50)+count[i]*10+w.field_73012_v.nextInt(41)+energy+wood*10;
                int level=(i==7?1:0)+(count[i]>=5||energy>112?1:0);
                e.func_195064_c(new EffectInstance(effects[i],duration,level,true,false));
                if(i==1)e.func_195064_c(new EffectInstance(Effects.field_76424_c,duration,level,true,false));
                if(i==3&&e.func_70027_ad()&&w.field_73012_v.nextBoolean())e.func_70691_i(2);
                if(i==7&&energy<=112)e.func_195064_c(new EffectInstance(Effects.field_76421_d,150-8*wood-7*count[i]-energy/32,0,true,false));
            }
        }
    }
    private static final java.lang.reflect.Field FUSE=net.minecraftforge.fml.common.ObfuscationReflectionHelper.findField(CreeperEntity.class,"field_70833_d");
}
