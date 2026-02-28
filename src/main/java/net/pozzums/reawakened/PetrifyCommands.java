package net.pozzums.reawakened;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.server.command.CommandManager;
import net.minecraft.text.Text;

/**
 * Registers the /petrify command tree for OPs.
 *
 * Commands:
 *   /petrify duration <seconds>   — set how long players stay petrified
 *   /petrify duration             — show the current duration
 */
public class PetrifyCommands {

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            dispatcher.register(
                CommandManager.literal("petrify")
                    .requires(source -> source.hasPermissionLevel(2)) // OP level 2+
                    .then(CommandManager.literal("duration")

                        // /petrify duration <seconds>
                        .then(CommandManager.argument("seconds", IntegerArgumentType.integer(1, 3600))
                            .executes(ctx -> {
                                int seconds = IntegerArgumentType.getInteger(ctx, "seconds");
                                PetrifiedGhostManager.setPetrifyDurationSeconds(seconds);
                                ctx.getSource().sendFeedback(
                                    () -> Text.literal("§aPetrification duration set to §f" + seconds + "§a seconds."),
                                    true // broadcast to ops in log
                                );
                                return seconds;
                            })
                        )

                        // /petrify duration  (no arg = query current)
                        .executes(ctx -> {
                            int seconds = PetrifiedGhostManager.getPetrifyDurationSeconds();
                            ctx.getSource().sendFeedback(
                                () -> Text.literal("§7Current petrification duration: §f" + seconds + "§7 seconds."),
                                false
                            );
                            return seconds;
                        })
                    )
            );
        });
    }
}
