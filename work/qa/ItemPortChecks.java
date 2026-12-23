package local.test;

import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.block.*;
import net.minecraft.entity.*;
import net.minecraft.entity.item.ItemEntity;
import net.minecraft.entity.player.*;
import net.minecraft.entity.projectile.*;
import net.minecraft.enchantment.*;
import net.minecraft.inventory.*;
import net.minecraft.inventory.container.*;
import net.minecraft.item.*;
import net.minecraft.item.crafting.ShapedRecipe;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.potion.*;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.GameType;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.common.MinecraftForge;
import static local.test.Checks.*;

final class ItemPortChecks {
    static final String[] colors={"white","red","blue","yellow","cyan","pink","black","brown"};
    static final String[] suits={"altair","ezio","eziore","eziobrutus","connorkenway","edwardkenway","arnodorian","shaycormac"};
    static void recipe(ServerWorld w,String name){
        ok(w.func_199532_z().func_215367_a(new ResourceLocation(name)).isPresent(),"缺少配方 "+name);
    }
    static void run(ServerWorld w,PlayerEntity p){
        test("ITEMPORT_FLIGHT",()->flight(w,p));
        test("ITEMPORT_RESCUE",()->rescue(w,p));
        test("ITEMPORT_RIBBONS",()->ribbons(w,p));
        test("ITEMPORT_CREED",()->creed(w,p));
        test("ITEMPORT_CREED_SHOOT",()->weapons(w,p));
        test("ITEMPORT_TOOLS",()->tools(w));
        test("ITEMPORT_GODS",()->gods(w,p));
        test("ITEMPORT_FIELD",()->field(w,p));
    }
    static void field(ServerWorld w,PlayerEntity p)throws Exception{
        recipe(w,"jurassic_field:harvest_scythe");recipe(w,"jurassic_field:torch_arrow");
        ItemStack scythe=stack("jurassic_field:harvest_scythe");
        ok(scythe.func_77958_k()==1000,"镰刀耐久");
        BlockPos pos=p.func_233580_cy_().func_177982_a(0,20,0);
        for(String id:new String[]{"wheat","potatoes","carrots","beetroots","nether_wart","cocoa","melon_stem","pumpkin_stem","sweet_berry_bush"}){
            BlockState young=block("minecraft:"+id).func_176223_P();
            boolean seen=false;
            for(net.minecraft.state.Property<?> prop:young.func_235904_r_()){
                if(!prop.func_177701_a().equals("age"))continue;
                net.minecraft.state.IntegerProperty age=(net.minecraft.state.IntegerProperty)prop;
                BlockState ripe=young.func_206870_a(age,Collections.max(age.func_177700_c()));
                if(id.equals("cocoa")){
                    ripe=ripe.func_206870_a(CocoaBlock.field_185512_D,Direction.WEST);
                    young=young.func_206870_a(CocoaBlock.field_185512_D,Direction.WEST);
                }
                Object it=scythe.func_77973_b();
                ok(call(it,"replant",ripe,w,pos)==young&&call(it,"replant",young,w,pos)==null,"成熟重种并保留朝向 "+id);
                seen=true;
            }
            ok(seen,"读取生长状态 "+id);
        }
        ItemStack arrow=stack("jurassic_field:torch_arrow");
        ArrowItem it=(ArrowItem)arrow.func_77973_b();
        AbstractArrowEntity flare=it.func_200887_a(w,arrow,p);
        ok(flare.func_200600_R().getRegistryName().toString().equals("jurassic_field:torch_arrow")&&flare.func_70242_d()==0&&!it.isInfinite(arrow,stack("minecraft:bow"),p),"专用无伤火把箭");
        Class<?> veins=Class.forName("jurassic.field.Veins");
        String[][] groups={{"jurassic_tools:wid_pickaxe","iron_ore"},{"minecraft:iron_axe","oak_log"},{"minecraft:iron_shovel","gravel"},{"minecraft:iron_hoe","wheat"},{"minecraft:shears","red_wool"}};
        for(String[] group:groups){
            ItemStack tool=stack(group[0]);
            ok(!tool.func_190926_b()&&(boolean)call(veins,"allow",tool,block("minecraft:"+group[1])),"连锁类别 "+group[0]);
            ok(!(boolean)call(veins,"allow",tool,block("minecraft:bedrock")),"连锁排除基岩 "+group[0]);
        }
    }
    static BlockRayTraceResult hit(BlockPos pos,Direction face){
        return new BlockRayTraceResult(new Vector3d(pos.func_177958_n()+.5,pos.func_177956_o()+.5,pos.func_177952_p()+.5),face,pos,false);
    }
    static void scythe(ServerWorld w,ServerPlayerEntity p,BlockPos base)throws Exception{
        ItemStack tool=stack("jurassic_field:harvest_scythe");p.func_184611_a(Hand.MAIN_HAND,tool);
        CropsBlock wheat=(CropsBlock)block("minecraft:wheat");
        BlockState ready=wheat.func_185528_e(7),young=wheat.func_185528_e(3);
        for(int x=-1;x<=2;x++)for(int z=-1;z<=1;z++){
            BlockPos pos=base.func_177982_a(x,0,z);
            w.func_175656_a(pos.func_177977_b(),block("minecraft:farmland").func_176223_P());
            w.func_175656_a(pos,x==0&&z==0?young:ready);
        }
        ItemUseContext ctx=new ItemUseContext(p,Hand.MAIN_HAND,hit(base,Direction.UP));
        ok(tool.func_77973_b().func_195939_a(ctx)==ActionResultType.SUCCESS,"右键收割");
        ok(tool.func_77952_i()==8,"8 格成熟小麦消耗 8 点耐久 "+tool.func_77952_i());
        for(int x=-1;x<=2;x++)for(int z=-1;z<=1;z++){
            BlockPos pos=base.func_177982_a(x,0,z);
            BlockState want=x==2?ready:x==0&&z==0?young:wheat.func_185528_e(0);
            ok(w.func_180495_p(pos)==want,"镰刀半径、年龄和补种 "+pos);
        }
        ok(tool.func_77973_b().func_195939_a(ctx)==ActionResultType.PASS&&tool.func_77952_i()==8,"无成熟作物不耗耐久");
    }
    static void flare(ServerWorld w,ServerPlayerEntity p,BlockPos q,RayTraceResult hit)throws Exception{
        ItemStack arrow=stack("jurassic_field:torch_arrow");
        AbstractArrowEntity a=((ArrowItem)arrow.func_77973_b()).func_200887_a(w,arrow,p);
        a.func_70107_b(q.func_177958_n()+.5,q.func_177956_o()+.5,q.func_177952_p()+.5);
        ok(MinecraftForge.EVENT_BUS.post(new ProjectileImpactEvent.Arrow(a,hit))&&a.field_70128_L,"火把箭命中拦截");
    }
    static void torch(ServerWorld w,ServerPlayerEntity p,BlockPos base)throws Exception{
        for(int i=0;i<3;i++){
            BlockPos support=base.func_177982_a(0,0,i*2);
            w.func_175656_a(support,block(i==2?"minecraft:dirt":"minecraft:stone").func_176223_P());
            Direction face=i==1?Direction.WEST:Direction.UP;
            BlockPos q=support.func_177972_a(face);
            if(i==2)w.func_175656_a(q,block("minecraft:grass").func_176223_P());
            flare(w,p,q,hit(i==2?q:support,face));
            BlockState got=w.func_180495_p(q);
            ok(got.func_177230_c()==block(i==1?"minecraft:wall_torch":"minecraft:torch"),"火把放置 "+i+" "+got);
            if(i==1)ok(got.func_177229_b(WallTorchBlock.field_196532_a)==face,"墙面朝向");
        }
        LivingEntity target=(LivingEntity)make("minecraft:cow",w);float hp=target.func_110143_aJ();
        BlockPos q=base.func_177982_a(0,3,0);
        flare(w,p,q,new EntityRayTraceResult(target));
        ok(target.func_110143_aJ()==hp&&!w.func_175647_a(ItemEntity.class,new AxisAlignedBB(q).func_186662_g(.5),e->e.func_92059_d().func_77973_b()==item("minecraft:torch")).isEmpty(),"不伤害生物并掉落火把");
    }
    static void flight(ServerWorld w,PlayerEntity p)throws Exception{
        String[] ids={"airship_balloon","airship_engine","airship_ignition","item_viesdenburg"};
        int[] limits={64,16,1,1};
        for(int i=0;i<ids.length;i++){
            recipe(w,"vc:"+ids[i]);ok(stack("vc:"+ids[i]).func_77976_d()==limits[i],"堆叠 "+ids[i]);
        }
        for(String id:new String[]{"create","airborn","water","lava"})
            ok(!stack("vc:achievements/achievement_airship_"+id).func_190926_b(),"成就图标 "+id);
        Entity kit=make("vc:enchantedebonheart",w);
        ok(Math.abs((float)call(kit,"func_70185_h")-.07f)<.0001,"飞艇投掷重力");
        double x=p.func_226277_ct_(),z=p.func_226281_cx_();
        Entity ship=make("vc:viesdenburg",w),chicken=make("minecraft:chicken",w);
        ship.func_70012_b(x,191,z,0,0);chicken.func_70012_b(x,191,z,0,0);
        try{
            ok(w.func_217376_c(chicken),"小生物加入测试世界");
            call(ship,"scoop");
            ok(chicken.func_184187_bx()==ship,"空艇自动载小生物");
            ok((boolean)call(ship,"func_184219_q",p),"保留驾驶席");
            ok(!ship.func_70097_a(DamageSource.func_76353_a(new ArrowEntity(w,p),chicken),1),"同艇投射物保护");
            ok(ship.func_70097_a(DamageSource.field_76377_j,1)&&Math.abs((float)call(ship,"roll",.3f))>.01,"受击晃动");
            ship.func_70071_h_();ok((float)read(ship,"damage")==9f,"受击值恢复");
        }finally{chicken.func_184210_p();chicken.func_70106_y();ship.func_70106_y();}
    }
    static void rescue(ServerWorld w,PlayerEntity p)throws Exception{
        BlockPos pos=new BlockPos(p.func_226277_ct_()+6,222,p.func_226281_cx_()-5);
        AxisAlignedBB area=new AxisAlignedBB(pos).func_186662_g(2);
        double x=pos.func_177958_n()+.5,z=pos.func_177952_p()+.5;
        net.minecraftforge.common.util.FakePlayer builder=new net.minecraftforge.common.util.FakePlayer(
            w,new com.mojang.authlib.GameProfile(UUID.randomUUID(),"QA_Builder")){
            @Override public boolean func_184812_l_(){return false;}
        };
        builder.func_70107_b(x,222,z);
        ItemStack kit=stack("vc:item_viesdenburg");
        builder.func_184611_a(Hand.MAIN_HAND,kit);
        ok(w.func_175623_d(pos)&&w.func_175647_a(Entity.class,area,e->true).isEmpty(),"独立高空测试区");
        try{
            kit.func_77973_b().func_77659_a(w,builder,Hand.MAIN_HAND);
            ok(kit.func_190916_E()==1,"站立右击不浪费飞艇");
            builder.func_226284_e_(true);
            kit.func_77973_b().func_77659_a(w,builder,Hand.MAIN_HAND);
            List<ThrowableEntity> bundles=w.func_175647_a(ThrowableEntity.class,area,e->e.getClass().getName().endsWith("$Bundle"));
            ok(kit.func_190926_b()&&bundles.size()==1,"潜行右击投掷消耗 1 艘");
            ThrowableEntity bolt=bundles.get(0);
            ok(MinecraftForge.EVENT_BUS.post(new ProjectileImpactEvent.Throwable(bolt,new BlockRayTraceResult(
                new Vector3d(x,222,z),Direction.UP,pos.func_177977_b(),false))),"原投掷碰撞事件");
            List<Entity> boats=w.func_175647_a(Entity.class,area,e->e.getClass().getName().endsWith("$Ship"));
            ok(boats.size()==1&&bolt.field_70128_L,"落地只展开一艘");
            Entity ship=boats.get(0);
            IInventory hold=(IInventory)read(ship,"hold");
            hold.func_70299_a(8,new ItemStack(item("minecraft:diamond"),13));
            w.func_175656_a(pos,block("minecraft:water").func_176223_P());
            ship.func_70107_b(x,222.57,z);
            ok(!(boolean)call(ship,"submerged"),"水面低于艇身顶面");
            ship.func_70071_h_();
            ok(!ship.field_70128_L&&ship.func_70090_H(),"水面漂浮");
            ship.func_70107_b(x+.75,222.18,z);
            ok((boolean)call(ship,"submerged"),"边缘浸水");
            ship.func_70107_b(x,222.18,z);
            Random seed=new Random();
            int fixed=0;
            for(;fixed<10000;fixed++){
                seed.setSeed(fixed);
                if(seed.nextInt(100)<74&&seed.nextInt(100)<54&&seed.nextInt(100)<34&&seed.nextInt(100)<34&&seed.nextInt(100)<14)break;
            }
            ok(fixed<10000,"可复现的掉落种子");
            ((Random)read(ship,"field_70146_Z")).setSeed(fixed);
            ship.func_70071_h_();
            ok(ship.field_70128_L&&hold.func_191420_l(),"沉没且清空货舱");
            Map<String,Integer> drops=new TreeMap<>();
            for(ItemEntity drop:w.func_175647_a(ItemEntity.class,area,e->e.func_70089_S())){
                ItemStack stack=drop.func_92059_d();
                drops.merge(stack.func_77973_b().getRegistryName().toString(),stack.func_190916_E(),Integer::sum);
            }
            System.out.println("JC_QA ITEMPORT_SALVAGE "+fixed+" "+drops);
            ok(drops.getOrDefault("minecraft:diamond",0)==13,"同一次爆炸不可损毁货物");
            for(String part:new String[]{"vc:airship_balloon","vc:airship_engine","vc:airship_ignition","minecraft:minecart"})
                ok(drops.getOrDefault(part,0)==(part.endsWith("_engine")?2:1),"零件回收 "+part);
            ok(w.func_180495_p(pos).func_177230_c()==block("minecraft:water"),"爆炸不破坏地形");
        }finally{
            for(Entity e:w.func_175647_a(Entity.class,area,a->a instanceof ItemEntity||a.getClass().getName().startsWith("jurassic.flight.")))e.func_70106_y();
            w.func_175656_a(pos,block("minecraft:air").func_176223_P());
        }
    }
    static void ribbons(ServerWorld w,PlayerEntity p)throws Exception{
        Object cfg=read(Class.forName("jurassic.ribbons.Ribbons"),"enabled"),before=call(cfg,"get");
        Effect[] fx={Effects.field_76424_c,Effects.field_76430_j,Effects.field_76427_o,Effects.field_76420_g,Effects.field_76429_m,Effects.field_76426_n};
        List<EffectInstance> saved=new ArrayList<>();
        for(Effect f:fx){if(p.func_70644_a(f))saved.add(new EffectInstance(p.func_70660_b(f)));p.func_195063_d(f);}
        try{
            for(int i=0;i<colors.length;i++){
                String id="jurassic_ribbons:hairband_"+colors[i];
                recipe(w,id);recipe(w,"jurassic_ribbons:dye_"+colors[i]);
                ItemStack s=stack(id);ok(!s.func_190926_b()&&!s.func_77984_f(),"发圈不损耗 "+id);
                call(cfg,"set",false);s.func_77973_b().onArmorTick(s,w,p);
                for(Effect f:fx)ok(!p.func_70644_a(f),"禁用无增益 "+id);
                call(cfg,"set",true);s.func_77973_b().onArmorTick(s,w,p);
                for(int j=0;j<fx.length;j++){
                    EffectInstance e=p.func_70660_b(fx[j]);
                    ok(i==1+j/2?e!=null&&e.func_76458_c()==1&&e.func_76459_b()==80:e==null,"发圈效果 "+id+" "+j);
                    p.func_195063_d(fx[j]);
                }
            }
        }finally{call(cfg,"set",before);for(Effect f:fx)p.func_195063_d(f);for(EffectInstance e:saved)p.func_195064_c(e);}
    }
    static void creed(ServerWorld w,PlayerEntity p)throws Exception{
        for(String id:new String[]{"blocktest","crossbowa","crossbowb","crossbowc"})
            ok(!stack("minecreed:"+id).func_190926_b(),"旧隐藏登记 "+id);
        ok(block("minecreed:blocktest").func_199767_j()==item("minecreed:blocktest"),"旧方块物品");
        for(String suit:suits)for(String part:new String[]{"helmet","body","legs","boots"}){
            String id="minecreed:"+suit+part;recipe(w,id);ItemStack s=stack(id);
            ok(s.func_77953_t()==Rarity.EPIC&&s.func_77973_b() instanceof ArmorItem,"史诗刺客护甲 "+id);
        }
        String[] ids={"mcthrowingknife","mctomahawk","mcpoison","mcmedicine","mcbolt","mcbullet","mcphantombladedarts"};
        double[] damage={6,8,4,.1,2,6,4.5};int[] limit={10,1,5,16,64,64,64};
        for(int i=0;i<ids.length;i++){
            String id="minecreed:"+ids[i];
            AbstractArrowEntity arrow=(AbstractArrowEntity)make(id,w);
            ok(stack(id).func_77976_d()==limit[i],"弹药堆叠 "+id);
            ok(Math.abs(arrow.func_70242_d()-damage[i])<.0001,"弹药伤害 "+id);
            ok(((ItemStack)call(arrow,"func_184550_j")).func_77973_b()==item(id),"回收原物 "+id);
            if(i==2){
                LivingEntity target=(LivingEntity)make("minecraft:cow",w);
                call(arrow,"func_184548_a",target);
                for(Effect f:(Effect[])call(Class.forName("jurassic.creed.Creed"),"ailments"))
                    ok(target.func_70660_b(f).func_76459_b()==5000,"毒剂效果 "+f);
            }
        }
        ok(make("minecreed:mcbomb",w) instanceof ProjectileItemEntity,"炸弹独立实体");
        MobEntity a=(MobEntity)make("minecraft:cow",w),b=(MobEntity)make("minecraft:cow",w);
        a.field_70177_z=90;a.func_70031_b(true);
        ItemStack blade=stack("minecreed:hiddenhookblade");
        blade.func_77973_b().func_77644_a(blade,b,a);
        ok(a.func_213322_ci().field_72450_a==-2&&b.func_213322_ci().field_72450_a==1,"钩刃反向拉扯");
        a.field_70177_z=b.field_70177_z=0;blade=stack("minecreed:hiddenblade");
        blade.func_77973_b().func_77644_a(blade,b,a);ok(b.func_110143_aJ()==0,"袖剑背刺");
    }
    static void weapons(ServerWorld w,PlayerEntity p)throws Exception{
        ItemStack main=p.func_184586_b(Hand.MAIN_HAND),off=p.func_184586_b(Hand.OFF_HAND);
        boolean sneak=p.func_225608_bj_();
        try{
            ItemStack s=stack("minecreed:phantombladesm");s.func_196085_b(17);
            for(String step:new String[]{"phantombladehbm","+phantombladefcm","+phantombladehbm","phantombladesm"}){
                p.func_226284_e_(step.startsWith("+"));p.func_184611_a(Hand.MAIN_HAND,s);
                s=s.func_77973_b().func_77659_a(w,p,Hand.MAIN_HAND).func_188398_b();
                ok(s.func_77973_b()==item("minecreed:"+step.replace("+",""))&&s.func_77952_i()==17,"切换并保留耐久 "+step);
            }
            p.func_226284_e_(false);
            String[] weapons={"crossbow","hiddengun","phantombladefcm","mcthrowingknife","mctomahawk","mcpoison"};
            String[] projectile={"mcbolt","mcbullet","mcphantombladedarts","mcthrowingknife","mctomahawk","mcpoison"};
            for(int i=0;i<weapons.length;i++){
                String ammo="minecreed:"+projectile[i];
                s=stack("minecreed:"+weapons[i]);
                ItemStack spare=stack(ammo);spare.func_190920_e(3);
                p.func_184611_a(Hand.MAIN_HAND,s);p.func_184611_a(Hand.OFF_HAND,spare);
                Item it=s.func_77973_b();
                it.func_77659_a(w,p,Hand.MAIN_HAND);
                if(i<3){it.func_77615_a(s,w,p,71980);p.func_184602_cy();}
                AbstractArrowEntity shot=null;
                for(Entity e:w.func_241136_z_())if(e.func_70089_S()&&e.func_200600_R().getRegistryName().toString().equals(ammo)&&((ProjectileEntity)e).func_234616_v_()==p)shot=(AbstractArrowEntity)e;
                ok(shot!=null,"生成独立弹体 "+ammo);
                try{
                    ok(shot.func_70241_g()==(i<3),"满蓄力暴击 "+ammo);
                    if(!p.func_184812_l_()){
                        ok(i<3?spare.func_190916_E()==2:s.func_190926_b(),"实际消耗 "+ammo);
                        ok(shot.field_70251_a==(i==1||i==2?AbstractArrowEntity.PickupStatus.DISALLOWED:AbstractArrowEntity.PickupStatus.ALLOWED),"回收权限 "+ammo);
                        if(i<3)ok(s.func_77952_i()==(i==0?1:0),"武器耐久 "+ammo);
                    }
                    AbstractArrowEntity copy=(AbstractArrowEntity)make(ammo,w);
                    copy.func_70020_e(shot.func_189511_e(new CompoundNBT()));
                    ok(((ItemStack)call(copy,"func_184550_j")).func_77973_b()==item(ammo),"弹体存读 "+ammo);
                }finally{shot.func_70106_y();}
            }
        }finally{
            p.func_184602_cy();p.func_226284_e_(sneak);p.func_184611_a(Hand.MAIN_HAND,main);p.func_184611_a(Hand.OFF_HAND,off);
        }
    }
    static ItemStack material(char c){
        switch(c){
            case 'w':return stack("minecraft:birch_planks");
            case 's':return stack("minecraft:cobblestone");
            case 'i':return stack("minecraft:iron_ingot");
            case 'g':return stack("minecraft:gold_ingot");
            case 'd':return stack("minecraft:diamond");
            default:return stack("minecraft:stick");
        }
    }
    static void tools(ServerWorld w)throws Exception{
        Object[] all=(Object[])read(Class.forName("jurassic.tools.Materials"),"ALL");ok(all.length==140,"140 组材料参数");
        int count=0;
        for(Object tier:all){
            String key=(String)read(tier,"code");
            for(String type:key.length()==2?new String[]{"sword"}:new String[]{"axe","pickaxe"}){
                String id="jurassic_tools:"+key+"_"+type;
                ShapedRecipe r=(ShapedRecipe)w.func_199532_z().func_215367_a(new ResourceLocation(id)).get();
                ItemStack result=r.func_77571_b();
                ok(result.func_77973_b()==item(id)&&result.func_77958_k()==(int)read(tier,"max"),"工具耐久 "+id);
                ok(result.func_77973_b().func_77619_b()==(int)read(tier,"enchant"),"附魔能力 "+id);
                CraftingInventory grid=new CraftingInventory(new Container(null,5){public boolean func_75145_c(PlayerEntity p){return true;}},3,3);
                int[] slots=type.equals("axe")?new int[]{3,0,1}:type.equals("pickaxe")?new int[]{0,1,2}:new int[]{4,1};
                for(int i=0;i<slots.length;i++)grid.func_70299_a(slots[i],material(key.charAt(i)));
                grid.func_70299_a(7,material('S'));if(key.length()==3)grid.func_70299_a(4,material('S'));
                ok(r.func_77569_a(grid,w),"合成顺序 "+id);
                if(type.equals("pickaxe")&&key.charAt(0)!=key.charAt(2)){
                    grid.func_70299_a(0,material(key.charAt(2)));grid.func_70299_a(2,material(key.charAt(0)));
                    ok(!r.func_77569_a(grid,w),"镐头应区分左右 "+id);
                }
                count++;
            }
        }
        ok(count==260,"拼接工具总数 "+count);
    }
    static void gods(ServerWorld w,PlayerEntity p)throws Exception{
        Class<?> gods=Class.forName("jurassic.gods.Gods");
        ItemGroup tab=(ItemGroup)read(gods,"TAB");
        NonNullList<ItemStack> display=NonNullList.func_191196_a();
        tab.func_78018_a(display);
        ok(display.size()==59&&tab.func_78016_d().func_77973_b()==item("godweapons:storm_hammer"),"众神创造页");
        int enchanted=0;
        for(ItemStack s:display){
            ResourceLocation id=s.func_77973_b().getRegistryName();
            if(id.func_110623_a().equals("dark_steel_ore"))continue;
            ItemStack made=w.func_199532_z().func_215367_a(id).get().func_77571_b();
            if(s.func_77948_v()){
                enchanted++;
                if(id.func_110623_a().equals("hermes_boots"))
                    ok(EnchantmentHelper.func_77506_a(Enchantments.field_185300_i,s)==5&&!made.func_77948_v(),"飞靴创造限定附魔");
                else ok(EnchantmentHelper.func_82781_a(s).equals(EnchantmentHelper.func_82781_a(made)),"创造与合成附魔 "+id);
            }
        }
        ok(enchanted==6,"创造附魔数量");
        Effect[] effects={Effects.field_76430_j,Effects.field_76439_r,Effects.field_76441_p,Effects.field_76426_n,Effects.field_76429_m,Effects.field_76420_g,Effects.field_76424_c,Effects.field_76427_o};
        String[] names={"air","light","dark","fire","defense","power","speed","water"};
        int[] amp={4,9,9,9,4,4,9,9};
        List<EffectInstance> saved=new ArrayList<>();
        for(Effect f:effects){if(p.func_70644_a(f))saved.add(new EffectInstance(p.func_70660_b(f)));p.func_195063_d(f);}
        ItemStack main=p.func_184586_b(Hand.MAIN_HAND),off=p.func_184586_b(Hand.OFF_HAND);
        try{
            for(int i=0;i<names.length;i++){
                ItemStack ring=stack("godweapons:"+names[i]+"_ring");Item it=ring.func_77973_b();
                p.func_184611_a(Hand.OFF_HAND,ItemStack.field_190927_a);p.func_184611_a(Hand.MAIN_HAND,ring);
                it.func_77663_a(ring,w,p,0,true);ok(!p.func_70644_a(effects[i]),"主手不触发戒指");
                ItemStack result=it.func_77659_a(w,p,Hand.MAIN_HAND).func_188398_b();p.func_184611_a(Hand.MAIN_HAND,result);
                ItemStack worn=p.func_184592_cb();
                ok(worn.func_77973_b()==it&&worn.func_77958_k()==375,"自动装备副手戒指 "+names[i]);
                it.func_77663_a(worn,w,p,0,false);
                ok(p.func_70660_b(effects[i])!=null&&p.func_70660_b(effects[i]).func_76458_c()==amp[i],"戒指增益 "+names[i]);
                p.func_195063_d(effects[i]);
            }
            ItemStack ares=stack("godweapons:ares_chestplate");ares.func_77973_b().onArmorTick(ares,w,p);
            ok(p.func_70660_b(Effects.field_76420_g).func_76458_c()==4&&p.func_70660_b(Effects.field_76426_n).func_76458_c()==4&&p.func_70660_b(Effects.field_76429_m).func_76458_c()==1,"战神胸甲");
            ItemStack boots=stack("godweapons:hermes_boots");boots.func_77973_b().onArmorTick(boots,w,p);
            ok(p.func_70660_b(Effects.field_76424_c).func_76458_c()==19,"赫尔墨斯飞靴");
        }finally{
            p.func_184611_a(Hand.MAIN_HAND,main);p.func_184611_a(Hand.OFF_HAND,off);
            for(Effect f:effects)p.func_195063_d(f);for(EffectInstance e:saved)p.func_195064_c(e);
        }
    }
    static boolean fieldScene(){return System.getProperty("jurassic.scenario","").contains("fieldui");}
    static void mining(ServerWorld w,ServerPlayerEntity p,BlockPos base)throws Exception{
        Class<?> veins=Class.forName("jurassic.field.Veins");
        Object handler=veins.getDeclaredConstructor().newInstance();
        Properties cfg=(Properties)read(veins,"cfg"),old=new Properties();old.putAll(cfg);
        Map<?,?> jobs=(Map<?,?>)read(veins,"jobs");
        net.minecraft.command.CommandSource source=p.func_195051_bN().func_197031_a();
        com.mojang.brigadier.CommandDispatcher<net.minecraft.command.CommandSource> cmds=w.func_73046_m().func_195571_aL().func_197054_a();
        String before=(String)call(veins,"choice",p);
        try{
            cfg.setProperty("blocklimit","4");cfg.setProperty("per_tick","1");cfg.setProperty("radius","8");
            p.func_226284_e_(false);
            ok(cmds.execute("veinminerc no_sneak",source)==1&&(boolean)call(veins,"active",p),"非潜行模式");
            ItemStack tool=stack("minecraft:diamond_pickaxe");p.func_184611_a(Hand.MAIN_HAND,tool);
            BlockState stone=block("minecraft:stone").func_176223_P();
            BlockPos[] chain=new BlockPos[6];
            for(int i=0;i<chain.length;i++){
                chain[i]=base.func_177982_a(i,0,i);
                w.func_175656_a(chain[i],stone);
            }
            ok(p.field_71134_c.func_180237_b(base)&&jobs.containsKey(p),"开始连锁采掘 "+p.func_71024_bL().func_75116_a());
            TickEvent.PlayerTickEvent end=new TickEvent.PlayerTickEvent(TickEvent.Phase.END,p);
            for(int i=1;i<=3;i++){
                call(handler,"tick",end);
                ok(w.func_180495_p(chain[i]).isAir(w,chain[i])&&w.func_180495_p(chain[i+1])==stone,"对角连续，每刻一格 "+i);
            }
            ok(!jobs.containsKey(p)&&tool.func_77952_i()==4,"含起始点四格耐久与总上限 "+tool.func_77952_i());
            int dropped=0;
            for(ItemEntity e:w.func_175647_a(ItemEntity.class,new AxisAlignedBB(base).func_186662_g(.35),it->it.func_92059_d().func_77973_b()==item("minecraft:cobblestone")))dropped+=e.func_92059_d().func_190916_E();
            ok(dropped==4,"起点集中掉落 "+dropped);
            ok(p.field_71134_c.func_180237_b(chain[4])&&jobs.containsKey(p),"启动第二次采矿");
            p.func_226284_e_(true);call(handler,"tick",end);
            ok(!jobs.containsKey(p)&&w.func_180495_p(chain[5])==stone,"切换潜行停止采掘");
            ok(cmds.execute("veinminer mode disabled",source)==1&&!(boolean)call(veins,"active",p),"停用模式");
        }finally{
            cfg.clear();cfg.putAll(old);p.func_226284_e_(false);jobs.remove(p);
            cmds.execute("veinminer mode "+before,source);
        }
    }
    static void fieldUi(ServerWorld w,ServerPlayerEntity p,int time)throws Exception{
        if(time!=45)return;
        GameType mode=p.field_71134_c.func_73081_b();
        boolean invulnerable=p.field_71075_bZ.field_75102_a;
        ItemStack main=p.func_184614_ca();
        double px=p.func_226277_ct_(),py=p.func_226278_cu_(),pz=p.func_226281_cx_();
        BlockPos q=new BlockPos(px,205,pz);
        try{
            for(int x=-9;x<=9;x++)for(int z=-9;z<=9;z++)w.func_175656_a(q.func_177982_a(x,-1,z),block("minecraft:smooth_stone").func_176223_P());
            p.func_70634_a(px,205,pz);p.func_71033_a(GameType.SURVIVAL);p.field_71075_bZ.field_75102_a=true;
            test("ITEMPORT_SCYTHE",()->scythe(w,p,q.func_177982_a(0,0,-3)));
            test("ITEMPORT_TORCH",()->torch(w,p,q.func_177982_a(-5,0,0)));
            test("ITEMPORT_MINING",()->mining(w,p,q.func_177982_a(1,0,3)));
        }finally{
            p.func_184611_a(Hand.MAIN_HAND,main);p.func_71033_a(mode);p.field_71075_bZ.field_75102_a=invulnerable;p.func_70634_a(px,py,pz);
            for(int y=2;y>=-1;y--)for(int x=-9;x<=9;x++)for(int z=-9;z<=9;z++)w.func_217377_a(q.func_177982_a(x,y,z),false);
            for(ItemEntity e:w.func_175647_a(ItemEntity.class,new AxisAlignedBB(q).func_186662_g(12),it->true))e.func_70106_y();
        }
    }
    static void fieldInspect(Minecraft m,int delay)throws Exception{
        Screen s=m.field_71462_r;
        net.minecraft.util.ScreenShotHelper.func_148259_a(m.field_71412_D,"QA-field-"+delay+".png",m.func_228018_at_().func_198109_k(),m.func_228018_at_().func_198091_l(),m.func_147110_a(),msg->System.out.println("JC_QA ITEMPORT shot "+msg.getString()));
        if(delay==64){call(Class.forName("jurassic.gods.GodsClient"),"open");return;}
        if(delay==82){
            ok((int)read(s,"page")==1,"配方书第一页");
            for(int i=0;i<18;i++)s.func_231046_a_(262,0,0);
            return;
        }
        if(delay==115){
            ok((int)read(s,"page")==19,"配方书最后一页");
            java.lang.reflect.Constructor<?> ctor=Class.forName("jurassic.field.VeinScreen").getDeclaredConstructor(Screen.class);ctor.setAccessible(true);
            m.func_147108_a((Screen)ctor.newInstance(new Object[]{null}));return;
        }
        int x=(int)read(s,"x"),y=(int)read(s,"y");
        CompoundNBT data=(CompoundNBT)read(s,"data");
        ok(data!=null,"采掘配置同步");
        if(delay==133){
            ok(!data.func_74779_i("mode").isEmpty(),"触发模式");
            s.func_231044_a_(x+146,y+9,0);
        }
        if(delay==170){
            ok((int)read(s,"tab")==1&&data.func_74762_e("per_tick")>0,"配置数值");
            s.func_231044_a_(x+247,y+9,0);
        }
        if(delay==192){
            ok(data.func_74762_e("list")==0&&data.func_74762_e("total")>=12,"镐方块名单 "+data);
            s.func_231044_a_(x+85,y+33,0);
        }
        if(delay==224){
            ok(data.func_74762_e("list")==1&&data.func_74762_e("total")>=125,"镐工具名单 "+data);
            ((TextFieldWidget)read(s,"field")).func_146180_a("jurassic_tools");
            s.func_231044_a_(x+275,y+32,0);
        }
        if(delay==243){
            try{ok(data.func_74762_e("total")==120&&data.func_74779_i("row0").startsWith("jurassic_tools:"),"120 件拼接镐筛选 "+data);}
            finally{m.func_147108_a(null);m.field_71474_y.field_74319_N=false;}
        }
    }
    static Entity air;
    static double ux,uz;
    static List<Entity> figures=new ArrayList<>();
    static void ui(ServerWorld w,PlayerEntity p,int time)throws Exception{
        if(fieldScene()){fieldUi(w,(ServerPlayerEntity)p,time);return;}
        if(time==45){
            air=make("vc:viesdenburg",w);air.func_70012_b(p.func_226277_ct_(),160.3,p.func_226281_cx_(),0,0);
            ((IInventory)read(air,"hold")).func_70299_a(7,new ItemStack(item("vc:airship_engine"),13));
            ok(w.func_217376_c(air)&&p.func_184220_m(air),"驾驶员上艇");
        }
        if(time==90){
            p.func_71053_j();p.func_184210_p();air.func_70106_y();
            ux=p.func_226277_ct_();uz=p.func_226281_cx_();
            for(int dx=-8;dx<=8;dx++)for(int dz=-2;dz<=8;dz++)w.func_175656_a(new BlockPos(ux+dx,204,uz+dz),block("minecraft:smooth_stone").func_176223_P());
            p.func_70634_a(ux,205,uz);
            for(int i=0;i<colors.length;i++){
                LivingEntity stand=(LivingEntity)make("minecraft:armor_stand",w);
                stand.func_70012_b(ux+(i-3.5)*1.2,205,uz+4.5,i<4?180:0,0);
                stand.func_184201_a(EquipmentSlotType.CHEST,stack("minecreed:"+suits[i]+"body"));
                stand.func_184201_a(EquipmentSlotType.LEGS,stack("minecreed:"+suits[i]+"legs"));
                stand.func_184201_a(EquipmentSlotType.FEET,stack("minecreed:"+suits[i]+"boots"));
                stand.func_184201_a(EquipmentSlotType.HEAD,stack("jurassic_ribbons:hairband_"+colors[i]));
                ok(w.func_217376_c(stand),"发圈展示台");figures.add(stand);
            }
        }
        if(time==143){
            for(int i=0;i<figures.size();i++)((LivingEntity)figures.get(i)).func_184201_a(EquipmentSlotType.HEAD,stack("minecreed:"+suits[i]+"helmet"));
        }
        if(time==204){
            for(Entity e:figures)e.func_70106_y();figures.clear();
            air=make("vc:viesdenburg",w);air.func_70012_b(ux,205.45,uz+4,135,0);
            ok(w.func_217376_c(air),"艇身展示");figures.add(air);
        }
        if(time==254){
            for(Entity e:figures)e.func_70106_y();figures.clear();
            p.func_70634_a(ux,160,uz);
            for(int dx=-8;dx<=8;dx++)for(int dz=-2;dz<=8;dz++)w.func_217377_a(new BlockPos(ux+dx,204,uz+dz),false);
        }
    }
    static void inspect(Minecraft m,int delay)throws Exception{
        if(fieldScene()){fieldInspect(m,delay);return;}
        if(delay==115||delay==133||delay==170||delay==224)m.field_71474_y.field_74319_N=true;
        if(delay==64){
            ok(m.field_71439_g.func_184187_bx()!=null,"客户端乘坐同步");
            Object wire=read(Class.forName("jurassic.flight.Flight"),"WIRE");
            java.lang.reflect.Constructor<?> ctor=Class.forName("jurassic.flight.Flight$Controls").getDeclaredConstructor(int.class);ctor.setAccessible(true);
            call(wire,"sendToServer",ctor.newInstance(64));
        }
        if(delay==82){
            Container c=m.field_71439_g.field_71070_bA;
            ok(c instanceof DispenserContainer&&c.field_75151_b.size()==45&&c.func_75139_a(7).func_75211_c().func_190916_E()==13,"3×3 货舱与驾驶按键 "+c);
        }
        if(delay==115||delay==133){
            for(String color:colors){
                Object model=call(Class.forName("jurassic.ribbons.RibbonModel"),"get",color);
                float[] vertex=(float[])read(model,"vertices");
                ok(vertex.length>128&&vertex.length%32==0,"发圈网格 "+color);
            }
        }
        if(delay==170||delay==224){
            String name=delay==170?"jurassic.flight.FlightSettings":"jurassic.ribbons.RibbonSettings";
            java.lang.reflect.Constructor<?> ctor=Class.forName(name).getDeclaredConstructor(Screen.class);ctor.setAccessible(true);
            m.func_147108_a((Screen)ctor.newInstance(new Object[]{null}));
        }
        net.minecraft.util.ScreenShotHelper.func_148259_a(m.field_71412_D,"QA-itemport-"+delay+".png",m.func_228018_at_().func_198109_k(),m.func_228018_at_().func_198091_l(),m.func_147110_a(),msg->System.out.println("JC_QA ITEMPORT shot "+msg.getString()));
        if(delay==192||delay==243){ok(m.field_71462_r!=null&&m.field_71462_r.getClass().getName().endsWith("Settings"),"模组配置界面");m.func_147108_a(null);m.field_71474_y.field_74319_N=delay==192;}
    }
}
