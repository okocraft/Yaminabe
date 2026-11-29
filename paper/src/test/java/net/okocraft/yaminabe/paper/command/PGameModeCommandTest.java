package net.okocraft.yaminabe.paper.command;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.papermc.paper.command.brigadier.CommandSourceStack;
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

    @ParameterizedTest
    @EnumSource(PGameModeCommand.Mode.class)
    void testGameModeIsChanged(PGameModeCommand.Mode mode) throws Exception {
        String literal = mode.name().toLowerCase();
        GameMode gameMode = GameMode.valueOf(mode.name());
        TestSources.grant(this.player, PERMISSION + "." + literal);
        Mockito.when(this.player.getGameMode()).thenReturn(gameMode);

        Assertions.assertEquals(1, this.tester.execute(this.source, "pgamemode " + literal));

        Mockito.verify(this.player).setGameMode(gameMode);
        Mockito.verify(this.player).sendMessage(PGameModeCommand.successMessage(mode));
    }

    @Test
    void testSuccessMessageUsesVanillaTranslationKeys() {
        var message = PGameModeCommand.successMessage(PGameModeCommand.Mode.CREATIVE);

        Assertions.assertEquals("commands.gamemode.success.self", ((net.kyori.adventure.text.TranslatableComponent) message).key());
        Assertions.assertEquals(
            "gameMode.creative",
            ((net.kyori.adventure.text.TranslatableComponent) ((net.kyori.adventure.text.TranslatableComponent) message).arguments().getFirst().asComponent()).key()
        );
    }

    @Test
    void testNoSuccessMessageWhenChangeWasCancelled() throws Exception {
        TestSources.grant(this.player, PERMISSION + ".creative");
        Mockito.when(this.player.getGameMode()).thenReturn(GameMode.SURVIVAL);

        this.tester.execute(this.source, "pgamemode creative");

        Mockito.verify(this.player).setGameMode(GameMode.CREATIVE);
        Mockito.verify(this.player, Mockito.never()).sendMessage(Mockito.any(net.kyori.adventure.text.Component.class));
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
