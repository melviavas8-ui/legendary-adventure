package klodovka.klaifmvp.screen.server;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.multiplayer.ServerSelectionList.Entry;
import net.minecraft.client.gui.screens.multiplayer.ServerSelectionList.LANHeader;
import net.minecraft.network.chat.Component;

public final class ServerGroupHeader extends LANHeader {

    private final Component title;

    public ServerGroupHeader(String var1) {
        this.title = Component.literal(var1);
    }

    @Override
    protected boolean matches(Entry entry) {
        return entry instanceof ServerGroupHeader serverGroupHeader && this.title.equals(serverGroupHeader.title);
    }

    @Override
    public Component getNarration() {
        return this.title;
    }

    @Override
    public void extractContent(GuiGraphicsExtractor guiGraphicsExtractor, int var2, int var3, boolean var4, float var5) {
        Font font = Minecraft.getInstance().font;
        guiGraphicsExtractor.text(font, this.title, this.getContentXMiddle() - font.width(this.title) / 2, this.getContentY() + 12, -1);
    }
}
