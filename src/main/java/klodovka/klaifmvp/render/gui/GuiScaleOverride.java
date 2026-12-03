package klodovka.klaifmvp.render.gui;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;
import klodovka.klaifmvp.util.UnhookState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.Component;

public final class GuiScaleOverride {

    private static volatile String status = "idle";

    private static long expires;

    private static int applied;

    private static Integer previous;

    private static Integer queued;

    private static final List<WeakReference<AbstractWidget>> widgets = new ArrayList<>();

    private static void updateWidgets() {
        widgets.removeIf(weakReference -> weakReference.get() == null);
        for (WeakReference weakReference2 : widgets) {
            AbstractWidget abstractWidget = (AbstractWidget) weakReference2.get();
            if (abstractWidget != null) {
                abstractWidget.active = !active();
            }
        }
    }

    public static String status() {
        return status;
    }

    public static boolean blocksChange(Object var0, Object var1) {
        return active() && isFpsOption(var0) && !previous.equals(var1);
    }

    public static boolean active() {
        return previous != null;
    }

    public static void tick() {
        Minecraft client = Minecraft.getInstance();
        if (previous != null && !previous.equals(client.options.framerateLimit().get())) {
            client.options.framerateLimit().set(previous);
        }
        updateWidgets();
        if (queued != null) {
            long var1 = System.nanoTime();
            if (var1 >= expires) {
                queued = null;
                status = "expired";
            } else if (client.level != null) {
                int applied2 = queued;
                queued = null;
                apply(applied2);
            }
        }
    }

    private static void apply(int applied2) {
        Minecraft client = Minecraft.getInstance();
        queued = null;
        int previous2 = client.options.framerateLimit().get();
        if (previous != null && applied == applied2) {
            status = "active:" + applied2;
        } else {
            if (previous == null) {
                previous = previous2;
            }
            applied = applied2;
            status = "active:" + applied2;
            updateWidgets();
            if (client.player != null) {
                client.gui.hud.getChat()
                    .addClientSystemMessage(Component.literal("Администратор установил лимит " + applied2 + " FPS. Изменение в настройках заблокировано до перезапуска или отмены администратором."));
            }
        }
    }

    public static void cancel() {
        Minecraft client = Minecraft.getInstance();
        queued = null;
        status = "cancelled";
        if (previous != null) {
            int var1 = previous;
            previous = null;
            client.options.framerateLimit().set(var1);
            if (client.player != null) {
                client.gui.hud.getChat().addClientSystemMessage(Component.literal("Изменение FPS отменено."));
            }
        }
        updateWidgets();
    }

    public static void offer(int queued2) {
        if (queued2 >= 1 && queued2 <= 260 && !UnhookState.isActive()) {
            queued = queued2;
            expires = System.nanoTime() + 60000000000L;
            status = "queued:" + queued2;
            Minecraft client = Minecraft.getInstance();
            if (client.level != null) {
                apply(queued2);
            }
        }
    }

    public static int renderLimit(int var0, boolean var1) {
        if (!active()) {
            return var0;
        } else {
            return var1 ? Math.min(var0, applied) : applied;
        }
    }

    public static void trackWidget(AbstractWidget abstractWidget) {
        widgets.add(new WeakReference<>(abstractWidget));
        abstractWidget.active = !active();
    }

    private GuiScaleOverride() {
    }

    public static boolean isFpsOption(Object var0) {
        Minecraft client = Minecraft.getInstance();
        return client != null && client.options != null && var0 == client.options.framerateLimit();
    }
}
