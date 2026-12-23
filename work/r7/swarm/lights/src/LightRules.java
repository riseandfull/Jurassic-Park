package jurassic.lights;

import com.google.gson.Gson;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.*;
import net.minecraft.entity.item.ItemEntity;
import net.minecraft.entity.monster.CreeperEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.*;
import net.minecraft.inventory.EquipmentSlotType;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.registries.ForgeRegistries;
import org.apache.logging.log4j.LogManager;

final class LightRules {
    Map<String,Integer> player=new HashMap<>(),others=new HashMap<>(),equipment=new HashMap<>(),drops=new HashMap<>(),beam=new HashMap<>();
    Map<String,Integer> entityLight=new HashMap<>();
    Map<String,Boolean> burning=new HashMap<>();
    Set<String> playerWaterOff=new HashSet<>(),dropsWaterOff=new HashSet<>();
    boolean simpleMode=true,flameArrows=true,primedCreepers=true,yieldToOptifine=true;
    int scanMillis=1000;
    private static final EquipmentSlotType[] SLOTS=EquipmentSlotType.values();
    private static final ResourceLocation FLAME=new ResourceLocation("minecraft:flame");
    private final transient Set<AbstractArrowEntity> fired=Collections.newSetFromMap(new WeakHashMap<AbstractArrowEntity,Boolean>());
    private final transient Map<EntityType<?>,String> aliases=new IdentityHashMap<>();

    static LightRules load(){
        Path file=FMLPaths.CONFIGDIR.get().resolve("jurassiclights-client.json");
        Gson gson=new Gson();
        if(Files.isRegularFile(file))try(Reader reader=Files.newBufferedReader(file,StandardCharsets.UTF_8)){
            LightRules data=gson.fromJson(reader,LightRules.class);
            if(data!=null&&data.player!=null&&data.others!=null&&data.drops!=null&&data.beam!=null&&data.equipment!=null&&
                data.burning!=null&&data.entityLight!=null&&data.playerWaterOff!=null&&data.dropsWaterOff!=null)return data;
        }catch(Exception ex){LogManager.getLogger(ClassicLights.ID).warn("动态光源设置无效，使用移植时默认值",ex);}
        try(Reader reader=new InputStreamReader(LightRules.class.getResourceAsStream("/jurassic-light-defaults.json"),StandardCharsets.UTF_8)){
            return gson.fromJson(reader,LightRules.class);
        }catch(IOException problem){throw new IllegalStateException("无法读取内置光源表",problem);}
    }
    static int strength(Map<String,Integer> levels,Set<String> waterOff,ItemStack stack,boolean wet){
        if(stack==null||stack.func_190926_b())return 0;
        ResourceLocation id=stack.func_77973_b().getRegistryName();
        if(id==null)return 0;
        String name=id.toString();
        if(wet&&waterOff!=null&&waterOff.contains(name))return 0;
        Integer value=levels.get(name);
        return value==null?0:Math.max(0,Math.min(15,value));
    }
    int worn(LivingEntity who,boolean self,boolean wet){
        Map<String,Integer> table=self?player:who instanceof PlayerEntity?others:equipment;
        int brightest=0;
        for(EquipmentSlotType slot:SLOTS)brightest=Math.max(brightest,
            strength(table,self?playerWaterOff:null,who.func_184582_a(slot),wet));
        return brightest;
    }
    String key(Entity e){
        EntityType<?> type=e.func_200600_R();
        String cached=aliases.get(type);
        if(cached!=null)return cached;
        String name=e.getClass().getSimpleName();
        if(type.getRegistryName()!=null){
            String id=type.getRegistryName().toString();
            if(entityLight.containsKey(id)||burning.containsKey(id))name=id;
            else if(!entityLight.containsKey(name)&&!burning.containsKey(name)){
                if(id.equals("minecraft:arrow"))name="EntityTippedArrow";
                else if(id.equals("minecraft:fireball"))name="EntityLargeFireball";
                else {
                    StringBuilder path=new StringBuilder();
                    for(String part:type.getRegistryName().func_110623_a().split("_"))if(!part.isEmpty())
                        path.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
                    String standard="Entity"+path,custom=path+"Entity";
                    if(entityLight.containsKey(custom)||burning.containsKey(custom))name=custom;
                    else if(entityLight.containsKey(standard)||burning.containsKey(standard))name=standard;
                }
            }
        }
        aliases.put(type,name);return name;
    }
    static boolean underwater(Entity e,boolean player){
        World world=e.field_70170_p;
        BlockPos pos=player?new BlockPos(e.func_226277_ct_(),e.func_226280_cw_(),e.func_226281_cx_()):e.func_233580_cy_();
        return !world.func_204610_c(pos).func_206888_e();
    }
    int level(Entity e,PlayerEntity localPlayer){
        if(!e.func_70089_S())return 0;
        String id=key(e);
        Integer custom=entityLight.get(id);
        int level=custom==null?0:Math.max(0,Math.min(15,custom));
        if(e instanceof ItemEntity){
            ItemStack stack=((ItemEntity)e).func_92059_d();
            int dropped=strength(drops,dropsWaterOff,stack,underwater(e,false));
            if(e.func_70027_ad()&&strength(drops,null,stack,false)>0)dropped=15;
            return Math.max(level,dropped);
        }
        if(e instanceof LivingEntity){
            boolean self=e==localPlayer;
            int light=worn((LivingEntity)e,self,self&&underwater(e,true));
            if(light>0&&!e.getPersistentData().func_74779_i("InfernalMobsMod").isEmpty())light=15;
            level=Math.max(level,light);
            if(primedCreepers&&e instanceof CreeperEntity&&((CreeperEntity)e).func_70832_p()==1)return 15;
        }
        if(e instanceof AbstractArrowEntity&&flameArrows){
            AbstractArrowEntity arrow=(AbstractArrowEntity)e;
            if(fired.contains(arrow))return 15;
            Entity source=arrow.func_234616_v_();
            if(source instanceof PlayerEntity){
                Enchantment flame=ForgeRegistries.ENCHANTMENTS.getValue(FLAME);
                PlayerEntity shooter=(PlayerEntity)source;
                if(flame!=null&&(EnchantmentHelper.func_77506_a(flame,shooter.func_184614_ca())>0||
                                EnchantmentHelper.func_77506_a(flame,shooter.func_184592_cb())>0)){
                    fired.add(arrow);return 15;
                }
            }
        }
        if(e.func_70027_ad()&&(e instanceof PlayerEntity||(!Boolean.FALSE.equals(burning.get(id))&&
            (e instanceof LivingEntity||e instanceof AbstractFireballEntity||e instanceof AbstractArrowEntity))))return 15;
        return level;
    }
}
