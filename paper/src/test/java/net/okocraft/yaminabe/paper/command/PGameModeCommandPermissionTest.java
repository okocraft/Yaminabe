package net.okocraft.yaminabe.paper.command;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.okocraft.yaminabe.paper.platform.EntityScheduler;
import net.okocraft.yaminabe.paper.testsupport.CommandTester;
import net.okocraft.yaminabe.paper.testsupport.TestSources;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class PGameModeCommandPermissionTest {

    private static final String PERMISSION = "yaminabe.command.pgamemode";

    private static final EntityScheduler DIRECT_SCHEDULER = (entity, task) -> {
        task.run();
        return true;
    };

    private final CommandTester tester = CommandTester.of(PGameModeCommand.createPGameModeCommand(DIRECT_SCHEDULER));

    private Player sender;
    private Player executor;

    @BeforeEach
    void setUp() {
        this.sender = Mockito.mock(Player.class);
        this.executor = Mockito.mock(Player.class);
        Mockito.when(this.sender.getGameMode()).thenReturn(GameMode.SURVIVAL, GameMode.CREATIVE);
    }

    @Test
    void testBasePermissionDoesNotAllowRootCommand() {
        TestSources.grant(this.sender, PERMISSION);

        Assertions.assertThrows(CommandSyntaxException.class, () -> this.tester.execute(TestSources.of(this.sender), "pgamemode creative"));
        Assertions.assertFalse(this.tester.suggest(TestSources.of(this.sender), "pgamemode ").contains("creative"));
    }

    @Test
    void testOnePermissionAllowsOnlyThatMode() throws Exception {
        TestSources.grant(this.sender, PERMISSION + ".creative");

        Assertions.assertEquals(1, this.tester.execute(TestSources.of(this.sender), "pgamemode creative"));
        for (String other : new String[]{"survival", "adventure", "spectator"}) {
            Assertions.assertThrows(CommandSyntaxException.class, () -> this.tester.execute(TestSources.of(this.sender), "pgamemode " + other));
        }
        Mockito.verify(this.sender, Mockito.never()).setGameMode(GameMode.SURVIVAL);
        Mockito.verify(this.sender, Mockito.never()).setGameMode(GameMode.ADVENTURE);
        Mockito.verify(this.sender, Mockito.never()).setGameMode(GameMode.SPECTATOR);
    }

    @Test
    void testOnlyPermittedModesAreSuggested() {
        TestSources.grant(this.sender, PERMISSION + ".survival", PERMISSION + ".spectator");

        Assertions.assertEquals(
            java.util.List.of("spectator", "survival"),
            this.tester.suggest(TestSources.of(this.sender), "pgamemode ").stream().sorted().toList()
        );
    }

    @Test
    void testRootIsUnavailableWithoutAnyModePermission() {
        Assertions.assertThrows(CommandSyntaxException.class, () -> this.tester.execute(TestSources.of(this.sender), "pgamemode creative"));
        Assertions.assertTrue(this.tester.suggest(TestSources.of(this.sender), "pgamemode ").isEmpty());
    }

    @Test
    void testExecuteAsCannotChangeAnotherPlayer() throws Exception {
        TestSources.grant(this.sender, PERMISSION + ".creative");
        Mockito.when(this.executor.getGameMode()).thenReturn(GameMode.SURVIVAL);

        this.tester.execute(TestSources.of(this.sender, this.executor), "pgamemode creative");

        Mockito.verify(this.executor, Mockito.never()).setGameMode(Mockito.any());
        Mockito.verify(this.sender).setGameMode(GameMode.CREATIVE);
    }

    @Test
    void testExecutorPermissionDoesNotBypassSenderPermission() {
        TestSources.grant(this.executor, PERMISSION + ".creative");

        Assertions.assertThrows(
            CommandSyntaxException.class,
            () -> this.tester.execute(TestSources.of(this.sender, this.executor), "pgamemode creative")
        );
        Mockito.verify(this.executor, Mockito.never()).setGameMode(Mockito.any());
        Mockito.verify(this.sender, Mockito.never()).setGameMode(Mockito.any());
    }
}
