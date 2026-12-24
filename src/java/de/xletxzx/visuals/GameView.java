package de.xletxzx.visuals;

import net.minecraft.client.Minecraft;

/** Player faces for the pages (Extras > Link). */
final class GameView {
    private GameView() {}
    static String me() { return Minecraft.getInstance().getUser().getName(); }

    /** Face of a player (skin of the tab list, your own skin also without a server, else a plain head). */
    static void head(String name, int x, int y, int s) {
        net.minecraft.resources.Identifier tex = null;
        try {
            Minecraft mc = Minecraft.getInstance();
            if (mc.getConnection() != null) {
                net.minecraft.client.multiplayer.PlayerInfo p = mc.getConnection().getPlayerInfo(name);
                if (p == null && name.startsWith(".")) p = mc.getConnection().getPlayerInfo(name.substring(1));
                if (p != null) tex = V.skinTexture(p.getSkin());
            }
            if (tex == null && name.equals(me())) {
                String own = Bridge.skinInfo();
                if (own != null) tex = net.minecraft.resources.Identifier.parse(own.substring(0, own.indexOf('|')));
            }
        } catch (Throwable ignored) {}
        if (tex == null) {
            Ui.fill(x, y, s, s, 0xFFB98A6A);
            Ui.fill(x, y, s, Math.max(1, s / 4), 0xFF3B2414);
            int e = Math.max(1, s / 8);
            Ui.fill(x + e, y + s / 2, e * 2, e, 0xFFFFFFFF);
            Ui.fill(x + s - 3 * e, y + s / 2, e * 2, e, 0xFFFFFFFF);
            Ui.fill(x + 2 * e, y + s / 2, e, e, 0xFF4A3A8A);
            Ui.fill(x + s - 3 * e, y + s / 2, e, e, 0xFF4A3A8A);
            return;
        }
        Ui.g.pose().pushMatrix();
        Ui.g.pose().translate(x, y);
        Ui.g.pose().scale(s / 8f, s / 8f);
        Ui.g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, tex, 0, 0, 8, 8, 8, 8, 64, 64);
        Ui.g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, tex, 0, 0, 40, 8, 8, 8, 64, 64);
        Ui.g.pose().popMatrix();
    }
}
