package tn.nightbeam.ras.util;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import tn.nightbeam.ras.platform.Services;

public final class RasPermissions {
    public static final String RESPEC_SELF = "rpg_attribute_system.respec.self";
    public static final String RESPEC_OTHER = "rpg_attribute_system.respec.other";
    public static final String TEMPLATE_APPLY = "rpg_attribute_system.template.apply";
    public static final String TEMPLATE_APPLY_OTHER = "rpg_attribute_system.template.apply.other";
    public static final String LEVEL_OTHER = "rpg_attribute_system.level.other";
    /** Highest attribute id the {@code /ras} commands accept. Menus, sync and saved data do not use this limit. */
    public static final int MAX_ATTRIBUTE_ID = 100;

    private RasPermissions() {
    }

    public static boolean has(ServerPlayer player, String node) {
        return Services.PERMISSIONS.has(player, node);
    }

    public static boolean canRespecSelf(ServerPlayer player, boolean permissionRequired) {
        if (!permissionRequired) {
            return true;
        }
        return has(player, RESPEC_SELF);
    }

    public static boolean canRespecOther(ServerPlayer actor) {
        return has(actor, RESPEC_OTHER);
    }

    public static boolean canApplyTemplate(ServerPlayer player, boolean permissionRequired) {
        if (!permissionRequired) {
            return true;
        }
        return has(player, TEMPLATE_APPLY);
    }

    public static boolean canApplyTemplateOther(ServerPlayer actor) {
        return has(actor, TEMPLATE_APPLY_OTHER);
    }

    public static boolean canAddLevel(CommandSourceStack source) {
        return source.hasPermission(4);
    }

    public static boolean requireAdmin(CommandSourceStack source) {
        if (canAddLevel(source)) {
            return true;
        }
        source.sendFailure(Component.literal("Requires permission level 4"));
        return false;
    }

    /** Lock commands write to an existing attribute file; a mistyped id must not create an empty attribute. */
    public static boolean requireAttributeFile(CommandSourceStack source, int attributeId) {
        if (Services.CONFIG.configFileExists("ras/attributes", "attribute_" + attributeId)) {
            return true;
        }
        source.sendFailure(Component.literal("There is no config/ras/attributes/attribute_" + attributeId
                + ".json on this server. Create it first."));
        return false;
    }

    public static boolean canViewLevelOther(CommandSourceStack source) {
        if (source.hasPermission(2)) {
            return true;
        }
        if (!source.isPlayer()) {
            return true;
        }
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            return false;
        }
        if (has(player, LEVEL_OTHER)) {
            return true;
        }
        if (player.level() instanceof net.minecraft.server.level.ServerLevel serverLevel) {
            return serverLevel.getServer().getPlayerList().isOp(player.getGameProfile());
        }
        return false;
    }
}
