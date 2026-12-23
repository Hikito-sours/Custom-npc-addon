package npcdeath;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public class DeathMenu extends AbstractContainerMenu {
    final NpcDeath.Config config;
    private final Entity npc; // только на сервере

    public DeathMenu(int windowId, Inventory inventory, RegistryFriendlyByteBuf buf) {
        this(windowId, inventory, NpcDeath.Config.CODEC.decode(buf), null);
    }

    DeathMenu(int windowId, Inventory inventory, NpcDeath.Config config, Entity npc) {
        super(NpcDeath.MENU.get(), windowId);
        this.config = config;
        this.npc = npc;
        SimpleContainer crystal = new SimpleContainer(1);
        if (npc != null) {
            crystal.setItem(0, ItemStack.parseOptional(npc.registryAccess(),
                    npc.getPersistentData().getCompound(NpcDeath.CRYSTAL)));
            // сохраняем сразу, чтобы предмет не потерялся и не задвоился
            crystal.addListener(c -> {
                ItemStack stack = c.getItem(0);
                CompoundTag data = npc.getPersistentData();
                if (stack.isEmpty()) data.remove(NpcDeath.CRYSTAL);
                else data.put(NpcDeath.CRYSTAL, stack.save(npc.registryAccess()));
            });
        }
        addSlot(new Slot(crystal, 0, 90, 86) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return isCrystal(stack);
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, 9 + row * 9 + col, 8 + col * 18, 140 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, 8 + col * 18, 198));
        }
    }

    private static boolean isCrystal(ItemStack stack) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return id.getNamespace().equals("customnpcs") && id.getPath().contains("soulstone")
                && !NpcDeath.storedEntity(stack).isEmpty();
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        boolean moved = index == 0
                ? moveItemStackTo(stack, 1, slots.size(), true)
                : isCrystal(stack) && moveItemStackTo(stack, 0, 1, false);
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        return original;
    }

    @Override
    public boolean stillValid(Player player) {
        return npc == null || (!npc.isRemoved() && npc instanceof LivingEntity living
                && !living.isDeadOrDying() && player.distanceTo(npc) < 16);
    }
}
