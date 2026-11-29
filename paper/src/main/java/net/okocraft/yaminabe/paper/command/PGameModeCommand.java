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
import java.util.concurrent.atomic.AtomicInteger;

@NotNullByDefault
final class PGameModeCommand {

    private static final String COMMAND_NAME = "pgamemode";
    private static final String PERMISSION = "yaminabe.command.pgamemode";

    private static final int NOT_FINISHED = -1;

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

        AtomicInteger result = new AtomicInteger(NOT_FINISHED);

        boolean accepted = this.scheduler.execute(player, () -> {
            GameMode previous = player.getGameMode();
            player.setGameMode(mode.gameMode);

            // Player#setGameMode returns nothing. Like vanilla, selecting the current mode or having the change
            // cancelled via PlayerGameModeChangeEvent is a failure, and is only visible as the mode not moving.
            boolean changed = previous != mode.gameMode && player.getGameMode() == mode.gameMode;

            if (changed) {
                player.sendMessage(successMessage(mode));
            }

            result.set(changed ? 1 : 0);
        });

        if (!accepted) {
            return 0;
        }

        // When the task ran on the calling thread, the result of the change is returned. When it had to be
        // scheduled on the entity's thread, only the fact that it was accepted can be reported.
        int finished = result.get();
        return finished == NOT_FINISHED ? 1 : finished;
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
