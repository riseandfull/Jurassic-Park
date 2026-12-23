package local.survival;
import static local.survival.Survival.*;
import static local.survival.ClimateTrace.Source.*;
import net.minecraft.block.*;
import net.minecraft.block.material.Material;
import net.minecraft.entity.*;
import net.minecraft.entity.player.*;
import net.minecraft.item.*;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.potion.*;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.world.*;
import net.minecraft.world.biome.Biome;
import net.minecraftforge.fml.network.PacketDistributor;
import sereneseasons.api.season.*;

final class Climate {
    static CompoundNBT data(PlayerEntity p){
        CompoundNBT root=p.getPersistentData();
        if(!root.func_150297_b(ID,10))root.func_218657_a(ID,new CompoundNBT());
        CompoundNBT n=root.func_74775_l(ID);
        if(!n.func_74764_b("body")){n.func_74768_a("body",12);n.func_74768_a("target",12);}
        return n;
    }
    static int season(Season.SubSeason part){
        switch(part){
            case MID_WINTER:case LATE_WINTER:return -6;
            case EARLY_SPRING:case EARLY_WINTER:return -4;
            case MID_SPRING:case LATE_AUTUMN:return -2;
            case MID_SUMMER:case EARLY_AUTUMN:return 2;
            case LATE_SUMMER:return 4;
            default:return 0;
        }
    }
    static int clamp(int n){return Math.max(0,Math.min(25,n));}
    static float base(Biome biome){return Math.max(0,Math.min(1.35f,biome.func_242445_k()))/1.35f;}
    static float source(BlockState state){
        Block b=state.func_177230_c();
        if(b instanceof Shelter.Camp)return state.func_177229_b(Shelter.BURN)?12:0;
        if(b instanceof CampfireBlock)return state.func_177229_b(CampfireBlock.field_220101_b)?12:0;
        Material m=state.func_185904_a();
        if(m==Material.field_151581_o)return 1;
        if(m==Material.field_151587_i)return 1.5f;
        if(b.getRegistryName()!=null&&"immcraft".equals(b.getRegistryName().func_110624_b())&&state.func_185906_d()>0)return 2;
        return 0;
    }
    // 旧版从脚下及四侧十格采样群系，附近火焰与岩浆改变目标和温变间隔。
    static int[] sample(PlayerEntity p,BlockPos pos,CompoundNBT data){
        return sample(p,pos,data,null);
    }
    static int[] sample(PlayerEntity p,BlockPos pos,CompoundNBT data,ClimateTrace trace){
        World w=p.field_70170_p;
        Biome b=w.func_226691_t_(pos);
        int current=clamp(data.func_74762_e("body"));
        int trend=Integer.compare(data.func_74762_e("target"),current);
        float humidity=2*Math.abs(b.func_76727_i()%1-.5f);
        int rate=1200-(int)(200*humidity);
        float heat=base(b);
        for(Direction d:Direction.Plane.HORIZONTAL){
            BlockPos q=pos.func_177967_a(d,10);
            heat+=w.func_175667_e(q)?base(w.func_226691_t_(q)):base(b);
        }
        boolean natural=w.func_230315_m_().func_236043_f_();
        int target=12+Math.round((heat/5*2-1)*10);
        if(trace!=null){
            trace.step(BASE,12,1200);trace.step(BIOME,target,1200);trace.step(HUMIDITY,target,rate);
        }
        if(natural)target-=Math.abs((int)Math.floor((64-p.func_226278_cu_())*3/64)+1);
        if(trace!=null)trace.step(ALTITUDE,target,rate);
        for(ItemStack s:p.func_184193_aE()){
            if(s.func_190926_b())continue;
            rate-=25*trend;
            if(s.func_77973_b() instanceof ArmorItem){
                IArmorMaterial material=((ArmorItem)s.func_77973_b()).func_200880_d();
                if(material==TrailItems.Cloth.WOOL)target++;
                if(material==TrailItems.Cloth.SLIME)target--;
            }
        }
        if(trace!=null)trace.step(ARMOR,target,rate);
        if(p.func_70051_ag()){rate-=200*trend;target+=3;}
        if(trace!=null)trace.step(RUN,target,rate);
        rate-=(int)((1-p.func_110143_aJ()/p.func_110138_aP())*200);
        if(trace!=null)trace.step(HEALTH,target,rate);
        float sources=0;
        for(int x=-3;x<=3;x++)for(int y=-3;y<=1;y++)for(int z=-3;z<=3;z++){
            BlockPos q=pos.func_177982_a(x,y,z);if(!w.func_175667_e(q))continue;
            float delta=source(w.func_180495_p(q));
            if(delta!=0){sources+=delta;rate-=20;}
        }
        target=(int)(target+sources);
        if(trace!=null)trace.step(ClimateTrace.Source.BLOCKS,target,rate);
        boolean wet=p.func_70026_G();
        if(wet){rate-=750;target-=7;}
        if(trace!=null)trace.step(WET,target,rate);
        if(!wet&&w.func_72896_J()&&w.func_226660_f_(pos)&&b.func_201851_b()==Biome.RainType.SNOW)target-=10;
        if(trace!=null)trace.step(SNOW,target,rate);
        if(natural){
            float day=(6000-Math.abs((w.func_72820_D()+6000)%24000-12000))/6000f;
            target=(int)(target+7*day*Math.max(1,Math.abs(base(b)*2-1)*1.25f));
        }
        if(trace!=null)trace.step(TIME,target,rate);
        if(natural)target+=season(SeasonHelper.getSeasonState(w).getSubSeason());
        if(trace!=null)trace.step(SEASON,target,rate);
        long remaining=data.func_74763_f("coilEnd")-w.func_82737_E();
        if(remaining>0&&remaining<=100){target+=data.func_74762_e("coil");rate-=500;}
        if(trace!=null)trace.step(COIL,target,rate);
        return new int[]{clamp(target),Math.max(20,rate)};
    }
    static void danger(PlayerEntity p,int level){
        if(p.field_71075_bZ.field_75098_d||p.func_175149_v())return;
        if(level>2&&level<23)return;
        boolean cold=level<=2;
        if(p.func_70644_a((cold?TrailItems.COLD:TrailItems.HEAT).get()))return;
        Effect effect=(cold?TrailItems.HYPO:TrailItems.HYPER).get();
        int amplifier=cold?2-level:level-23;
        EffectInstance old=p.func_70660_b(effect);
        if(old==null||old.func_76458_c()<amplifier)p.func_195064_c(new EffectInstance(effect,600+amplifier*600,amplifier));
    }
    static void tick(ServerPlayerEntity p){
        CompoundNBT n=data(p);int body=clamp(n.func_74762_e("body")),old=body;
        int target=clamp(n.func_74762_e("target")),prev=target;
        int rate=n.func_74762_e("change"),timer=n.func_74762_e("timer")+1;
        ClimateTrace trace=p.field_70173_aa%10==0&&TrailCommands.watching(p)?new ClimateTrace(true):null;
        if(rate<20||timer>=rate||p.field_70173_aa%5==0){
            int[] next=sample(p,p.func_233580_cy_(),n,trace);target=next[0];rate=next[1];
            n.func_74768_a("target",target);n.func_74768_a("change",rate);
        }
        if(timer>=rate){body+=Integer.compare(target,body);n.func_74768_a("body",body);timer=0;}
        n.func_74768_a("timer",timer);danger(p,body);
        if(trace!=null)TrailCommands.send(p,trace,body,timer);
        if(p.field_70173_aa<=2||p.field_70173_aa%100==0||target!=prev||body!=old){
            if(p.field_71135_a!=null&&!(p instanceof net.minecraftforge.common.util.FakePlayer))
                NET.send(PacketDistributor.PLAYER.with(()->p),new Reading(body,target));
        }
    }
}
