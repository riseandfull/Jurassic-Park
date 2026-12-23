package local.test;
import net.minecraft.item.*;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.*;
import net.minecraft.util.*;
import net.minecraft.world.*;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.energy.*;
import net.minecraftforge.event.AnvilUpdateEvent;
import net.minecraftforge.event.entity.PlaySoundAtEntityEvent;
import static local.test.Checks.*;
final class ShieldChecks {
    static final String[] kind={"red","golden","enchanted_golden","white","rf"};
    static final String[] material={"apple","golden_apple","gold_block","redstone_block","apple"};
    static final int[] capacity={336,504,672,504,10000};
    static String id(int i){return "apple_shields:"+kind[i]+"_apple_shield";}
    static IEnergyStorage energy(ItemStack s){return s.getCapability(CapabilityEnergy.ENERGY).orElseThrow(()->new AssertionError("无能量接口"));}
    static void run(ServerWorld w,PlayerEntity p){
        test("SHIELD_ANVIL",()->{
            for(int i=0;i<5;i++){
                ItemStack s=stack(id(i));
                ok(s.func_77958_k()==capacity[i],"耐久容量 "+i);
                ItemStack right=stack("minecraft:"+material[i]);right.func_190920_e(12);
                s.func_196082_o().func_74768_a("damage",200);
                s.func_196082_o().func_74778_a("test","retain");
                AnvilUpdateEvent event=new AnvilUpdateEvent(s,right,"苹果派",0,p);
                MinecraftForge.EVENT_BUS.post(event);
                ItemStack output=event.getOutput();
                ok(!output.func_190926_b()&&event.getCost()==3&&event.getMaterialCost()==1,"铁砧用量 "+i);
                ok(output.func_200301_q().getString().equals("苹果派")&&output.func_77978_p().func_74779_i("test").equals("retain"),"改名与标签");
                if(i==4)ok(energy(output).getEnergyStored()==3533&&energy(s).getEnergyStored()==200,"旧电量读取与铁砧");
                else{
                    ok(s.func_77952_i()==200&&output.func_77952_i()==Math.max(0,200-capacity[i]/3),"普通修复量 "+i+" "+output.func_77952_i());
                    call(s.func_77973_b(),"regenerate",s,80L);ok(s.func_77952_i()==(i==2?199:200),"4 秒修复");
                    call(s.func_77973_b(),"regenerate",s,160L);ok(s.func_77952_i()==(i==2?198:i==1?199:200),"8 秒修复");
                }
                ok(!s.func_77973_b().func_82789_a(s,stack("minecraft:cobblestone")),"错误材料不可修");
            }
        });
        test("SHIELD_ENERGY",()->{
            ItemStack s=stack(id(4));IEnergyStorage e=energy(s);
            ok(!s.isShield(p)&&e.receiveEnergy(15000,true)==10000&&e.getEnergyStored()==0,"模拟充电");
            ok(e.receiveEnergy(11000,false)==10000&&e.extractEnergy(5000,true)==5000&&e.getEnergyStored()==10000&&e.extractEnergy(300,false)==300,"充放电");
            ok(energy(s.func_77946_l()).getEnergyStored()==9700,"电量复制");
            NonNullList<ItemStack> list=NonNullList.func_191196_a();s.func_77973_b().func_150895_a(ItemGroup.field_78037_j,list);
            ok(list.size()==2&&energy(list.get(1)).getEnergyStored()==10000,"创造菜单电量");
            for(String name:new String[]{"white_apple","rf_white_apple"}){
                ItemStack food=stack("apple_shields:"+name);
                Food f=food.func_77973_b().func_219967_s();
                ok(food.func_222117_E()&&f.func_221466_a()==4&&Math.abs(f.func_221469_b()-.3f)<.001,"白苹果可食");
            }
        });
    }
    static void ui(ServerWorld w,PlayerEntity p,int time)throws Exception{
        Hand hand=Hand.MAIN_HAND;
        if(time==44){
            ((ServerPlayerEntity)p).func_71033_a(GameType.SURVIVAL);p.field_71075_bZ.field_75102_a=true;
            net.minecraft.util.math.BlockPos base=p.func_233580_cy_();
            for(int x=-4;x<5;x++)for(int z=-2;z<8;z++)w.func_175656_a(new net.minecraft.util.math.BlockPos(base.func_177958_n()+x,218,base.func_177952_p()+z),net.minecraft.block.Blocks.field_196658_i.func_176223_P());
            p.func_70634_a(base.func_177958_n()+.5,219,base.func_177952_p()+.5);
            p.field_71071_by.field_70461_c=0;
            for(int i=0;i<5;i++)p.field_71071_by.func_70299_a(i,stack(id(i)));
            p.func_184611_a(Hand.OFF_HAND,ItemStack.field_190927_a);
        }else if(time==90){
            p.func_184598_c(hand);
            PlaySoundAtEntityEvent sound=new PlaySoundAtEntityEvent(p,SoundEvents.field_187767_eL,SoundCategory.PLAYERS,1,1);
            MinecraftForge.EVENT_BUS.post(sound);
            ok(sound.getSound().getRegistryName().toString().equals("apple_shields:apple_crunch"),"苹果格挡提示音");
        }else if(time==135){
            ok(p.func_184587_cr(),"持续举盾没有被客户端松开");
            call(p,"func_184590_k",4f);
            ok(p.func_184614_ca().func_77952_i()==5,"真实格挡，伤害只结算一次 "+p.func_184614_ca().func_77952_i());
            p.func_184602_cy();p.func_184611_a(hand,stack(id(2)));
        }else if(time==180){
            p.func_184602_cy();ItemStack s=stack(id(4));energy(s).receiveEnergy(180,false);
            p.func_184611_a(hand,s);p.func_184598_c(hand);
            call(p,"func_184590_k",4f);
            ok(energy(s).getEnergyStored()==80,"5 耐久换 100 FE");
        }else if(time==220){
            ok(p.func_184587_cr(),"充能举盾同步");
            call(p,"func_184590_k",3f);
            ok(p.func_184614_ca().func_190926_b(),"能量耗尽碎裂");
            p.field_71075_bZ.field_75102_a=false;
        }
    }
    static void inspect(Minecraft m,int time)throws Exception{
        m.field_71474_y.field_74319_N=false;m.field_71439_g.field_70125_A=2;
        if(time==229){m.field_71474_y.field_74313_G.func_225593_a_(false);return;}
        if(time==80||time==160)m.field_71474_y.field_74313_G.func_225593_a_(true);
        if(time==68)for(int i=0;i<5;i++){
            ItemStack s=stack(id(i));
            ok(m.func_175599_af().func_184393_a(s,m.field_71441_e,m.field_71439_g).func_188618_c(),"苹果自定义模型 "+i);
            ok(ItemModelsProperties.func_239417_a_(s.func_77973_b(),new ResourceLocation("blocking"))!=null,"格挡模型属性");
        }
        ItemStack held=m.field_71439_g.func_184614_ca();
        if(time==118||time==204){
            if(!m.field_71439_g.func_184587_cr())call(m,"func_147121_ag");
        }
        if(time==118||time==204)ok(ItemModelsProperties.func_239417_a_(held.func_77973_b(),new ResourceLocation("blocking")).call(held,m.field_71441_e,m.field_71439_g)>0,"举盾动画");
        ScreenShotHelper.func_148259_a(m.field_71412_D,"QA-shield-"+time+".png",m.func_228018_at_().func_198109_k(),m.func_228018_at_().func_198091_l(),m.func_147110_a(),msg->System.out.println("JC_QA shield "+msg.getString()));
    }
}
