package klodovka.klaifmvp.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.authlib.GameProfile;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Predicate;
import klodovka.klaifmvp.animation.OpenAnimation;
import klodovka.klaifmvp.chat.ChatMessageDeduplicator;
import klodovka.klaifmvp.chat.ChatNameDecorator;
import klodovka.klaifmvp.chat.ChatSenderCache;
import klodovka.klaifmvp.chat.NameProtection;
import klodovka.klaifmvp.module.impl.misc.BpFarmModule;
import klodovka.klaifmvp.module.impl.misc.GodModeModule;
import klodovka.klaifmvp.module.impl.misc.StreamerModeModule;
import klodovka.klaifmvp.module.impl.visual.BetterMinecraftModule;
import klodovka.klaifmvp.util.UnhookState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.client.multiplayer.chat.GuiMessage.Line;
import net.minecraft.client.multiplayer.chat.GuiMessageSource;
import net.minecraft.client.multiplayer.chat.GuiMessageTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MessageSignature;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ChatComponent.class)
public abstract class ChatComponentMixin implements ChatRefreshInvoker {

    @Shadow
    @Final
    private List<GuiMessage> allMessages;

    @Shadow
    private Predicate<GuiMessage> visibleMessageFilter;

    @Shadow
    private int chatScrollbarPos;

    @Unique
    private Map<GuiMessage, Integer> daamky$spamCounts = Map.of();

    @Unique
    private boolean daamky$refreshing;

    @Unique
    private final Map<Component, Component> daamky$originalMessages = new IdentityHashMap<>();

    @Unique
    private final ArrayDeque<Component> daamky$originalOrder = new ArrayDeque<>();

    @Unique
    private final Map<GuiMessage, Long> daamky$messageTimes = new WeakHashMap<>();

    @Shadow
    protected abstract void refreshTrimmedMessages();

    @Shadow
    public abstract void scrollChat(int var1);

    @Override
    public void daamky$refreshUnhookChat(boolean var1) {
        if (var1) {
            this.allMessages.removeIf(guiMessage -> guiMessage.source() == GuiMessageSource.SYSTEM_CLIENT && 
                UnhookState.isClientMessage(this.daamky$originalMessages.getOrDefault(guiMessage.content(), guiMessage.content())));
        }
        for (int index = 0; index < this.allMessages.size(); index++) {
            GuiMessage guiMessage2 = this.allMessages.get(index);
            Component orDefault = this.daamky$originalMessages.getOrDefault(guiMessage2.content(), guiMessage2.content());
            Component text = var1 ? orDefault : NameProtection.protect(orDefault);
            if (text != guiMessage2.content()) {
                if (text != orDefault) {
                    this.daamky$originalMessages.put(text, orDefault);
                    this.daamky$originalOrder.addLast(text);
                }
                this.allMessages.set(index, new GuiMessage(
                    guiMessage2.addedTime(), 
                    text, 
                    guiMessage2.signature(), 
                    guiMessage2.source(), 
                    guiMessage2.tag()));
            }
        }
        while (this.daamky$originalOrder.size() > 256) {
            this.daamky$originalMessages.remove(this.daamky$originalOrder.removeFirst());
        }
        this.refreshTrimmedMessages();
        this.scrollChat(0);
    }

    @WrapMethod(method = "addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/multiplayer/chat/GuiMessageSource;Lnet/minecraft/client/multiplayer/chat/GuiMessageTag;)V")
    private void daamky$addOnClientThread(
        Component text, 
        MessageSignature messageSignature, 
        GuiMessageSource guiMessageSource, 
        GuiMessageTag guiMessageTag, 
        Operation<Void> operation) {
        Minecraft client = Minecraft.getInstance();
        if (!client.isSameThread()) {
            client.execute(() -> operation.call(new Object[] { text, messageSignature, guiMessageSource, guiMessageTag }));
        } else {
            operation.call(new Object[] { text, messageSignature, guiMessageSource, guiMessageTag });
        }
    }

