package klodovka.klaifmvp.util;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import klodovka.klaifmvp.chat.ChatMessages;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.GameTickEvent;
import klodovka.klaifmvp.event.client.ShutdownEvent;
import klodovka.klaifmvp.event.screen.ScreenCloseEvent;
import klodovka.klaifmvp.server.item.DonorItemCatalog;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponentPatch.SplitResult;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.component.TypedDataComponent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.component.ItemLore;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class NbtCapture {

    public static final NbtCapture INSTANCE = new NbtCapture();

    private int snapshotCount;

    private boolean capturing;

    private static final Logger LOGGER = LoggerFactory.getLogger(NbtCapture.class);

    private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create();

    public static final String OUTPUT_FILE = "daamky-nbt-parser.jsonl";

    private String dumpedFingerprint;

    private int dirtyTicks;

    private String observedFingerprint;

    private String lastError;

    private Screen trackedScreen;

    private int stableTicks;

    private static final int MAX_DIRTY_TICKS = 20;

    private static final int STABLE_TICKS = 2;

    private static final int SCHEMA_VERSION = 1;

    private Path outputPath;

    private boolean fail(String var1, Exception failure) {
        this.lastError = var1 + ": " + failure.getMessage();
        LOGGER.error(var1, failure);
        return false;
    }

    // $VF: Removed empty exception range
    public boolean start(Minecraft client) {
        Path outputPath = this.resolveOutputPath(client);
        try {
            Files.createDirectories(outputPath.getParent());
            Files.writeString(outputPath, "", StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
            this.outputPath = outputPath;
            this.capturing = true;
            this.snapshotCount = 0;
            this.lastError = null;
            this.resetTrackedScreen();
            this.writeRecord(this.sessionRecord("session_start", client));
            return true;
        } catch (IOException failure) {
            return this.fail("Unable to start NBT parser", failure);
        }
    }

    public String getLastError() {
        return this.lastError;
    }

    private JsonArray resolvedComponentIds(ItemStack stack) {
        ArrayList<String> list = new ArrayList<>(stack.getComponents().size());
        for (TypedDataComponent typedDataComponent : stack.getComponents()) {
            list.add(this.componentId(typedDataComponent.type()));
        }
        list.sort(String::compareTo);
        return this.strings(list);
    }

    private JsonObject baseRecord(String var1) {
        JsonObject json = new JsonObject();
        json.addProperty("type", var1);
        json.addProperty("captured_at", Instant.now().toString());
        return json;
    }

    // $VF: Removed empty exception range
    public boolean clear(Minecraft client) {
        Path outputPath = this.resolveOutputPath(client);
        try {
            Files.createDirectories(outputPath.getParent());
            Files.writeString(outputPath, "", StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
            this.outputPath = outputPath;
            this.snapshotCount = 0;
            this.lastError = null;
            this.resetTrackedScreen();
            if (this.capturing) {
                this.writeRecord(this.sessionRecord("session_start", client));
            }
            return true;
        } catch (IOException failure) {
            return this.fail("Unable to clear NBT parser log", failure);
        }
    }

    private void appendStackFingerprint(StringBuilder textBuilder, ItemStack stack) {
        if (stack != null && !stack.isEmpty()) {
            textBuilder.append(stack.getCount()).append(':').append(ItemStack.hashItemAndComponents(stack));
        } else {
            textBuilder.append('0');
        }
    }

    private void dumpSnapshot(Minecraft client, AbstractContainerScreen<?> abstractContainerScreen, String var3) throws IOException {
        Object var4 = client.level == null ? RegistryAccess.EMPTY : client.level.registryAccess();
        RegistryOps registryOps = RegistryOps.create(JsonOps.INSTANCE, (Provider) var4);
        RegistryOps registryOps2 = RegistryOps.create(NbtOps.INSTANCE, (Provider) var4);
        ArrayList list = new ArrayList();
        AbstractContainerMenu menu = abstractContainerScreen.getMenu();
        JsonObject json = this.baseRecord("screen_snapshot");
        json.addProperty("sequence", ++this.snapshotCount);
        json.addProperty("reason", var3);
        json.addProperty("screen_class", abstractContainerScreen.getClass().getName());
        json.addProperty("title", abstractContainerScreen.getTitle().getString());
        json.add("title_json", this.encodeComponent(abstractContainerScreen.getTitle(), registryOps, list));
        json.addProperty("menu_class", menu.getClass().getName());
        json.addProperty("menu_type", this.menuTypeId(menu));
        json.addProperty("container_id", menu.containerId);
        json.addProperty("state_id", menu.getStateId());
        json.addProperty("slot_count", menu.slots.size());
        int var10 = 0;
        JsonArray array = new JsonArray();
        for (int index = 0; index < menu.slots.size(); index++) {
            Slot slot = menu.slots.get(index);
            if (slot.hasItem()) {
                var10++;
            }
            array.add(this.encodeSlot(index, slot, registryOps, registryOps2));
        }
        json.addProperty("occupied_slot_count", var10);
        json.add("slots", array);
        ItemStack carried = menu.getCarried();
        if (carried != null && !carried.isEmpty()) {
            json.add("carried", this.encodeItem(carried, registryOps, registryOps2));
        } else {
            json.add("carried", JsonNull.INSTANCE);
        }
        if (!list.isEmpty()) {
            json.add("serialization_errors", this.strings(list));
        }
        this.writeRecord(json);
        this.dumpedFingerprint = this.fingerprint(abstractContainerScreen);
        this.observedFingerprint = this.dumpedFingerprint;
        this.stableTicks = 0;
        this.dirtyTicks = 0;
    }

    private String componentId(DataComponentType<?> dataComponentType) {
        Identifier key = BuiltInRegistries.DATA_COMPONENT_TYPE.getKey(dataComponentType);
        return key == null ? "unregistered@" + Integer.toHexString(System.identityHashCode(dataComponentType)) : key.toString();
    }

    public boolean captureNow(Minecraft client) {
        if (!this.capturing) {
            this.lastError = "NBT parser is not running";
            return false;
        } else if (client.gui.screen() instanceof AbstractContainerScreen abstractContainerScreen) {
            try {
                this.track(abstractContainerScreen);
                this.dumpSnapshot(client, abstractContainerScreen, "manual");
                return true;
            } catch (Exception failure) {
                return this.failAndStop("Unable to capture container screen", failure);
            }
        } else {
            this.lastError = "No container screen is currently open";
            return false;
        }
    }

    private void resetTrackedScreen() {
        this.trackedScreen = null;
        this.observedFingerprint = null;
        this.dumpedFingerprint = null;
        this.stableTicks = 0;
        this.dirtyTicks = 0;
    }

    private String menuTypeId(AbstractContainerMenu abstractContainerMenu) {
        if (abstractContainerMenu.getType() == null) {
            return "unregistered";
        } else {
            Identifier key = BuiltInRegistries.MENU.getKey(abstractContainerMenu.getType());
            return key == null ? "unregistered" : key.toString();
        }
    }

    private String fingerprint(AbstractContainerScreen<?> abstractContainerScreen) {
        AbstractContainerMenu menu = abstractContainerScreen.getMenu();
        StringBuilder textBuilder = new StringBuilder(64 + menu.slots.size() * 16);
        textBuilder.append(abstractContainerScreen.getClass()
            .getName())
            .append('\u0000')
            .append(abstractContainerScreen.getTitle()
            .getString())
            .append('\u0000')
            .append(menu.getClass()
            .getName());
        for (int index = 0; index < menu.slots.size(); index++) {
            ItemStack item = menu.slots.get(index).getItem();
            textBuilder.append('|').append(index).append(':');
            this.appendStackFingerprint(textBuilder, item);
        }
        textBuilder.append("|carried:");
        this.appendStackFingerprint(textBuilder, menu.getCarried());
        return textBuilder.toString();
    }

    private JsonArray strings(List<String> list) {
        JsonArray array = new JsonArray();
        list.forEach(array::add);
        return array;
    }

    private JsonObject encodeSlot(int var1, Slot slot, RegistryOps<JsonElement> registryOps, RegistryOps<Tag> registryOps2) {
        JsonObject json = new JsonObject();
        json.addProperty("menu_index", var1);
        json.addProperty("container_slot", slot.getContainerSlot());
        json.addProperty("x", slot.x);
        json.addProperty("y", slot.y);
        json.addProperty("container_class", slot.container.getClass().getName());
        json.addProperty("active", slot.isActive());
        json.addProperty("fake", slot.isFake());
        ItemStack item = slot.getItem();
        boolean var7 = item == null || item.isEmpty();
        json.addProperty("empty", var7);
        if (!var7) {
            try {
                json.add("item", this.encodeItem(item, registryOps, registryOps2));
            } catch (RuntimeException failure) {
                JsonObject json2 = new JsonObject();
                json2.addProperty("item_id", this.itemId(item));
                json2.addProperty("count", item.getCount());
                json2.addProperty("error", failure.toString());
                json.add("item", json2);
            }
        }
        return json;
    }

    public boolean isCapturing() {
        return this.capturing;
    }

    private NbtCapture() {
    }

    public int getSnapshotCount() {
        return this.snapshotCount;
    }

    private JsonArray encodeEnchantments(ItemStack stack) {
        JsonArray array = new JsonArray();
        stack.getEnchantments()
            .entrySet()
            .stream()
            .sorted(Comparator.comparing(entry -> this.holderId((Holder<?>) entry.getKey())))
            .forEach(entry2 -> {
            JsonObject json = new JsonObject();
            json.addProperty("id", this.holderId((Holder<?>) entry2.getKey()));
            json.addProperty("level", entry2.getIntValue());
            array.add(json);
        });
        return array;
    }

    private String itemId(ItemStack stack) {
        Identifier key = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return key == null ? "unregistered" : key.toString();
    }

    // $VF: Removed empty exception range
    public boolean stop(Minecraft client) {
        if (!this.capturing) {
            this.lastError = "NBT parser is not running";
            return false;
        } else {
            try {
                JsonObject json = this.sessionRecord("session_end", client);
                json.addProperty("snapshots", this.snapshotCount);
                this.writeRecord(json);
                this.capturing = false;
                this.resetTrackedScreen();
                return true;
            } catch (IOException failure) {
                this.capturing = false;
                return this.fail("Unable to finish NBT parser log", failure);
            }
        }
    }

    private JsonElement encodeComponent(Component text, RegistryOps<JsonElement> registryOps, List<String> list) {
        return this.valueOrFallback(ComponentSerialization.CODEC.encodeStart(registryOps, text), list, new JsonPrimitive(text.getString()));
    }

    private Path resolveOutputPath(Minecraft client) {
        return client.gameDirectory.toPath().resolve("logs").resolve("daamky-nbt-parser.jsonl");
    }

    private void track(AbstractContainerScreen<?> trackedScreen) {
        if (trackedScreen != this.trackedScreen) {
            this.trackedScreen = trackedScreen;
            this.observedFingerprint = null;
            this.dumpedFingerprint = null;
            this.stableTicks = 0;
            this.dirtyTicks = 0;
        }
    }

    private JsonObject encodeItem(ItemStack stack, RegistryOps<JsonElement> registryOps, RegistryOps<Tag> registryOps2) {
        ArrayList list = new ArrayList();
        JsonObject json = new JsonObject();
        json.addProperty("item_id", this.itemId(stack));
        json.addProperty("item_class", stack.getItem().getClass().getName());
        json.addProperty("count", stack.getCount());
        json.addProperty("hover_name", stack.getHoverName().getString());
        json.add("hover_name_json", this.encodeComponent(stack.getHoverName(), registryOps, list));
        json.addProperty("item_name", stack.getItemName().getString());
        json.add("item_name_json", this.encodeComponent(stack.getItemName(), registryOps, list));
        json.addProperty("foil", stack.hasFoil());
        json.addProperty("damageable", stack.isDamageableItem());
        if (stack.isDamageableItem()) {
            json.addProperty("damage", stack.getDamageValue());
            json.addProperty("max_damage", stack.getMaxDamage());
        }
        json.addProperty("component_patch_size", stack.getComponentsPatch().size());
        json.add("component_patch", this.encodeComponentPatch(stack.getComponentsPatch(), registryOps, list));
        json.add("resolved_component_ids", this.resolvedComponentIds(stack));
        json.add("lore", this.encodeLore(stack, registryOps, list));
        json.add("enchantments", this.encodeEnchantments(stack));
        json.add("potion", this.encodePotion(stack));
        DonorItemCatalog.findAny(stack).ifPresent(donItem -> {
            JsonObject json2 = new JsonObject();
            json2.addProperty("server", donItem.server().name());
            json2.addProperty("category", donItem.category().name());
            json2.addProperty("enum", ((Enum) donItem).name());
            json2.addProperty("display_name", donItem.displayName());
            json.add("don_item", json2);
        });
        json.add("stack_json", this.valueOrFallback(ItemStack.CODEC.encodeStart(registryOps, stack), list, new JsonPrimitive(stack.toString())));
        Tag tag = this.valueOrFallback(ItemStack.CODEC.encodeStart(registryOps2, stack), list, null);
        json.addProperty("stack_snbt", tag == null ? stack.toString() : tag.toString());
        if (!list.isEmpty()) {
            json.add("serialization_errors", this.strings(list));
        }
        return json;
    }

    private JsonObject encodeComponentPatch(DataComponentPatch dataComponentPatch, RegistryOps<JsonElement> registryOps, List<String> list) {
        SplitResult splitResult = dataComponentPatch.split();
        ArrayList<java.util.Map.Entry> entries = new ArrayList(dataComponentPatch.size());
        for (TypedDataComponent typedDataComponent : splitResult.added()) {
            entries.add(Map.entry(typedDataComponent.type(), Optional.of(typedDataComponent.value())));
        }
        for (DataComponentType dataComponentType : splitResult.removed()) {
            entries.add(Map.entry(dataComponentType, Optional.empty()));
        }
        entries.sort(Comparator.comparing(entry -> this.componentId((DataComponentType<?>) entry.getKey())));
        JsonObject json = new JsonObject();
        for (java.util.Map.Entry entry2 : entries) {
            String var9 = this.componentId((DataComponentType<?>) entry2.getKey());
            if (((Optional) entry2.getValue()).isEmpty()) {
                json.add(var9, JsonNull.INSTANCE);
            } else {
                TypedDataComponent unchecked = TypedDataComponent.createUnchecked((DataComponentType) entry2.getKey(), ((Optional) entry2.getValue()).get());
                json.add(var9, this.valueOrFallback(unchecked.encodeValue(registryOps), list, new JsonPrimitive(String.valueOf(((Optional) entry2.getValue()).get()))));
            }
        }
        return json;
    }

    private JsonElement encodePotion(ItemStack stack) {
        PotionContents potionContents = stack.get(DataComponents.POTION_CONTENTS);
        if (potionContents == null) {
            return JsonNull.INSTANCE;
        } else {
            JsonObject json = new JsonObject();
            potionContents.potion()
                .ifPresentOrElse(holder -> json.addProperty("base_potion", this.holderId((Holder<?>) holder)), () -> json.add("base_potion", JsonNull.INSTANCE));
            potionContents.customColor()
                .ifPresentOrElse(var1x -> json.addProperty("custom_color", var1x), () -> json.add("custom_color", JsonNull.INSTANCE));
            potionContents.customName()
                .ifPresentOrElse(var1x -> json.addProperty("custom_name", var1x), () -> json.add("custom_name", JsonNull.INSTANCE));
            JsonArray array = new JsonArray();
            for (MobEffectInstance mobEffectInstance : potionContents.getAllEffects()) {
                JsonObject json2 = new JsonObject();
                json2.addProperty("id", this.holderId(mobEffectInstance.getEffect()));
                json2.addProperty("description_id", mobEffectInstance.getDescriptionId());
                json2.addProperty("amplifier", mobEffectInstance.getAmplifier());
                json2.addProperty("level", mobEffectInstance.getAmplifier() + 1);
                json2.addProperty("duration_ticks", mobEffectInstance.getDuration());
                json2.addProperty("infinite", mobEffectInstance.isInfiniteDuration());
                json2.addProperty("ambient", mobEffectInstance.isAmbient());
                json2.addProperty("visible", mobEffectInstance.isVisible());
                array.add(json2);
            }
            json.add("effects", array);
            return json;
        }
    }

    private JsonObject sessionRecord(String var1, Minecraft client) {
        JsonObject json = this.baseRecord(var1);
        json.addProperty("schema_version", 1);
        json.addProperty("minecraft_version", SharedConstants.getCurrentVersion().name());
        json.addProperty("output_file", "daamky-nbt-parser.jsonl");
        ServerData currentServer = client.getCurrentServer();
        if (currentServer != null) {
            json.addProperty("server_name", currentServer.name);
            json.addProperty("server_address", currentServer.ip);
        }
        return json;
    }

    // $VF: Removed empty exception range
    @Subscribe
    public void onShutdown(ShutdownEvent event) {
        if (this.capturing) {
            try {
                JsonObject json = this.sessionRecord("session_end", event.getClient());
                json.addProperty("snapshots", this.snapshotCount);
                json.addProperty("reason", "client_shutdown");
                this.writeRecord(json);
            } catch (IOException failure) {
                LOGGER.error("Unable to finish NBT parser log during shutdown", failure);
            } finally {
                this.capturing = false;
            }
        }
    }

    private <T> T valueOrFallback(DataResult<T> dataResult, List<String> list, T var3) {
        return (T) dataResult.resultOrPartial(list::add).orElse(var3);
    }

    private boolean failAndStop(String var1, Exception failure) {
        this.capturing = false;
        return this.fail(var1, failure);
    }

    private JsonArray encodeLore(ItemStack stack, RegistryOps<JsonElement> registryOps, List<String> list) {
        JsonArray array = new JsonArray();
        ItemLore itemLore = stack.get(DataComponents.LORE);
        if (itemLore == null) {
            return array;
        } else {
            var texts = itemLore.styledLines();
            for (int index = 0; index < texts.size(); index++) {
                Component text = (Component) texts.get(index);
                JsonObject json = new JsonObject();
                json.addProperty("index", index);
                json.addProperty("text", text.getString());
                json.add("json", this.encodeComponent(text, registryOps, list));
                array.add(json);
            }
            return array;
        }
    }

    private String holderId(Holder<?> holder) {
        return holder.unwrapKey().map(resourceKey -> resourceKey.identifier().toString()).orElseGet(() -> "direct:" + holder.value());
    }

    // $VF: Removed empty exception range
    @Subscribe
    public void onScreenClose(ScreenCloseEvent event) {
        if (this.capturing && 
            event.getScreen() instanceof AbstractContainerScreen abstractContainerScreen && 
            abstractContainerScreen == this.trackedScreen) {
            try {
                String observedFingerprint = this.fingerprint(abstractContainerScreen);
                if (!Objects.equals(observedFingerprint, this.dumpedFingerprint)) {
                    this.observedFingerprint = observedFingerprint;
                    this.dumpSnapshot(event.getClient(), abstractContainerScreen, "screen_close");
                }
            } catch (Exception failure) {
                this.failAndStop("NBT parser stopped while saving the closing screen", failure);
                ChatMessages.error("NBT parser stopped  •  " + this.lastError);
            } finally {
                this.resetTrackedScreen();
            }
        }
    }

    @Subscribe
    public void onTick(GameTickEvent event) {
        if (this.capturing) {
            if (event.getClient().gui.screen() instanceof AbstractContainerScreen abstractContainerScreen) {
                try {
                    this.track(abstractContainerScreen);
                    String observedFingerprint = this.fingerprint(abstractContainerScreen);
                    if (Objects.equals(observedFingerprint, this.observedFingerprint)) {
                        this.stableTicks++;
                    } else {
                        this.observedFingerprint = observedFingerprint;
                        this.stableTicks = 0;
                    }
                    if (Objects.equals(observedFingerprint, this.dumpedFingerprint)) {
                        this.dirtyTicks = 0;
                        return;
                    }
                    this.dirtyTicks++;
                    if (this.stableTicks >= 2 || this.dirtyTicks >= 20) {
                        this.dumpSnapshot(event.getClient(), abstractContainerScreen, this.stableTicks >= 2 ? "stable" : "timeout");
                    }
                } catch (Exception failure) {
                    this.failAndStop("NBT parser stopped after a capture error", failure);
                    ChatMessages.error("NBT parser stopped  •  " + this.lastError);
                }
            } else {
                this.resetTrackedScreen();
            }
        }
    }

    private void writeRecord(JsonObject json) throws IOException {
        if (this.outputPath == null) {
            throw new IOException("Output path is not initialized");
        } else {
            Files.writeString(
                this.outputPath, 
                GSON.toJson(json) + System.lineSeparator(), 
                StandardCharsets.UTF_8, 
                StandardOpenOption.CREATE, 
                StandardOpenOption.APPEND);
        }
    }

    public Path getOutputPath(Minecraft client) {
        return this.outputPath == null ? this.resolveOutputPath(client) : this.outputPath;
    }
}
