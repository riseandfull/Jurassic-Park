package local.tinker;

import net.minecraft.block.*;
import net.minecraft.entity.*;
import net.minecraft.potion.*;
import net.minecraft.util.DamageSource;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.World;

/** 原神圣土灼烧亡灵，墓地土治愈亡灵；绿、蓝史莱姆泥保留减速和短时效果。 */
final class LegacySoil extends Block {
    private final int type;
    LegacySoil(int type){
        super(AbstractBlock.Properties.func_200950_a(Blocks.field_150346_d).func_200943_b(3f));
        this.type=type;
    }
    @Override public void func_176199_a(World world,BlockPos pos,Entity entity) {
        if(type==0) {
            Vector3d v=entity.func_213322_ci();
            entity.func_213293_j(v.field_72450_a*.4,v.field_72448_b,v.field_72449_c*.4);
            if(!world.field_72995_K&&entity instanceof LivingEntity)
                ((LivingEntity)entity).func_195064_c(new EffectInstance(Effects.field_76437_t,1));
        } else if(!world.field_72995_K && entity instanceof MobEntity && ((MobEntity)entity).func_70668_bt()==CreatureAttribute.field_223223_b_) {
            if(type==1)((MobEntity)entity).func_70691_i(1);
            else {
                entity.func_70097_a(DamageSource.field_76376_m,1);
                entity.func_70015_d(1);
            }
        }
        super.func_176199_a(world,pos,entity);
    }
}