    @WrapMethod(method = "clearMessages")
    private void daamky$clearOnClientThread(boolean var1, Operation<Void> operation) {
        Minecraft client = Minecraft.getInstance();
        if (!client.isSameThread()) {
            client.execute(() -> operation.call(new Object[] { var1 }));
        } else {
            operation.call(new Object[] { var1 });
        }
    }

    @WrapMethod(method = "setVisibleMessageFilter")
    private void daamky$filterOnClientThread(Predicate<GuiMessage> predicate, Operation<Void> operation) {
        Minecraft client = Minecraft.getInstance();
        if (!client.isSameThread()) {
            client.execute(() -> operation.call(new Object[] { predicate }));
        } else {
            operation.call(new Object[] { predicate });
        }
    }

    @WrapMethod(method = { "refreshTrimmedMessages", "rescaleChat" })
    private void daamky$refreshOnClientThread(Operation<Void> operation) {
        Minecraft client = Minecraft.getInstance();
        if (!client.isSameThread()) {
            client.execute(() -> operation.call(new Object[0]));
        } else {
            try {
                operation.call(new Object[0]);
            } finally {
                this.daamky$refreshing = false;
            }
        }
    }

    @Inject(method = "forEachLine", at = @At("HEAD"))
    private void daamky$clampChatScroll(CallbackInfoReturnable<Integer> callback) {
        this.scrollChat(0);
    }

    @Inject(method = "addMessageToQueue", at = @At("TAIL"))
    private void daamky$rememberMessageTime(GuiMessage guiMessage, CallbackInfo callback) {
        this.daamky$messageTimes.put(guiMessage, System.nanoTime());
        if (BetterMinecraftModule.shows("Убрать спам")) {
            this.daamky$spamCounts = ChatMessageDeduplicator.build(this.allMessages, text -> this.daamky$originalMessages.getOrDefault(text, text), this.visibleMessageFilter);
            if (this.daamky$spamCounts.getOrDefault(guiMessage, 1) <= 1 && this.allMessages.size() < 100) {
                return;
            }
            int chatScrollbarPos = this.chatScrollbarPos;
            this.refreshTrimmedMessages();
            this.chatScrollbarPos = chatScrollbarPos;
            this.scrollChat(0);
        }
    }

    @Inject(method = "refreshTrimmedMessages", at = @At("HEAD"))
    private void daamky$prepareGroups(CallbackInfo callback) {
        this.daamky$refreshing = true;
        this.daamky$spamCounts = BetterMinecraftModule.shows("Убрать спам") ? ChatMessageDeduplicator.build(this.allMessages, text -> this.daamky$originalMessages.getOrDefault(text, text), this.visibleMessageFilter) : Map.of();
    }

    @Inject(method = "refreshTrimmedMessages", at = @At("TAIL"))
    private void daamky$groupsRefreshed(CallbackInfo callback) {
        this.daamky$refreshing = false;
    }

    @Inject(method = "addMessageToDisplayQueue", at = @At("HEAD"), cancellable = true)
    private void daamky$skipRepeatedDisplay(GuiMessage guiMessage, CallbackInfo callback) {
        if (this.daamky$refreshing && this.daamky$spamCounts.getOrDefault(guiMessage, 1) == 0) {
            callback.cancel();
        }
    }

    @Inject(method = "clearMessages", at = @At("HEAD"))
    private void daamky$clearDecorations(boolean var1, CallbackInfo callback) {
        this.daamky$originalMessages.clear();
        this.daamky$originalOrder.clear();
        this.daamky$messageTimes.clear();
        this.daamky$spamCounts = Map.of();
        ChatSenderCache.clear();
    }

