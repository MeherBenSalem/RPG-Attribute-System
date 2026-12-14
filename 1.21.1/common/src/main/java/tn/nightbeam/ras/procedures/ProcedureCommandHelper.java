package tn.nightbeam.ras.procedures;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import tn.nightbeam.ras.Constants;

public final class ProcedureCommandHelper {
    private static final Pattern SIMPLE_GIVE = Pattern
            .compile("(?i)^/?give\\s+(?:@s|@p)\\s+([a-z0-9_.-]+:[a-z0-9_/.-]+)(?:\\s+(\\d+))?\\s*$");
    private static final Pattern ATTRIBUTE_BASE_SET = Pattern
            .compile("(?i)^/?attribute\\s+(?:@s|@p)\\s+([a-z0-9_.-]+(?::[a-z0-9_/.-]+)?)\\s+base\\s+set\\s+([-+]?\\d+(?:\\.\\d+)?)\\s*$");

    private ProcedureCommandHelper() {
    }

    public static void executeAsEntity(Entity entity, String command) {
        executeAsEntity(entity, command, false);
    }

    public static void executeReward(Entity entity, String command) {
        executeAsEntity(entity, command, true);
    }

    /**
     * Runs one of an attribute's {@code cmd_to_exc} commands. A {@code base set} on a known attribute becomes a
     * RAS-owned modifier of (value - entity default) instead of overwriting the shared base value, so mods,
     * scripts and datapacks that write base values no longer erase RAS bonuses. Other commands run unchanged.
     *
     * @param resetBase put the base value back to the entity default first; set once per player to undo the
     *                  base value that RAS 5.0.0 and earlier wrote
     */
    public static void applyAttributeCommand(Entity entity, String command, int attributeId, int commandIndex,
            boolean resetBase) {
        if (entity == null || command == null || command.isBlank() || entity.level().isClientSide()
                || !(entity.level() instanceof ServerLevel)) {
            return;
        }
        if (!applyBaseSetAsModifier(entity, normalizeForSelfTarget(entity, command), attributeId, commandIndex,
                resetBase)) {
            executeAsEntity(entity, command);
        }
    }

    private static boolean applyBaseSetAsModifier(Entity entity, String command, int attributeId, int commandIndex,
            boolean resetBase) {
        if (!(entity instanceof LivingEntity living)) {
            return false;
        }
        Matcher matcher = ATTRIBUTE_BASE_SET.matcher(command.trim());
        if (!matcher.matches()) {
            return false;
        }
        ResourceLocation location = parseAttributeLocation(matcher.group(1));
        Holder<Attribute> holder = location == null ? null : resolveAttributeHolder(location);
        if (holder == null || !living.getAttributes().hasAttribute(holder)) {
            return false;
        }
        AttributeInstance instance = living.getAttribute(holder);
        if (instance == null) {
            return false;
        }
        double value;
        try {
            value = Double.parseDouble(matcher.group(2));
        } catch (NumberFormatException ignored) {
            return false;
        }

        double defaultBase = defaultBaseValue(living, holder);
        if (resetBase) {
            instance.setBaseValue(defaultBase);
        }
        ResourceLocation modifierId = ResourceLocation.fromNamespaceAndPath("rpg_attribute_system",
                "attribute_" + attributeId + "_command_" + commandIndex);
        double amount = value - defaultBase;
        AttributeModifier current = instance.getModifier(modifierId);
        if (current != null && current.amount() == amount
                && current.operation() == AttributeModifier.Operation.ADD_VALUE) {
            return true;
        }
        if (current != null) {
            instance.removeModifier(modifierId);
        }
        if (amount != 0) {
            instance.addPermanentModifier(new AttributeModifier(modifierId, amount,
                    AttributeModifier.Operation.ADD_VALUE));
        }
        return true;
    }

    /**
     * The default base value the entity has for an attribute typed in a command ({@code armor} or
     * {@code minecraft:armor}), or NaN when the attribute is unknown or the entity doesn't have it.
     */
    public static double defaultBaseFor(Entity entity, String rawAttributeId) {
        if (!(entity instanceof LivingEntity living)) {
            return Double.NaN;
        }
        ResourceLocation location = parseAttributeLocation(rawAttributeId);
        Holder<Attribute> holder = location == null ? null : resolveAttributeHolder(location);
        if (holder == null || !living.getAttributes().hasAttribute(holder)) {
            return Double.NaN;
        }
        return defaultBaseValue(living, holder);
    }

    private static double defaultBaseValue(LivingEntity living, Holder<Attribute> attribute) {
        @SuppressWarnings("unchecked")
        AttributeSupplier supplier = DefaultAttributes
                .getSupplier((EntityType<? extends LivingEntity>) living.getType());
        return supplier != null && supplier.hasAttribute(attribute) ? supplier.getBaseValue(attribute)
                : attribute.value().getDefaultValue();
    }

