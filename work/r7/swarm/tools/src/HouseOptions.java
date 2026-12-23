package jurassic.utilities;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.wuest.prefab.Prefab;
import com.wuest.prefab.config.ServerModConfiguration;
import com.wuest.prefab.events.ClientEventHandler;
import com.wuest.prefab.structures.gui.GuiStartHouseChooser;
import java.util.function.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.button.Button;
import net.minecraft.util.text.StringTextComponent;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import jurassic.utilities.ClassicUtilities.Design;
import static jurassic.utilities.ClassicUtilities.Design.*;

@Mod.EventBusSubscriber(modid=ClassicUtilities.ID,value=Dist.CLIENT)
public final class HouseOptions extends Screen {
    private static final String[] WOOD={"橡木","云杉","白桦","丛林木","金合欢","深色橡木"};
    private static final String[] STONE={"石砖","红砖","砂岩"};
    private static final String[] FACING={"南","西","北","东"};
    private final GuiStartHouseChooser parent;
    final Design d=new Design();
    private final ServerModConfiguration cfg=Prefab.proxy.getServerConfiguration();
    private final boolean first=Minecraft.func_71410_x().field_71439_g.func_184812_l_()||!ClientEventHandler.playerConfig.builtStarterHouse;
    private Button supplies;
    HouseOptions(GuiStartHouseChooser parent){
        super(text("自定义初始房"));
        this.parent=parent;
    }
    static StringTextComponent text(String s){return new StringTextComponent(s);}
    @SubscribeEvent public static void attach(GuiScreenEvent.InitGuiEvent.Post e){
        if(!(e.getGui() instanceof GuiStartHouseChooser))return;
        GuiStartHouseChooser base=(GuiStartHouseChooser)e.getGui();
        e.addWidget(new Button(base.field_230708_k_/2-65,Math.min(base.field_230709_l_-21,base.field_230709_l_/2+88),130,19,
            text("经典自定义房屋"),b->Minecraft.func_71410_x().func_147108_a(new HouseOptions(base))));
    }
    Button button(int x,int y,int width,String name,Button.IPressable action){
        return func_230480_a_(new Button(x,y,width,19,text(name),action));
    }
    void cycle(int x,int y,int span,Supplier<String> label,Runnable change){
        button(x,y,span,label.get(),button->{
            change.run();
            button.func_238482_a_(text(label.get()));
        });
    }
    int advance(int value,int n){return (value+(Screen.func_231173_s_()?n-1:1))%n;}
    void option(int x,int y,String name,int bit,boolean allowed){
        if(!allowed)d.flags&=~bit;
        Supplier<String> label=()->name+(d.has(bit)?"  §a开":"  §7关");
        Button b=button(x,y,74,label.get(),btn->{
            d.flags^=bit;
            btn.func_238482_a_(text(label.get()));
            if(bit==CHEST)supplies.field_230693_o_=stockAllowed();
        });
        b.field_230693_o_=allowed;
        if(bit==STOCK){supplies=b;b.field_230693_o_=stockAllowed();}
    }
    boolean stockAllowed(){return first&&cfg.addChestContents&&cfg.addChests&&d.has(CHEST);}
    @Override protected void func_231160_c_(){
        int x=field_230708_k_/2-154,y=field_230709_l_/2-108;
        cycle(x,y+32,100,()->"宽度  "+d.width,()->d.width=5+advance(d.width-5,12));
        cycle(x+104,y+32,100,()->"进深  "+d.depth,()->d.depth=5+advance(d.depth-5,12));
        cycle(x+208,y+32,100,()->"朝向  "+FACING[d.front],()->d.front=advance(d.front,4));
        cycle(x,y+55,100,()->"木墙  "+WOOD[d.wood],()->d.wood=advance(d.wood,6));
        cycle(x+104,y+55,100,()->"地板  "+STONE[d.stone],()->d.stone=advance(d.stone,3));
        cycle(x+208,y+55,100,()->"屋顶  "+STONE[d.roof],()->d.roof=advance(d.roof,3));
        option(x,y+95,"火把",LIGHT,cfg.addTorches);
        option(x+78,y+95,"床",BED,cfg.addBed);
        option(x+156,y+95,"工作台",BENCH,cfg.addCraftingTable||cfg.addFurnace);
        option(x+234,y+95,"平顶",FLAT,true);
        option(x,y+118,"箱子",CHEST,cfg.addChests);
        option(x+78,y+118,"物资",STOCK,first&&cfg.addChestContents);
        option(x+156,y+118,"农田",FARM,cfg.allowWaterInNonOverworldDimensions||
            field_230706_i_.field_71441_e.func_234923_W_()==net.minecraft.world.World.field_234918_g_);
        option(x+234,y+118,"矿井",MINE,cfg.addMineshaft&&parent.pos!=null&&parent.pos.func_177956_o()>15);
        button(x,y+186,148,"返回新版图纸",btn->func_231175_as__());
        button(x+160,y+186,148,"建造并消耗图纸",btn->{
            ClassicUtilities.CHANNEL.sendToServer(d);
            field_230706_i_.func_147108_a(null);
        });
    }
    @Override public void func_231175_as__(){field_230706_i_.func_147108_a(parent);}
    @Override public void func_230430_a_(MatrixStack m,int mx,int my,float partial){
        func_230446_a_(m);
        int x=field_230708_k_/2,y=field_230709_l_/2-108;
        func_238467_a_(m,x-159,y-5,x+159,y+211,0xe5181a22);
        func_238467_a_(m,x-159,y-5,x+159,y-3,0xffd7ad68);
        func_238471_a_(m,field_230712_o_,"自定义初始房",x,y+4,0xffda92);
        func_238471_a_(m,field_230712_o_,"点击切换，按住 Shift 反向选择",x,y+18,0xc8cfda);
        func_238471_a_(m,field_230712_o_,"室内与配套",x,y+80,0xffda92);
        func_238471_a_(m,field_230712_o_,"外墙占地 "+(d.width+2)+" × "+(d.depth+2)+" 格"+(d.has(FARM)?"，门前另留 5 格":"")+(d.has(MINE)?"，矿井至 Y=11":""),x,y+145,0xdbe9ef);
        func_238471_a_(m,field_230712_o_,"将替换范围内的普通方块。遇到容器或保护区会取消。",x,y+158,0xf6c6a0);
        func_238471_a_(m,field_230712_o_,first?"工作台选项包含熔炉，按服务器设置生成。":"已建过初始房，生存模式不会再次赠送物资。",x,y+171,0xb9c3cf);
        super.func_230430_a_(m,mx,my,partial);
    }
}
