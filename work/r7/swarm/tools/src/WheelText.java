package jurassic.utilities.wheel;

import dmillerw.menu.gui.menu.*;
import net.minecraft.client.resources.I18n;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** 仅翻译 1.8.7 写在界面代码里的展示常量。玩家标题、指令、分类名和物品标识不经过此处。 */
@Mixin(value={MenuItemScreen.class,ClickActionScreen.class,PickKeyScreen.class,PickIconScreen.class,PickItemScreen.class},remap=false)
abstract class WheelText {
    @ModifyConstant(method={"func_231160_c_","func_230430_a_"},require=1,constant={
        @Constant(stringValue="Delete"),
        @Constant(stringValue="Action"),
        @Constant(stringValue="Command"),
        @Constant(stringValue="Keybind"),
        @Constant(stringValue="Enter a title, then configure using the options below"),
        @Constant(stringValue="Modifying Menu Item #"),
        @Constant(stringValue="Clipboard"),
        @Constant(stringValue="Send"),
        @Constant(stringValue="Select a key"),
        @Constant(stringValue="Toggle"),
        @Constant(stringValue="Press"),
        @Constant(stringValue="Item: "),
        @Constant(stringValue="Select a Slot"),
        @Constant(stringValue="Enter a command"),
        @Constant(stringValue="Pick an item"),
        @Constant(stringValue="Enter a category"),
        @Constant(stringValue="Click Action: Command"),
        @Constant(stringValue="Click Action: KeyBinding"),
        @Constant(stringValue="Click Action: Use Item"),
        @Constant(stringValue="Click Action: Category"),
        @Constant(stringValue="Select an Icon:"),
        @Constant(stringValue="Pick an Item:"),
        @Constant(stringValue="Select a Key:")
    })
    private String jurassic$display(String source){
        return I18n.func_135052_a("jurassicutilities.wheel."+source);
    }
}