    private static void executeAsEntity(Entity entity, String command, boolean preferDirectGive) {
        if (entity == null || command == null || command.isBlank() || entity.level().isClientSide()) {
            return;
        }
        if (!(entity.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        String normalizedCommand = normalizeForSelfTarget(entity, command);
        if (trySetAttributeBaseDirectly(entity, normalizedCommand)) {
            return;
        }
        if (ATTRIBUTE_BASE_SET.matcher(normalizedCommand.trim()).matches()) {
            Constants.LOG.warn("RAS failed to apply attribute base set directly for {}; falling back to command: {}",
                    entity.getName().getString(), normalizedCommand);
        }
        if (preferDirectGive && tryGiveDirectly(entity, normalizedCommand)) {
            return;
        }

        var source = serverLevel.getServer().createCommandSourceStack()
                .withEntity(entity)
                .withPosition(entity.position())
                .withRotation(entity.getRotationVector())
                .withPermission(4)
                .withSuppressedOutput();
        serverLevel.getServer().getCommands().performPrefixedCommand(source, normalizedCommand);
    }

    private static boolean trySetAttributeBaseDirectly(Entity entity, String command) {
        if (!(entity instanceof LivingEntity living)) {
            return false;
        }

        Matcher matcher = ATTRIBUTE_BASE_SET.matcher(command.trim());
        if (!matcher.matches()) {
            return false;
        }

        ResourceLocation attributeId = parseAttributeLocation(matcher.group(1));
        if (attributeId == null) {
            return false;
        }

        Holder<Attribute> holder = resolveAttributeHolder(attributeId);
        if (holder == null || !living.getAttributes().hasAttribute(holder)) {
            return false;
        }

        double value;
        try {
            value = Double.parseDouble(matcher.group(2));
        } catch (NumberFormatException ignored) {
            return false;
        }

        var instance = living.getAttribute(holder);
        if (instance == null) {
            return false;
        }

        instance.setBaseValue(value);
        return true;
    }

    private static ResourceLocation parseAttributeLocation(String rawId) {
        if (rawId == null || rawId.isBlank()) {
            return null;
        }
        if (!rawId.contains(":")) {
            return ResourceLocation.fromNamespaceAndPath("minecraft", rawId);
        }
        return ResourceLocation.tryParse(rawId);
    }

    private static Holder<Attribute> resolveAttributeHolder(ResourceLocation attributeId) {
        Holder<Attribute> vanillaHolder = resolveVanillaAttributeHolder(attributeId);
        if (vanillaHolder != null) {
            return vanillaHolder;
        }

        ResourceKey<Attribute> attributeKey = ResourceKey.create(Registries.ATTRIBUTE, attributeId);
        return BuiltInRegistries.ATTRIBUTE.getHolder(attributeKey).orElse(null);
    }

    private static Holder<Attribute> resolveVanillaAttributeHolder(ResourceLocation attributeId) {
        if (!"minecraft".equals(attributeId.getNamespace())) {
            return null;
        }

        String path = attributeId.getPath();
        if (path.startsWith("generic.")) {
            path = path.substring("generic.".length());
        }

        return switch (path) {
            case "max_health" -> Attributes.MAX_HEALTH;
            case "movement_speed" -> Attributes.MOVEMENT_SPEED;
            case "attack_damage" -> Attributes.ATTACK_DAMAGE;
            case "attack_speed" -> Attributes.ATTACK_SPEED;
            case "armor" -> Attributes.ARMOR;
            case "armor_toughness" -> Attributes.ARMOR_TOUGHNESS;
            case "knockback_resistance" -> Attributes.KNOCKBACK_RESISTANCE;
            case "luck" -> Attributes.LUCK;
            default -> null;
        };
    }

    private static boolean tryGiveDirectly(Entity entity, String command) {
        if (!(entity instanceof Player player)) {
            return false;
        }

        Matcher matcher = SIMPLE_GIVE.matcher(command.trim());
        if (!matcher.matches()) {
            return false;
        }

        ResourceLocation itemId = ResourceLocation.tryParse(matcher.group(1));
        if (itemId == null) {
            return false;
        }

        Item item = BuiltInRegistries.ITEM.get(itemId);
        if (item == Items.AIR && !"minecraft:air".equals(itemId.toString())) {
            return false;
        }

        int count = 1;
        if (matcher.group(2) != null) {
            try {
                count = Integer.parseInt(matcher.group(2));
            } catch (NumberFormatException ignored) {
                return false;
            }
        }
        if (count <= 0) {
            return true;
        }

        ItemStack stack = new ItemStack(item, count);
        boolean inserted = player.getInventory().add(stack);
        if (!inserted || !stack.isEmpty()) {
            player.drop(stack, false);
        }
        return true;
    }

    private static String normalizeForSelfTarget(Entity entity, String command) {
        if (!(entity instanceof net.minecraft.world.entity.player.Player)) {
            return command.trim();
        }

        return command.trim()
                .replaceFirst("(?i)(^/?attribute\\s+)@p\\b", "$1@s")
                .replaceFirst("(?i)(^/?effect\\s+give\\s+)@p\\b", "$1@s")
                .replaceFirst("(?i)(^/?give\\s+)@p\\b", "$1@s")
                .replaceFirst("(?i)(^/?xp\\s+add\\s+)@p\\b", "$1@s")
                .replaceFirst("(?i)(^/?experience\\s+(?:add|set)\\s+)@p\\b", "$1@s");
    }
}
