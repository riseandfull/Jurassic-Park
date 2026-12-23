package jurassic.mfs;

import java.util.ArrayList;
import minecrafttransportsimulator.baseclasses.Point3D;
import minecrafttransportsimulator.jsondefs.JSONInstrumentDefinition;
import minecrafttransportsimulator.items.components.AItemPack;
import minecrafttransportsimulator.jsondefs.JSONPartDefinition;
import minecrafttransportsimulator.jsondefs.JSONText;
import minecrafttransportsimulator.jsondefs.JSONVehicle;
import minecrafttransportsimulator.packloading.PackParser;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

/** 将原机体的装备选项接入官方 MTS 机型。所有扩展均在运行时生效。 */
@Mod(ClassicFlight.ID)
public final class ClassicFlight {
    static final String ID="jurassicmfs";
    static final DeferredRegister<Item> ITEMS=DeferredRegister.create(ForgeRegistries.ITEMS,ID);
    public ClassicFlight(){
        Service.register();
        for(String key:new String[]{"flightinstrumentbase","pointershort","pointerlong"})
            ITEMS.register(key,()->new Item(new Item.Properties().func_200916_a(ItemGroup.field_78026_f)));
        ITEMS.register(FMLJavaModLoadingContext.get().getModEventBus());
        FMLJavaModLoadingContext.get().getModEventBus().addListener(ClassicFlight::setup);
    }
    static void setup(FMLCommonSetupEvent event){
        event.enqueueWork(()->{
            // MTS 按发动机耗油率限制槽位。原机 3007 型为 0.7，高于新版默认槽位上限。
            JSONVehicle light=plane("mc172","_oak");
            if(light!=null)for(JSONPartDefinition slot:light.parts)
                if(slot.types.contains("engine_aircraft_horizontal"))slot.maxValue=Math.max(slot.maxValue,.7f);
            restoreDashboard(light);
            JSONVehicle fighter=plane("pzlp11","_green");
            restoreMarkings(light,"MFS");
            restoreMarkings(fighter,"DietPepsi1997");
            if(fighter!=null)for(JSONPartDefinition slot:fighter.parts){
                if(!slot.types.contains("ground_wheel"))continue;
                slot.types=new ArrayList<>(slot.types);
                // 留下原有起落架选项。尾橇沿用官方默认尾轮位置，存档里的旧尾轮仍可安装。
                if("mts:invisible_wheel".equals(slot.defaultPart)){
                    slot.types.add("ground_skid_mfs");
                    slot.defaultPart=ID+":skid";
                    slot.isPermanent=false;
                }else if(slot.types.contains("ground_wheel_aircraft")){
                    slot.types.add("ground_pontoon_mfs");
                }
            }
        });
    }
    // MTS 先读存档的 textCallsign。只给没有自定义呼号的新机使用旧版默认值。
    static void restoreMarkings(JSONVehicle plane,String label){
        if(plane==null||plane.rendering==null||plane.rendering.textObjects==null)return;
        for(JSONText t:plane.rendering.textObjects)if("Callsign".equals(t.fieldName)){
            t.maxLength=Math.max(12,label.length());
            t.defaultText=label;
        }
    }
    static void restoreDashboard(JSONVehicle plane){
        if(plane==null||plane.instruments==null||plane.instruments.size()!=6)return;
        // 保留官方六个槽位的存档编号，左右各加一列，恢复旧机型两排五列的仪表板。
        plane.instruments=new ArrayList<>(plane.instruments);
        for(int i=0;i<10;i++){
            int line=i<6?i/3:(i-6)/2;
            int column=i<6?i%3+1:(i%2)*4;
            JSONInstrumentDefinition gauge;
            if(i<6)gauge=plane.instruments.get(i);
            else {
                gauge=new JSONInstrumentDefinition();
                gauge.rot=plane.instruments.get(0).rot;
                plane.instruments.add(gauge);
            }
            gauge.pos=new Point3D(.575-.2875*column,.34375-.34375*line,.718125);
            gauge.hudX=72+64*column;
            gauge.hudY=36+67*line;
            gauge.scale=.033f;
            gauge.hudScale=.36f;
        }
    }
    static JSONVehicle plane(String type,String variant){
        AItemPack<?> item=PackParser.getItem("mtsofficialpack",type,variant);
        return item!=null&&item.definition instanceof JSONVehicle?(JSONVehicle)item.definition:null;
    }
}
