package tn.nightbeam.ras.util;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import tn.nightbeam.ras.config.AttributeData;
import tn.nightbeam.ras.procedures.ReturnAttributeNameGenericProcedure;

import java.util.List;

public final class ItemLockTooltipHelper {
    public enum Style {
        COLORED,
        LEGACY
    }

    private ItemLockTooltipHelper() {}

    public static void appendTooltip(Player player, ItemStack stack, List<Component> tooltip, Style style) {
        if (player == null || stack == null || stack.isEmpty() || tooltip == null) {
            return;
        }
        if (!ItemsLockClientCache.isEnabled() || !ItemsLockClientCache.isShowTooltip()) {
            return;
        }

        for (ItemLockRule rule : ItemLocks.clientRules(ItemLocks.itemKey(stack))) {
            String requirement = rule.describe(resolveAttributeName(rule.attributeId()));
            boolean met = ItemLocks.meets(player, rule);
            if (style == Style.LEGACY) {
                if (!met) {
                    tooltip.add(Component.literal("\u00A74[Requires \u00A7c" + requirement + "\u00A74\uD83D\uDD12]"));
                }
            } else {
                tooltip.add(Component.literal((met ? "\u00A7a" : "\u00A7c") + "Requires " + requirement));
            }
        }
    }

    private static String resolveAttributeName(int attrId) {
        AttributeData data = AttributeManager.getAttributeData(attrId);
        String attrName = (data != null && data.displayName != null && !data.displayName.isEmpty())
                ? data.displayName
                : ReturnAttributeNameGenericProcedure.execute(attrId);
        if (attrName == null || attrName.isEmpty()) {
            attrName = "Attribute " + attrId;
        }
        return attrName;
    }
}
