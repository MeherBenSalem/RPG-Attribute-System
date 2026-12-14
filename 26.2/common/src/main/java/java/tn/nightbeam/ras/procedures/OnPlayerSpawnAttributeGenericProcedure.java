package tn.nightbeam.ras.procedures;

import tn.nightbeam.ras.platform.Services;
import tn.nightbeam.ras.network.PlayerVariables;
import tn.nightbeam.ras.util.AttributeScaling;
import net.minecraft.world.entity.Entity;

public class OnPlayerSpawnAttributeGenericProcedure {
    public static void execute(Entity entity, int attributeId) {
        if (entity == null)
            return;

        String directory = "ras/attributes";
        String filename = "attribute_" + attributeId;

        double initValue = Services.CONFIG.getNumberValue(directory, filename, "init_val_attribute");
        double baseIncrement = Services.CONFIG.getNumberValue(directory, filename, "base_value_per_point");
        java.util.List<String> commands = Services.CONFIG.getArrayAsList(directory, filename, "cmd_to_exc");
        double valuePerPoint = AttributeScaling.resolveValuePerPointFromCommands(commands, baseIncrement);

        PlayerVariables vars = Services.PLATFORM.getPlayerVariables(entity);
        double pointsInvested = vars.attributePoints.getOrDefault("attribute_" + attributeId, 0.0);
        double finalCalculatedValue = AttributeScaling.finalValue(initValue, pointsInvested, valuePerPoint);
        vars.attributes.put("attribute_" + attributeId, finalCalculatedValue);

        int commandIndex = 0;
        int mainIndex = tn.nightbeam.ras.util.StatCommands.mainBaseSetIndex(commands);
        for (int listIndex = 0; listIndex < commands.size(); listIndex++) {
            String stringCommand = commands.get(listIndex);
            if (stringCommand == null || stringCommand.isEmpty())
                continue;

            String finalCommand = stringCommand;

            java.util.regex.Pattern paramPattern = java.util.regex.Pattern.compile("\\[param\\(([^\\)]*)\\)\\]");
            java.util.regex.Matcher matcher = paramPattern.matcher(stringCommand);

            // Each command scales by its own [param(x)]; one without a param uses the attribute's rate. Before, every
            // command got the first command's value, so e.g. a second armor command reused the health numbers.
            // A stat can raise several attributes: only its first base set starts at init_val_attribute, the
            // others start at their own attribute's default and add points * X (see StatCommands).
            double startValue = initValue;
            if (listIndex != mainIndex && tn.nightbeam.ras.util.StatCommands.isBaseSet(stringCommand)) {
                startValue = tn.nightbeam.ras.util.StatCommands.startValue(commands, listIndex, initValue,
                        ProcedureCommandHelper.defaultBaseFor(entity,
                                tn.nightbeam.ras.util.StatCommands.baseSetAttribute(stringCommand)));
            }
            double commandValue = AttributeScaling.finalValue(startValue, pointsInvested,
                    AttributeScaling.resolveValuePerPoint(stringCommand, valuePerPoint));
            String valueString = String.format(java.util.Locale.US, "%.4f", commandValue);
            if (valueString.contains(".")) {
                valueString = valueString.replaceAll("0*$", "").replaceAll("\\.$", "");
            }

            if (matcher.find(0)) {
                finalCommand = matcher.replaceAll(valueString);
            } else {
                if (stringCommand.contains("base set")) {
                    if (stringCommand.trim().endsWith("base set")) {
                        finalCommand = stringCommand + " " + valueString;
                    }
                }
            }

            finalCommand = finalCommand.replace("@p", "@s");
            ProcedureCommandHelper.applyAttributeCommand(entity, finalCommand, attributeId, commandIndex++,
                    !vars.attributeModifiersMigrated);
        }
    }

}
