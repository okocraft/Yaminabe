package net.okocraft.yaminabe.paper.command;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import net.kyori.adventure.text.Component;
import net.okocraft.yaminabe.paper.platform.EntityScheduler;
import org.bukkit.GameMode;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNullByDefault;

import java.util.Arrays;

@NotNullByDefault
final class PGameModeCommand {

    private static final String COMMAND_NAME = "pgamemode";
    private static final String PERMISSION = "yaminabe.command.pgamemode";

    private final EntityScheduler scheduler;

    private PGameModeCommand(EntityScheduler scheduler) {
        this.scheduler = scheduler;
    }

    static LiteralCommandNode<CommandSourceStack> createPGameModeCommand(EntityScheduler scheduler) {
        return new PGameModeCommand(scheduler).build();
    }

    private LiteralCommandNode<CommandSourceStack> build() {
        // There is no base permission node: the root is available when at least one mode is permitted.
        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal(COMMAND_NAME)
            .requires(source -> Arrays.stream(Mode.values()).anyMatch(mode -> mode.isPermitted(source.getSender())));

        for (Mode mode : Mode.values()) {
            root.then(
                Commands.literal(mode.literal)
                    .requires(source -> mode.isPermitted(source.getSender()))
                    .executes(context -> this.change(context, mode))
            );
        }

        return root.build();
    }

    private int change(CommandContext<CommandSourceStack> context, Mode mode) {
        // The sender is the only possible target. The executor is deliberately ignored, so that
        // /execute as <other> cannot redirect the change to another player.
        CommandSender sender = context.getSource().getSender();

        if (!(sender instanceof Player player)) {
            sender.sendMessage(CommandMessages.PGAMEMODE_PLAYER_ONLY.apply("/" + COMMAND_NAME));
            return 0;
        }

        return this.scheduler.execute(player, () -> {
            player.setGameMode(mode.gameMode);

            // Player#setGameMode returns nothing, so a PlayerGameModeChangeEvent cancelled by another plugin
            // is only visible as the mode staying different.
            if (player.getGameMode() == mode.gameMode) {
                player.sendMessage(successMessage(mode));
            }
        }) ? 1 : 0;
    }

    static Component successMessage(Mode mode) {
        return Component.translatable("commands.gamemode.success.self", Component.translatable("gameMode." + mode.literal));
    }

    enum Mode {
        SURVIVAL("survival", GameMode.SURVIVAL),
        CREATIVE("creative", GameMode.CREATIVE),
        ADVENTURE("adventure", GameMode.ADVENTURE),
        SPECTATOR("spectator", GameMode.SPECTATOR);

        private final String literal;
        private final String permission;
        private final GameMode gameMode;

        Mode(String literal, GameMode gameMode) {
            this.literal = literal;
            this.permission = PERMISSION + "." + literal;
            this.gameMode = gameMode;
        }

        boolean isPermitted(CommandSender sender) {
            return sender.hasPermission(this.permission);
        }
    }
}
