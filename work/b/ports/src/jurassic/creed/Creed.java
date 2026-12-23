package jurassic.creed;

import java.util.*;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.stats.Stats;
import net.minecraft.enchantment.*;
import net.minecraft.entity.*;
import net.minecraft.entity.player.*;
import net.minecraft.entity.projectile.*;
import net.minecraft.inventory.EquipmentSlotType;
import net.minecraft.item.*;
import net.minecraft.item.crafting.Ingredient;
import net.minecraft.potion.*;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.util.text.*;
import net.minecraft.world.*;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.*;

/** 根据 castielq 的 MineCreed 1.9 移植，保留物品注册名并转换为 1.16.5 所需的小写格式。 */
@Mod(Creed.ID)
public final class Creed {
    static final String ID="minecreed";
    static final DeferredRegister<Item> ITEMS=DeferredRegister.create(ForgeRegistries.ITEMS,ID);
    static final DeferredRegister<Block> BLOCKS=DeferredRegister.create(ForgeRegistries.BLOCKS,ID);
    static final RegistryObject<Block> TEST=BLOCKS.register("blocktest",()->new Block(AbstractBlock.Properties.func_200945_a(Material.field_151580_n)));
    static final Map<String,RegistryObject<Item>> REG=new HashMap<>();
    static final ItemGroup WEAPONS=tab("weapontab"),ARMOR=tab("armortab");
    static ItemGroup tab(String key){
        return new ItemGroup(ID+"."+key){
            @Override public ItemStack func_78016_d(){return new ItemStack(item(key));}
        }.setBackgroundImage(new ResourceLocation(ID,"textures/gui/container/creative_inventory/tab_assassincraft.png"));
    }
    static Item item(String id){return REG.get(id).get();}
    static void put(String id,java.util.function.Supplier<Item> make){REG.put(id,ITEMS.register(id,make));}
    static Item.Properties properties(){return new Item.Properties().func_200916_a(WEAPONS);}
    public Creed(){
        put("armortab",()->new Item(new Item.Properties()));
        put("weapontab",()->new Item(new Item.Properties()));
        for(String id:"crossbowa crossbowb crossbowc".split(" "))put(id,()->new Item(new Item.Properties()));
        put("blocktest",()->new BlockItem(TEST.get(),new Item.Properties()));
        for(String id:"syringe gun mcphantombladedarts mcbolt mcbullet".split(" "))put(id,()->new Item(properties()));
        armor("altair",4000,2,2);armor("ezio",4001,3,3);armor("eziore",4002,3,4);armor("eziobrutus",4003,5,5);
        armor("connorkenway",4004,4,4);armor("edwardkenway",4005,4,5);armor("arnodorian",4006,4,4);armor("shaycormac",4007,4,4);
        sword("weaponaltairsword",7);sword("weaponcommonsword",3);sword("weaponcaptainssword",4);
        sword("weaponedwardkenwaysuniquesword",5);sword("weaponfrenchcutlasssword",4.5f);sword("weapontemplarsword",5);
        put("dagger",()->new SwordItem(new Tier(200,0),3,-1.6f,properties()));
        put("daggerofbrutus",()->new SwordItem(new Tier(200,6),3,-1.6f,properties()));
        put("mcmedicine",Medicine::new);
        put("mcbomb",Bomb::new);
        put("mcpoison",Poison::new);
        put("mcthrowingknife",()->new ThrowableWeapon(-2,10));
        put("mctomahawk",()->new ThrowableWeapon(3,1));
        for(String id:"hiddenblade hiddenin hiddengun hiddengunin hiddenhookblade hiddenhookbladein phantombladesm phantombladehbm phantombladefcm crossbow".split(" "))
            put(id,()->new Hidden(id));
        net.minecraftforge.eventbus.api.IEventBus bus=FMLJavaModLoadingContext.get().getModEventBus();
        BLOCKS.register(bus);ITEMS.register(bus);CreedShot.register(bus);
        MinecraftForge.EVENT_BUS.addListener(Creed::impact);
    }
    static void sword(String id,float amount){
        put(id,()->new SwordItem(new Tier(1561,amount),3,-2.4f,properties()));
    }
    static final class Tier implements IItemTier{
        final int max; final float attack;
        Tier(int uses,float damage){max=uses;attack=damage;}
        public int func_200926_a(){return max;}
        public int func_200925_d(){return max==1561?3:0;}
        public int func_200927_e(){return 10;}
        public float func_200928_b(){return max==1561?8:4;}
        public float func_200929_c(){return attack;}
        public Ingredient func_200924_f(){return max==1561?ItemTier.DIAMOND.func_200924_f():Ingredient.field_193370_a;}
    }
    static void armor(String id,int durability,int outer,int inner){
        Suit m=new Suit(id,durability,outer,inner);
        EquipmentSlotType[] types={EquipmentSlotType.FEET,EquipmentSlotType.LEGS,EquipmentSlotType.CHEST,EquipmentSlotType.HEAD};
        for(EquipmentSlotType slot:types){
            String name=id+new String[]{"boots","legs","body","helmet"}[slot.func_188454_b()];
            put(name,()->new ArmorItem(m,slot,new Item.Properties().func_200916_a(ARMOR).func_208103_a(Rarity.EPIC)));
        }
    }
    static final class Suit implements IArmorMaterial{
        final String id; final int scale,outer,inner;
        Suit(String n,int s,int a,int b){id=n;scale=s;outer=a;inner=b;}
        public int func_200896_a(EquipmentSlotType slot){return scale*new int[]{13,15,16,11}[slot.func_188454_b()];}
        public int func_200902_b(EquipmentSlotType slot){return slot==EquipmentSlotType.FEET||slot==EquipmentSlotType.HEAD?outer:inner;}
        public int func_200900_a(){return 10;}
        public SoundEvent func_200899_b(){return SoundEvents.field_187716_o;}
        public Ingredient func_200898_c(){return Ingredient.field_193370_a;}
        public String func_200897_d(){return ID+":"+id;}
        public float func_200901_e(){return 0;}
        public float func_230304_f_(){return 0;}
    }
    static Effect[] ailments(){return new Effect[]{Effects.field_76436_u,Effects.field_82731_v,Effects.field_76438_s,Effects.field_76421_d,Effects.field_76437_t};}
    static void heal(PlayerEntity p){
        p.func_70691_i(20);
        for(Effect e:ailments())p.func_195063_d(e);
    }
    static final class Medicine extends Item{
        Medicine(){super(properties().func_200917_a(16));}
        @Override public UseAction func_77661_b(ItemStack s){return UseAction.EAT;}
        @Override public void func_77624_a(ItemStack s,World w,List<ITextComponent> tip,ITooltipFlag flag){
            tip.add(new TranslationTextComponent("minecreed.medicine"));tip.add(new TranslationTextComponent("minecreed.effects"));
        }
        @Override public ActionResult<ItemStack> func_77659_a(World w,PlayerEntity p,Hand hand){
            ItemStack s=p.func_184586_b(hand);
            if(!p.func_71043_e(false))return ActionResult.func_226251_d_(s);
            if(!w.field_72995_K){
                heal(p);
                if(!p.func_184812_l_()){
                    s.func_190918_g(1);
                    p.field_71071_by.func_191975_a(w,new ItemStack(item("syringe")));
                }
            }
            return ActionResult.func_226248_a_(s);
        }
    }
    static final class Bomb extends Item {
        Bomb(){super(properties());}
        @Override public ActionResult<ItemStack> func_77659_a(World w,PlayerEntity p,Hand hand){
            ItemStack s=p.func_184586_b(hand);
            if(w instanceof ServerWorld){
                CreedShot.Bomb ball=new CreedShot.Bomb(w,p);
                ball.func_213884_b(s.func_77946_l());
                ball.getPersistentData().func_74757_a("minecreed:bomb",true);
                ball.func_234612_a_(p,p.field_70125_A,p.field_70177_z,0,1.5f,1f);
                if(((ServerWorld)w).func_217376_c(ball)){
                    thrownSound(w,p);p.func_71029_a(Stats.field_75929_E.func_199076_b(this));
                    if(!p.func_184812_l_())s.func_190918_g(1);
                }
            }
            return ActionResult.func_226248_a_(s);
        }
    }
    static void impact(ProjectileImpactEvent.Throwable e){
        ThrowableEntity ball=e.getThrowable();
        World w=ball.field_70170_p;
        if(!(w instanceof ServerWorld)||ball.field_70128_L||(!(ball instanceof CreedShot.Bomb)&&!ball.getPersistentData().func_74767_n("minecreed:bomb")))return;
        e.setCanceled(true);
        Vector3d v=e.getRayTraceResult().func_216347_e();
        if(e.getRayTraceResult() instanceof EntityRayTraceResult){
            Entity hit=((EntityRayTraceResult)e.getRayTraceResult()).func_216348_a();
            if(hit instanceof net.minecraft.entity.monster.BlazeEntity)hit.func_70097_a(DamageSource.func_76356_a(ball,ball.func_234616_v_()),3f);
        }
        ((ServerWorld)w).func_195598_a(net.minecraft.particles.ParticleTypes.field_197593_D,v.field_72450_a,v.field_72448_b,v.field_72449_c,8,.04,.04,.04,.02);
        boolean terrain=w.func_82736_K().func_223586_b(GameRules.field_223599_b);
        if(ball.func_234616_v_() instanceof PlayerEntity&&!w.func_175660_a((PlayerEntity)ball.func_234616_v_(),new BlockPos(v)))terrain=false;
        w.func_217385_a(ball,v.field_72450_a,v.field_72448_b,v.field_72449_c,1f,terrain?Explosion.Mode.BREAK:Explosion.Mode.NONE);
        ball.func_70106_y();
    }
    static void thrownSound(World w,PlayerEntity p){
        w.func_184133_a(null,p.func_233580_cy_(),SoundEvents.field_187797_fA,SoundCategory.NEUTRAL,.5f,.4f/(w.field_73012_v.nextFloat()*.4f+.8f));
    }
    static boolean shoot(PlayerEntity p,ItemStack weapon,ItemStack ammo,float charge,CreedShot.Kind kind,boolean infinite){
        World w=p.field_70170_p;
        if(!(w instanceof ServerWorld))return false;
        CreedShot arrow=new CreedShot(w,p,kind,ammo,infinite);
        arrow.func_234612_a_(p,p.field_70125_A,p.field_70177_z,0,3*charge,1f);
        arrow.func_70243_d(!kind.thrown&&charge>=1f);
        if(kind.thrown||kind==CreedShot.Kind.BOLT){
            int power=EnchantmentHelper.func_77506_a(Enchantments.field_185309_u,weapon);
            if(power>0)arrow.func_70239_b(kind.damage+.5*power+.5);
            arrow.func_70240_a(EnchantmentHelper.func_77506_a(Enchantments.field_185310_v,weapon));
            if(EnchantmentHelper.func_77506_a(Enchantments.field_185311_w,weapon)>0)arrow.func_70015_d(100);
        }
        if(!((ServerWorld)w).func_217376_c(arrow))return false;
        if(kind.thrown)thrownSound(w,p);
        else w.func_184133_a(null,p.func_233580_cy_(),SoundEvents.field_187737_v,SoundCategory.NEUTRAL,1,1f/(w.field_73012_v.nextFloat()*.4f+1.2f)+charge*.5f);
        p.func_71029_a(Stats.field_75929_E.func_199076_b(weapon.func_77973_b()));
        return true;
    }
    static final class ThrowableWeapon extends SwordItem{
        final int limit;
        ThrowableWeapon(float melee,int n){super(new Tier(200,melee),3,-2.4f,properties());limit=n;}
        @Override public int getItemStackLimit(ItemStack s){return limit;}
        @Override public void func_77624_a(ItemStack s,World w,List<ITextComponent> tip,ITooltipFlag flag){tip.add(new TranslationTextComponent("minecreed.throw"));}
        @Override public ActionResult<ItemStack> func_77659_a(World w,PlayerEntity p,Hand h){
            ItemStack s=p.func_184586_b(h);
            if(shoot(p,s,s,1,limit==10?CreedShot.Kind.KNIFE:CreedShot.Kind.AXE,p.func_184812_l_())&&!p.func_184812_l_())s.func_190918_g(1);
            return ActionResult.func_226248_a_(s);
        }
    }
    static final class Poison extends Item{
        Poison(){super(properties().func_200917_a(5));}
        @Override public void func_77624_a(ItemStack s,World w,List<ITextComponent> tip,ITooltipFlag flag){
            tip.add(new TranslationTextComponent("minecreed.poison"));tip.add(new TranslationTextComponent("minecreed.effects"));
        }
        @Override public ActionResult<ItemStack> func_77659_a(World w,PlayerEntity p,Hand h){
            ItemStack s=p.func_184586_b(h);
            if(shoot(p,s,s,1,CreedShot.Kind.POISON,p.func_184812_l_())&&!p.func_184812_l_())s.func_190918_g(1);
            return ActionResult.func_226248_a_(s);
        }
    }
    static final class Hidden extends SwordItem {
        final String mode;
        static boolean closed(String key){return key.endsWith("in")||key.equals("phantombladesm");}
        Hidden(String key){
            super(new Tier(key.equals("crossbow")?384:200,closed(key)||key.equals("crossbow")?-3:3),3,0f,
                closed(key)||key.equals("phantombladefcm")?new Item.Properties():properties());
            mode=key;
        }
        String ammo(){
            switch(mode){
                case "crossbow":return "mcbolt";
                case "hiddengun":return "mcbullet";
                case "phantombladefcm":return "mcphantombladedarts";
                default:return null;
            }
        }
        ItemStack ammo(PlayerEntity p){
            if(ammo()==null)return ItemStack.field_190927_a;
            for(Hand h:new Hand[]{Hand.OFF_HAND,Hand.MAIN_HAND}){
                ItemStack s=p.func_184586_b(h);
                if(s.func_77973_b()==item(ammo()))return s;
            }
            for(int i=0;i<p.field_71071_by.func_70302_i_();i++){
                ItemStack s=p.field_71071_by.func_70301_a(i);
                if(s.func_77973_b()==item(ammo()))return s;
            }
            return ItemStack.field_190927_a;
        }
        @Override public void func_77624_a(ItemStack stack,World world,List<ITextComponent> tip,ITooltipFlag detail){
            if(ammo()!=null)tip.add(new TranslationTextComponent("minecreed.ammo",item(ammo()).func_200296_o()));
            if(!mode.equals("crossbow"))tip.add(new TranslationTextComponent(closed(mode)||mode.equals("hiddenblade")?"minecreed.switch":"minecreed.mode"));
            if(mode.equals("hiddenhookblade"))tip.add(new TranslationTextComponent("minecreed.hook"));
            else if(!closed(mode)&&!mode.equals("crossbow"))tip.add(new TranslationTextComponent("minecreed.stealth"));
            if(mode.equals("phantombladehbm"))tip.add(new TranslationTextComponent("minecreed.switch"));
        }
        static void hook(LivingEntity user,LivingEntity target){
            int facing=(int)Math.floor(user.field_70177_z/90f+.5f)&3;
            double dx=facing==1?-1:facing==3?1:0,dz=facing==2?-1:facing==0?1:0;
            double speed=user.func_70051_ag()?2:1,y=target==null?(speed==2?1:.6):target.func_213302_cg()/4;
            Vector3d v=user.func_213322_ci();
            user.func_213293_j(dx==0?v.field_72450_a:dx*speed,y,dz==0?v.field_72449_c:dz*speed);
            user.field_70133_I=true;
            if(target!=null){
                v=target.func_213322_ci();
                target.func_213293_j(dx==0?v.field_72450_a:-dx,v.field_72448_b,dz==0?v.field_72449_c:-dz);
                target.field_70133_I=true;
            }
        }
        @Override public boolean func_77644_a(ItemStack s,LivingEntity target,LivingEntity user){
            if(!user.field_70170_p.field_72995_K&&target.func_70089_S()&&!target.func_190530_aW()){
                if(mode.equals("hiddenhookblade")){
                    hook(user,target);
                }else if(!closed(mode)&&!mode.equals("crossbow")){
                    int facing=(int)Math.floor(target.field_70177_z/90f+.5f)&3;
                    if(facing==((int)Math.floor(user.field_70177_z/90f+.5f)&3))target.func_70606_j(0);
                }
            }
            return super.func_77644_a(s,target,user);
        }
        String next(boolean sneak){
            switch(mode){
                case "hiddenblade":return "hiddenin";
                case "hiddenin":return "hiddenblade";
                case "hiddengunin":return "hiddengun";
                case "hiddenhookbladein":return "hiddenhookblade";
                case "phantombladesm":return "phantombladehbm";
                case "phantombladehbm":return sneak?"phantombladefcm":"phantombladesm";
                case "phantombladefcm":return sneak?"phantombladehbm":null;
                case "hiddenhookblade":return sneak?"hiddenhookbladein":null;
                case "hiddengun":return sneak?"hiddengunin":null;
                default:return null;
            }
        }
        @Override public ActionResult<ItemStack> func_77659_a(World w,PlayerEntity p,Hand h){
            ItemStack s=p.func_184586_b(h);
            String next=next(p.func_225608_bj_());
            if(next!=null){
                ItemStack replacement=new ItemStack(item(next));
                if(s.func_77942_o())replacement.func_77982_d(s.func_77978_p().func_74737_b());
                return ActionResult.func_226248_a_(replacement);
            }
            if(mode.equals("hiddenhookblade")){
                if(p.field_70123_F){
                    hook(p,null);
                    if(!w.field_72995_K){p.func_71020_j(.8f);s.func_222118_a(1,p,user->user.func_213334_d(h));}
                    return ActionResult.func_226248_a_(s);
                }
                return ActionResult.func_226250_c_(s);
            }
            if(ammo()!=null){
                boolean loaded=!ammo(p).func_190926_b();
                ActionResult<ItemStack> hook=ForgeEventFactory.onArrowNock(s,w,p,h,loaded);
                if(hook!=null)return hook;
                if(!loaded&&!p.func_184812_l_())return ActionResult.func_226251_d_(s);
                p.func_184598_c(h);
                return ActionResult.func_226249_b_(s);
            }
            return ActionResult.func_226251_d_(s);
        }
        @Override public UseAction func_77661_b(ItemStack s){return ammo()!=null?UseAction.BOW:UseAction.NONE;}
        @Override public int func_77626_a(ItemStack s){return ammo()==null?0:72000;}
        @Override public void func_77615_a(ItemStack s,World w,LivingEntity shooter,int left){
            if(w.field_72995_K||!(shooter instanceof PlayerEntity)||ammo()==null)return;
            PlayerEntity p=(PlayerEntity)shooter;
            ItemStack projectile=ammo(p);
            boolean infinite=p.func_184812_l_()||EnchantmentHelper.func_77506_a(Enchantments.field_185312_x,s)>0;
            int ticks=ForgeEventFactory.onArrowLoose(s,w,p,72000-left,!projectile.func_190926_b()||infinite);
            if(ticks<0||projectile.func_190926_b()&&!infinite)return;
            float t=ticks/20f;float charge=Math.min(1,(t*t+2*t)/3f);
            if(charge<.1f)return;
            if(shoot(p,s,projectile,charge,CreedShot.Kind.byId(ammo()),infinite)){
                if(!infinite)projectile.func_190918_g(1);
                if(mode.equals("crossbow"))s.func_222118_a(1,p,user->user.func_213334_d(user.func_184600_cs()));
            }
        }
    }
}
