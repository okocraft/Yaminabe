package net.okocraft.yaminabe.paper.command;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TranslatableComponent;
import net.okocraft.yaminabe.paper.platform.EntityScheduler;
import net.okocraft.yaminabe.paper.testsupport.CommandTester;
import net.okocraft.yaminabe.paper.testsupport.TestSources;
import org.bukkit.GameMode;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.Mockito;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

class PGameModeCommandTest {

    private static final String PERMISSION = "yaminabe.command.pgamemode";

    private static final EntityScheduler DIRECT_SCHEDULER = (entity, task) -> {
        task.run();
        return true;
    };

    private final CommandTester tester = CommandTester.of(PGameModeCommand.createPGameModeCommand(DIRECT_SCHEDULER));

    private Player player;
    private CommandSourceStack source;

    @BeforeEach
    void setUp() {
        this.player = Mockito.mock(Player.class);
        this.source = TestSources.of(this.player);
    }

    /**
     * Makes the mock behave like a player whose game mode really moves, unless the change is cancelled.
     */
    private void startIn(GameMode initial, boolean cancelled) {
        AtomicReference<GameMode> current = new AtomicReference<>(initial);
        Mockito.when(this.player.getGameMode()).thenAnswer(invocation -> current.get());
        Mockito.doAnswer(invocation -> {
            if (!cancelled && invocation.getArgument(0) != current.get()) {
                current.set(invocation.getArgument(0));
            }
            return null;
        }).when(this.player).setGameMode(Mockito.any());
    }

    @ParameterizedTest
    @EnumSource(PGameModeCommand.Mode.class)
    void testGameModeIsChangedFromAnotherMode(PGameModeCommand.Mode mode) throws Exception {
        String literal = mode.name().toLowerCase();
        GameMode gameMode = GameMode.valueOf(mode.name());
        TestSources.grant(this.player, PERMISSION + "." + literal);
        this.startIn(gameMode == GameMode.SURVIVAL ? GameMode.CREATIVE : GameMode.SURVIVAL, false);

        Assertions.assertEquals(1, this.tester.execute(this.source, "pgamemode " + literal));

        Mockito.verify(this.player).setGameMode(gameMode);
        Assertions.assertEquals(gameMode, this.player.getGameMode());
        Mockito.verify(this.player).sendMessage(PGameModeCommand.successMessage(mode));
    }

    @Test
    void testSelectingCurrentGameModeFails() throws Exception {
        TestSources.grant(this.player, PERMISSION + ".creative");
        this.startIn(GameMode.CREATIVE, false);

        Assertions.assertEquals(0, this.tester.execute(this.source, "pgamemode creative"));

        Mockito.verify(this.player, Mockito.never()).sendMessage(Mockito.any(Component.class));
    }

    @Test
    void testCancelledChangeFails() throws Exception {
        TestSources.grant(this.player, PERMISSION + ".creative");
        this.startIn(GameMode.SURVIVAL, true);

        Assertions.assertEquals(0, this.tester.execute(this.source, "pgamemode creative"));

        Mockito.verify(this.player).setGameMode(GameMode.CREATIVE);
        Assertions.assertEquals(GameMode.SURVIVAL, this.player.getGameMode());
        Mockito.verify(this.player, Mockito.never()).sendMessage(Mockito.any(Component.class));
    }

    @Test
    void testScheduledChangeReportsAcceptance() throws Exception {
        TestSources.grant(this.player, PERMISSION + ".creative");
        this.startIn(GameMode.SURVIVAL, false);
        List<Runnable> queued = new ArrayList<>();
        var tester = CommandTester.of(PGameModeCommand.createPGameModeCommand((entity, task) -> queued.add(task)));

        Assertions.assertEquals(1, tester.execute(this.source, "pgamemode creative"));
        Mockito.verify(this.player, Mockito.never()).setGameMode(Mockito.any());

        queued.getFirst().run();

        Mockito.verify(this.player).setGameMode(GameMode.CREATIVE);
        Mockito.verify(this.player).sendMessage(PGameModeCommand.successMessage(PGameModeCommand.Mode.CREATIVE));
    }

    @Test
    void testSuccessMessageUsesVanillaTranslationKeys() {
        var message = (TranslatableComponent) PGameModeCommand.successMessage(PGameModeCommand.Mode.CREATIVE);

        Assertions.assertEquals("commands.gamemode.success.self", message.key());
        Assertions.assertEquals("gameMode.creative", ((TranslatableComponent) message.arguments().getFirst().asComponent()).key());
    }

    @Test
    void testUnknownModeAndTargetArgumentAreRejected() {
        TestSources.grant(this.player, PERMISSION + ".creative");

        Assertions.assertThrows(CommandSyntaxException.class, () -> this.tester.execute(this.source, "pgamemode hardcore"));
        Assertions.assertThrows(CommandSyntaxException.class, () -> this.tester.execute(this.source, "pgamemode creative Other"));
        Assertions.assertThrows(CommandSyntaxException.class, () -> this.tester.execute(this.source, "pgamemode"));
    }

    @Test
    void testConsoleCannotChangeGameMode() throws Exception {
        ConsoleCommandSender console = Mockito.mock(ConsoleCommandSender.class);
        TestSources.grant(console, PERMISSION + ".creative");

        Assertions.assertEquals(0, this.tester.execute(TestSources.ofSenderOnly(console), "pgamemode creative"));

        Mockito.verify(console).sendMessage(CommandMessages.PGAMEMODE_PLAYER_ONLY.apply("/pgamemode"));
    }

    @Test
    void testRetiredPlayerFails() throws Exception {
        TestSources.grant(this.player, PERMISSION + ".creative");
        var tester = CommandTester.of(PGameModeCommand.createPGameModeCommand((entity, task) -> false));

        Assertions.assertEquals(0, tester.execute(this.source, "pgamemode creative"));

        Mockito.verify(this.player, Mockito.never()).setGameMode(Mockito.any());
    }
}
