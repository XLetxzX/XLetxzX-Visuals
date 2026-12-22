package de.xletxzx.visuals.mixin;

import de.xletxzx.visuals.NameAnim;
//#if MC >= 26.1
//$$ import net.minecraft.client.multiplayer.chat.GuiMessage;
//#else
import net.minecraft.client.GuiMessage;
//#endif
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Chat: the owner's animated name also moves in the chat, for everybody with the mod. */
@Mixin(GuiMessage.Line.class)
public abstract class GuiMessageLineMixin {
    @Inject(method = "content", at = @At("RETURN"), cancellable = true, require = 0)
    private void xletxzx$animName(CallbackInfoReturnable<FormattedCharSequence> cir) {
        FormattedCharSequence line = cir.getReturnValue(), out = NameAnim.chatLine(line);
        if (out != line) cir.setReturnValue(out);
    }
}