package jurassic.utilities.wheel;

import dmillerw.menu.data.click.*;
import dmillerw.menu.data.session.EditSessionData;
import dmillerw.menu.gui.ScreenStack;
import dmillerw.menu.data.menu.MenuItem;
import dmillerw.menu.gui.menu.MenuItemScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.gui.widget.button.Button;
import net.minecraft.util.text.TranslationTextComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 保存粘贴、退格等不会触发字符输入事件的编辑。退出时释放 MineMenu 自身的父界面记录。 */
@Mixin(value=MenuItemScreen.class,remap=false)
abstract class WheelEntry {
    @Shadow private TextFieldWidget textTitle;
    @Shadow private Button buttonClickAction;

    @Inject(method="func_231160_c_",at=@At("RETURN"))
    private void jurassic$entry(CallbackInfo ci){
        textTitle.func_212954_a(text->EditSessionData.title=text.trim());
        String type=EditSessionData.clickAction instanceof ClickActionCategory?"Category":
                    EditSessionData.clickAction instanceof ClickActionUseItem?"Use Item":null;
        if(type!=null)buttonClickAction.func_238482_a_(new TranslationTextComponent("jurassicutilities.wheel."+type));
    }
    // 仅改标题或图标时，旧条目和新条目共用同一个动作对象。
    // 原动作的 onRemoved 会反转 toggle/clipboard，只有真的更换动作才调用。
    @Redirect(method="lambda$init$0",at=@At(value="INVOKE",target="Ldmillerw/menu/data/menu/MenuItem;onRemoved()V"))
    private void jurassic$replace(MenuItem old){
        if(old.clickAction!=EditSessionData.clickAction)old.onRemoved();
    }
    @Redirect(method={"lambda$init$0","lambda$init$2"},at=@At(value="INVOKE",
        target="Lnet/minecraft/client/Minecraft;func_147108_a(Lnet/minecraft/client/gui/screen/Screen;)V"),require=2)
    private void jurassic$close(Minecraft mc,Screen screen){
        ScreenStack.pop();
    }
    @Redirect(method="lambda$init$1",at=@At(value="INVOKE",
        target="Lnet/minecraft/client/Minecraft;func_147108_a(Lnet/minecraft/client/gui/screen/Screen;)V"))
    private static void jurassic$cancel(Minecraft mc,Screen screen){
        ScreenStack.pop();
    }
}
