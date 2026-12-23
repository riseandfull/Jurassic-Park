package jurassic.utilities.wheel;

import dmillerw.menu.data.click.*;
import dmillerw.menu.data.session.EditSessionData;
import dmillerw.menu.gui.menu.ClickActionScreen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.gui.widget.button.Button;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.item.ItemStack;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraftforge.fml.client.gui.widget.ExtendedButton;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 官方界面用旧动作绘制标签，保存却从另一组静态字段读取。每次打开要绑定本次编辑的值。 */
@Mixin(value=ClickActionScreen.class,remap=false)
abstract class WheelActions {
    @Shadow private static boolean toggle;
    @Shadow private static boolean clipboard;
    @Shadow public static KeyBinding keyBinding;
    @Shadow public static ItemStack item;
    @Shadow private Button keybindToggleButton;
    @Shadow private Button commandClipboardButton;
    @Shadow private ExtendedButton modeCommand,modeKeybinding,modeUseItem,modeCategory;
    @Shadow private TextFieldWidget textCommand,textCategory;
    @Shadow private int mode;
    @Unique private int jurassic$mode=-1;
    @Unique private String jurassic$command,jurassic$category;

    @Inject(method="<init>",at=@At("RETURN"))
    private void jurassic$open(CallbackInfo ci){
        ClickAction.IClickAction saved=EditSessionData.clickAction;
        toggle=saved instanceof ClickActionKey&&((ClickActionKey)saved).toggle;
        clipboard=saved instanceof ClickActionCommand&&((ClickActionCommand)saved).clipboard;
    }
    @Inject(method="func_231160_c_",at=@At("HEAD"))
    private void jurassic$saveInputs(CallbackInfo ci){
        if(textCommand==null)return;
        jurassic$mode=mode;
        jurassic$command=textCommand.func_146179_b();
        jurassic$category=textCategory.func_146179_b();
    }
    @Inject(method="func_231160_c_",at=@At("RETURN"))
    private void jurassic$init(CallbackInfo ci){
        if(jurassic$mode>=0){
            textCommand.func_146180_a(jurassic$command);
            textCategory.func_146180_a(jurassic$category);
            new ExtendedButton[]{modeCommand,modeKeybinding,modeUseItem,modeCategory}[jurassic$mode].func_230930_b_();
        }
        commandClipboardButton.func_238482_a_(new TranslationTextComponent("jurassicutilities.wheel."+(clipboard?"Clipboard":"Send")));
        keybindToggleButton.func_238482_a_(new TranslationTextComponent("jurassicutilities.wheel."+(toggle?"Toggle":"Press")));
    }
    @ModifyConstant(method={"lambda$init$2","lambda$init$4"},require=4,constant={
        @Constant(stringValue="Clipboard"),@Constant(stringValue="Send"),
        @Constant(stringValue="Toggle"),@Constant(stringValue="Press")})
    private String jurassic$button(String source){
        return I18n.func_135052_a("jurassicutilities.wheel."+source);
    }
    @Inject(method="lambda$init$0",at=@At("HEAD"),cancellable=true)
    private void jurassic$confirm(Button button,CallbackInfo ci){
        ClickAction.IClickAction saved=EditSessionData.clickAction;
        if(mode==1&&keyBinding==null){
            if(saved instanceof ClickActionKey)keyBinding=((ClickActionKey)saved).getKeyBinding();
            if(keyBinding==null)ci.cancel();
        }
        if(mode==2&&item.func_190926_b()){
            if(saved instanceof ClickActionUseItem)item=((ClickActionUseItem)saved).stack.func_77946_l();
            if(item.func_190926_b())ci.cancel();
        }
    }
}
