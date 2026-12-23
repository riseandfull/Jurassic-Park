from pathlib import Path
f=Path('work/qa/Smoke.java')
s=f.read_text('utf-8-sig').replace('_1165_06a','_1165_06h').replace('import net.minecraft.entity.*;', '''import net.minecraft.entity.*;
import forestry.api.apiculture.*;
import forestry.api.apiculture.genetics.*;''')
a='     Block wash=ForgeRegistries'
s=s.replace(a,'''     try{
        BlockPos api=washPos.func_177982_a(2,1,2);
        Block bh=ForgeRegistries.BLOCKS.getValue(new ResourceLocation("gendustry:industrial_apiary"));
        if(existing>0&&w.func_175625_s(api)!=null)System.out.println("JC_QA previous hive "+w.func_175625_s(api).func_189515_b(new net.minecraft.nbt.CompoundNBT()).func_74775_l("apiary").func_74775_l("slot0").func_74779_i("id"));
        w.func_175656_a(api,Blocks.field_150350_a.func_176223_P());w.func_175656_a(api,bh.func_176223_P());
        net.minecraft.tileentity.TileEntity tile=w.func_175625_s(api);
        net.minecraft.nbt.CompoundNBT state=tile.func_189515_b(new net.minecraft.nbt.CompoundNBT());
        state.func_74768_a("FE",64000);
        tile.func_230337_a_(bh.func_176223_P(),state);
        java.lang.reflect.Method apiary=tile.getClass().getDeclaredMethod("apiary");apiary.setAccessible(true);
        Object inv=apiary.invoke(tile);
        java.lang.reflect.Field owner=inv.getClass().getDeclaredField("owner");owner.setAccessible(true);owner.set(inv,p.func_146103_bH());
        net.minecraft.inventory.IInventory chest=(net.minecraft.inventory.IInventory)inv;
        IBeeRoot root=BeeManager.beeRootDefinition.maybe().get();
        ItemStack princess=root.createStack(root.getDefaultMember(),EnumBeeType.PRINCESS);
        ItemStack drone=root.createStack(root.getDefaultMember(),EnumBeeType.DRONE);
        if(!chest.func_94041_b(0,princess)||!chest.func_94041_b(1,drone)||chest.func_94041_b(0,drone))throw new AssertionError("蜂种检查");
        chest.func_70299_a(0,princess);chest.func_70299_a(1,drone);
        int slot=2;
        for(String k:new String[]{"prod","light","sky","plains","sealing","auto","sieve"}){
            chest.func_70299_a(slot++,new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation("gendustry:upgrade_"+k)),k.equals("prod")?3:1));
        }
        IBeeModifier mod=(IBeeModifier)inv;
        if(!mod.isSealed()||!mod.isSelfLighted()||Math.abs(mod.getProductionModifier(null,1)-1.728)>.001)throw new AssertionError("升级卡");
        w.func_175656_a(api.func_177984_a(),Blocks.field_150451_bX.func_176223_P());
        net.minecraft.tileentity.ITickableTileEntity ticks=(net.minecraft.tileentity.ITickableTileEntity)tile;
        ticks.func_73660_a();
        if(tile.func_189515_b(new net.minecraft.nbt.CompoundNBT()).func_74762_e("FE")!=64000)throw new AssertionError("红石暂停");
        w.func_175656_a(api.func_177984_a(),Blocks.field_150350_a.func_176223_P());
        for(int j=0;j<320;j++)ticks.func_73660_a();
        state=tile.func_189515_b(new net.minecraft.nbt.CompoundNBT());
        System.out.println("JC_QA hive "+root.getType(chest.func_70301_a(0))+" FE="+state.func_74762_e("FE"));
        tile.func_230337_a_(bh.func_176223_P(),state);
        ticks.func_73660_a();
        chest=(net.minecraft.inventory.IInventory)apiary.invoke(tile);
        if(root.getType(chest.func_70301_a(0)).orElse(null)==EnumBeeType.QUEEN&&chest.func_70301_a(2).func_190916_E()==3&&state.func_74762_e("FE")<64000)System.out.println("JC_QA HIVE OK");
     }catch(Throwable error){error.printStackTrace();System.out.println("JC_QA HIVE FAILURE "+error);}
'''+a)
f.write_text(s,encoding='utf8')
f=Path("work/register2.py")
f.write_text(f.read_text('utf-8-sig').replace('_1165_06a','_1165_06h'),encoding="utf8")
