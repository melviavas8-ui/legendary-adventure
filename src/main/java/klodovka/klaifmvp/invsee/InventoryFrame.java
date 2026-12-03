package klodovka.klaifmvp.invsee;

import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;
import klodovka.klaifmvp.mixin.AbstractContainerMenuAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public record InventoryFrame(Identifier menuType, Component title, List<ItemStack> items, ItemStack carried, int[] data) {

    public static InventoryFrame decode(DataInputStream dataInputStream) throws IOException {
        Minecraft client = Minecraft.getInstance();
        if (client.level == null) {
            throw new IOException("Вы не в игре");
        } else {
            RegistryOps serializationContext = client.level.registryAccess().createSerializationContext(NbtOps.INSTANCE);
            NbtAccounter nbtAccounter = NbtAccounter.create(67108864L);
            Identifier identifier = Identifier.parse(dataInputStream.readUTF());
            Component orThrow = (Component) ComponentSerialization.CODEC.parse(serializationContext, NbtIo.readAnyTag(dataInputStream, nbtAccounter))
                .getOrThrow();
            int var6 = dataInputStream.readInt();
            if (var6 >= 1 && var6 <= 256) {
                ArrayList<ItemStack> stacks = new ArrayList(var6);
                for (int index = 0; index < var6; index++) {
                    stacks.add((ItemStack) ItemStack.OPTIONAL_CODEC.parse(serializationContext, NbtIo.readAnyTag(dataInputStream, nbtAccounter))
                        .getOrThrow());
                }
                ItemStack orThrow2 = (ItemStack) ItemStack.OPTIONAL_CODEC.parse(serializationContext, NbtIo.readAnyTag(dataInputStream, nbtAccounter))
                    .getOrThrow();
                int var9 = dataInputStream.readInt();
                if (var9 >= 0 && var9 <= 128) {
                    int[] values = new int[var9];
                    for (int index2 = 0; index2 < var9; index2++) {
                        values[index2] = dataInputStream.readInt();
                    }
                    if (dataInputStream.available() != 0) {
                        throw new IOException("Лишние данные инвентаря");
                    } else {
                        return new InventoryFrame(identifier, orThrow, stacks, orThrow2, values);
                    }
                } else {
                    throw new IOException("Некорректные данные окна");
                }
            } else {
                throw new IOException("Некорректное число слотов");
            }
        }
    }

    public static byte[] capture(AbstractContainerScreen<?> abstractContainerScreen) throws IOException {
        Minecraft client = Minecraft.getInstance();
        AbstractContainerMenu menu = abstractContainerScreen.getMenu();
        RegistryOps serializationContext = client.level.registryAccess().createSerializationContext(NbtOps.INSTANCE);
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        DataOutputStream dataOutputStream = new DataOutputStream(buffer);
        dataOutputStream.writeByte(0);
        dataOutputStream.writeUTF(BuiltInRegistries.MENU.getKey(menu.getType()).toString());
        NbtIo.writeAnyTag((Tag) ComponentSerialization.CODEC.encodeStart(serializationContext, abstractContainerScreen.getTitle())
            .getOrThrow(), dataOutputStream);
        if (menu.slots.size() > 256) {
            throw new IOException("Слишком много слотов в окне");
        } else {
            dataOutputStream.writeInt(menu.slots.size());
            for (Slot slot : menu.slots) {
                NbtIo.writeAnyTag((Tag) ItemStack.OPTIONAL_CODEC.encodeStart(serializationContext, slot.getItem())
                    .getOrThrow(), dataOutputStream);
            }
            NbtIo.writeAnyTag((Tag) ItemStack.OPTIONAL_CODEC.encodeStart(serializationContext, menu.getCarried())
                .getOrThrow(), dataOutputStream);
            List<DataSlot> dataSlots = ((AbstractContainerMenuAccessor) menu).daamky$invseeData();
            if (dataSlots.size() > 128) {
                throw new IOException("Слишком много данных окна");
            } else {
                dataOutputStream.writeInt(dataSlots.size());
                for (DataSlot dataSlot : dataSlots) {
                    dataOutputStream.writeInt(dataSlot.get());
                }
                if (buffer.size() > 16777216) {
                    throw new IOException("Инвентарь слишком большой");
                } else {
                    return buffer.toByteArray();
                }
            }
        }
    }

    // $VF: Removed empty exception range
    public static byte[] status(int var0, String var1) {
        try {
            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            DataOutputStream dataOutputStream = new DataOutputStream(buffer);
            dataOutputStream.writeByte(var0);
            dataOutputStream.writeUTF(var1);
            return buffer.toByteArray();
        } catch (IOException failure) {
            throw new UncheckedIOException(failure);
        }
    }
}
