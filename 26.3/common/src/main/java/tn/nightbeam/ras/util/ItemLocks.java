package tn.nightbeam.ras.util;

import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import tn.nightbeam.ras.network.PlayerVariables;
import tn.nightbeam.ras.platform.Services;

/**
 * Server-side item lock checks shared by every loader, so use, attack, block break and worn armor all read
 * {@code items_lock.json} the same way (see {@link ItemLockRule} for the entry format).
 */
public final class ItemLocks {
    private static final EquipmentSlot[] ARMOR_SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final ItemLockRule.Index SERVER_RULES = new ItemLockRule.Index();
    private static final ItemLockRule.Index CLIENT_RULES = new ItemLockRule.Index();

    private ItemLocks() {
    }

    public static boolean enabled() {
        return Services.CONFIG.getBooleanValue("ras", "items_lock", "enabled");
    }

    public static String itemKey(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }

    /** Server rules for an item or block id. */
    public static List<ItemLockRule> rules(String key) {
        return SERVER_RULES.rules(ItemLockEntries.itemsList(), key);
    }

    /** Rules the server sent to this client, for tooltips. */
    public static List<ItemLockRule> clientRules(String key) {
        return CLIENT_RULES.rules(ItemsLockClientCache.getItemsList(), key);
    }

    public static boolean meets(Player player, ItemLockRule rule) {
        PlayerVariables vars = Services.PLATFORM.getPlayerVariables(player);
        String key = "attribute_" + rule.attributeId();
        return rule.isMet(vars.attributes.getOrDefault(key, 0.0), vars.attributePoints.getOrDefault(key, 0.0));
    }

    /** True when items_lock is on and the player misses any rule for this item or block id. */
    public static boolean isLocked(Player player, String key) {
        if (player == null || key == null || !enabled()) {
            return false;
        }
        for (ItemLockRule rule : rules(key)) {
            if (!meets(player, rule)) {
                return true;
            }
        }
        return false;
    }

    public static boolean isLocked(Player player, ItemStack stack) {
        return stack != null && !stack.isEmpty() && isLocked(player, itemKey(stack));
    }

    /**
     * Takes locked items out of the armor slots and puts them back in the inventory (or drops them when it is full).
     * Run every few ticks on the server, so armor equipped by shift-click, drag, number keys, right-click,
     * dispensers or commands comes off the same way, and armor whose requirement is lost (respec) too.
     *
     * @return true when something was taken off
     */
    public static boolean removeLockedArmor(Player player) {
        if (player == null || player.level().isClientSide() || !enabled()) {
            return false;
        }
        boolean removed = false;
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            ItemStack worn = player.getItemBySlot(slot);
            if (worn.isEmpty() || !isLocked(player, worn)) {
                continue;
            }
            ItemStack stack = worn.copy();
            player.setItemSlot(slot, ItemStack.EMPTY);
            player.getInventory().add(stack);
            if (!stack.isEmpty()) {
                player.drop(stack, false, net.minecraft.util.Prediction.SERVER_ONLY);
            }
            removed = true;
        }
        return removed;
    }
}
