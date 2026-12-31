package de.xletxzx.visuals;

/** Smooth Scroll: how Minecraft calls the places that glide, in every version. (GuiGraphics gets its new name from swaps.txt.) */
public final class GlideNames {
    private GlideNames() {}

    private static final String G = "(Lnet/minecraft/client/gui/GuiGraphics;", INV = "Lnet/minecraft/client/gui/screens/inventory/", SLOT = "Lnet/minecraft/world/inventory/Slot;", OFFERS = "Lnet/minecraft/world/item/trading/MerchantOffers;)V";
    //#if MC >= 26.1
    public static final String BG = "extractBackground", SLOTS = "extractSlots", TRADES = "extractContents";
    public static final String BUTTONS = INV + "StonecutterScreen;extractButtons" + G + "IIIII)V", RECIPES = INV + "StonecutterScreen;extractRecipes" + G + "III)V";
    public static final String ONE_SLOT = INV + "AbstractContainerScreen;extractSlot" + G + SLOT + "II)V";
    public static final String SCROLLER = INV + "MerchantScreen;extractScroller" + G + "IIII" + OFFERS;
    //#elif MC >= 1.21.11
    public static final String BG = "renderBg", SLOTS = "renderSlots", TRADES = "renderContents";
    public static final String BUTTONS = INV + "StonecutterScreen;renderButtons" + G + "IIIII)V", RECIPES = INV + "StonecutterScreen;renderRecipes" + G + "III)V";
    public static final String ONE_SLOT = INV + "AbstractContainerScreen;renderSlot" + G + SLOT + "II)V";
    public static final String SCROLLER = INV + "MerchantScreen;renderScroller" + G + "IIII" + OFFERS;
    //#else
    public static final String BG = "renderBg", SLOTS = "renderSlots", TRADES = "render";
    public static final String BUTTONS = INV + "StonecutterScreen;renderButtons" + G + "IIIII)V", RECIPES = INV + "StonecutterScreen;renderRecipes" + G + "III)V";
    public static final String ONE_SLOT = INV + "AbstractContainerScreen;renderSlot" + G + SLOT + ")V";
    public static final String SCROLLER = INV + "MerchantScreen;renderScroller" + G + "II" + OFFERS;
    //#endif

    //#if MC >= 26.4
    public static final String CHAT = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/gui/Font;ILnet/minecraft/client/gui/components/ChatComponent$DisplayMode;Z)V";
    //#elif MC >= 26.1
    public static final String CHAT = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/gui/Font;IIILnet/minecraft/client/gui/components/ChatComponent$DisplayMode;Z)V";
    //#elif MC >= 1.21.11
    public static final String CHAT = "render(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/gui/Font;IIIZZ)V";
    //#else
    public static final String CHAT = "render(Lnet/minecraft/client/gui/GuiGraphics;IIIZ)V";
    //#endif

    //#if MC >= 26.1
    public static final String LINE = "Lnet/minecraft/client/gui/components/ChatComponent$LineConsumer;accept(Lnet/minecraft/client/multiplayer/chat/GuiMessage$Line;IF)V";
    //#else
    public static final String LINE = "Lnet/minecraft/client/gui/components/ChatComponent$LineConsumer;accept(Lnet/minecraft/client/GuiMessage$Line;IF)V";
    //#endif

    //#if MC >= 1.21.6
    public static final String SPRITE = "Lnet/minecraft/client/gui/GuiGraphics;blitSprite(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V";
    //#else
    public static final String SPRITE = "Lnet/minecraft/client/gui/GuiGraphics;blitSprite(Ljava/util/function/Function;Lnet/minecraft/resources/Identifier;IIII)V";
    //#endif
}