    @WrapOperation(method = "addMessageToDisplayQueue", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/chat/GuiMessage;splitLines(Lnet/minecraft/client/gui/Font;I)Ljava/util/List;"))
    private List<FormattedCharSequence> daamky$decorateChat(GuiMessage guiMessage, Font font, int var3, Operation<List<FormattedCharSequence>> operation) {
        boolean var5 = BetterMinecraftModule.shows("Отображать головы");
        boolean var6 = BetterMinecraftModule.shows("/invsee в чате");
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        int orDefault = this.daamky$spamCounts.getOrDefault(guiMessage, 1);
        if (!var5 && !var6 && orDefault <= 1) {
            return (List<FormattedCharSequence>) operation.call(new Object[] { guiMessage, font, var3 });
        } else {
            HashMap map = new HashMap();
            if (connection != null && (var5 || var6)) {
                for (PlayerInfo playerInfo : connection.getOnlinePlayers()) {
                    GameProfile profile = playerInfo.getProfile();
                    map.put(profile.name().toLowerCase(Locale.ROOT), profile);
                }
            }
            Component orDefault2 = this.daamky$originalMessages.getOrDefault(guiMessage.content(), guiMessage.content());
            Component text = guiMessage.source() == GuiMessageSource.SYSTEM_CLIENT ? orDefault2 : ChatNameDecorator.decorate(
                orDefault2, 
                var1x -> (GameProfile) map.get(var1x.toLowerCase(Locale.ROOT)), 
                ChatSenderCache.get(orDefault2), 
                var5, 
                var6);
            Component text2 = ChatMessageDeduplicator.withCount(text, orDefault);
            if (text2 == orDefault2) {
                return (List<FormattedCharSequence>) operation.call(new Object[] { guiMessage, font, var3 });
            } else {
                GuiMessage guiMessage2 = new GuiMessage(
                    guiMessage.addedTime(), 
                    NameProtection.protect(text2), 
                    guiMessage.signature(), 
                    guiMessage.source(), 
                    guiMessage.tag());
                return (List<FormattedCharSequence>) operation.call(new Object[] { guiMessage2, font, var3 });
            }
        }
    }

    @ModifyExpressionValue(method = "forEachLine", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/ChatComponent$AlphaCalculator;calculate(Lnet/minecraft/client/multiplayer/chat/GuiMessage$Line;)F"))
    private float daamky$fadeMessage(float var1, @Local Line line) {
        if (!BetterMinecraftModule.animates("Сообщения в чат")) {
            return var1;
        } else {
            Long var3 = this.daamky$messageTimes.get(line.parent());
            return var3 == null ? var1 : var1 * Math.max(0.05F, OpenAnimation.progress(var3, System.nanoTime()));
        }
    }

    @Inject(method = "addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/multiplayer/chat/GuiMessageSource;Lnet/minecraft/client/multiplayer/chat/GuiMessageTag;)V", at = @At("HEAD"), cancellable = true)
    private void hideGodModeWarpMessages(
        Component text, 
        MessageSignature messageSignature, 
        GuiMessageSource guiMessageSource, 
        GuiMessageTag guiMessageTag, 
        CallbackInfo callback) {
        if (UnhookState.isActive() && guiMessageSource == GuiMessageSource.SYSTEM_CLIENT && UnhookState.isClientMessage(text)) {
            callback.cancel();
        } else {
            if (messageSignature == null && GodModeModule.shouldHideChat(text)) {
                callback.cancel();
            }
        }
    }

    @ModifyVariable(method = "addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/multiplayer/chat/GuiMessageSource;Lnet/minecraft/client/multiplayer/chat/GuiMessageTag;)V", at = @At("HEAD"), ordinal = 0, argsOnly = true)
    private Component protectMessage(Component text) {
        GameProfile gameProfile = ChatSenderCache.get(text);
        if (text != null) {
            BpFarmModule.onChatMessage(text.getString());
        }
        Component text2 = StreamerModeModule.filterOwnChat(text);
        ChatSenderCache.remember(text2, gameProfile);
        Component text3 = NameProtection.protect(text2);
        if (text2 != null && text3 != text2) {
            this.daamky$originalMessages.put(text3, text2);
            this.daamky$originalOrder.addLast(text3);
            while (this.daamky$originalOrder.size() > 256) {
                this.daamky$originalMessages.remove(this.daamky$originalOrder.removeFirst());
            }
        }
        return text3;
    }
}
