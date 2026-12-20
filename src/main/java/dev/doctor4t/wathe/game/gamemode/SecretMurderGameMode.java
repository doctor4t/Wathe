package dev.doctor4t.wathe.game.gamemode;

import dev.doctor4t.wathe.api.GameMode;
import dev.doctor4t.wathe.api.WatheRoles;
import dev.doctor4t.wathe.cca.GameRoundEndComponent;
import dev.doctor4t.wathe.cca.GameTimeComponent;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.cca.PlayerShopComponent;
import dev.doctor4t.wathe.client.gui.RoleAnnouncementTexts;
import dev.doctor4t.wathe.game.GameConstants;
import dev.doctor4t.wathe.game.GameFunctions;
import dev.doctor4t.wathe.network.AnnounceWelcomePayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class SecretMurderGameMode extends GameMode {
    public SecretMurderGameMode(Identifier identifier) {
        super(identifier, 10, 6);
    }

    private static int assignRolesAndGetKillerCount(@NotNull List<ServerPlayerEntity> players, GameWorldComponent gameComponent) {
        // civilian base role, replaced for selected killers and vigilantes
        for (ServerPlayerEntity player : players) {
            gameComponent.addRole(player, WatheRoles.SECRET_KILLER);
            PlayerShopComponent.KEY.get(player).setBalance(GameConstants.MONEY_START);
        }

        return (int) Math.floor((double) players.size() / gameComponent.getKillerDividend());
    }

    @Override
    public void initializeGame(ServerWorld serverWorld, GameWorldComponent gameWorldComponent, List<ServerPlayerEntity> players) {
        int killerCount = assignRolesAndGetKillerCount(players, gameWorldComponent);

        determineSecretMurderGroups(gameWorldComponent, players, killerCount, serverWorld);

        for (ServerPlayerEntity player : players) {
            ServerPlayNetworking.send(player, new AnnounceWelcomePayload(RoleAnnouncementTexts.ROLE_ANNOUNCEMENT_TEXTS.indexOf(RoleAnnouncementTexts.KILLER), killerCount, players.size() - killerCount));
        }
    }

    private void determineSecretMurderGroups(GameWorldComponent gameWorldComponent, List<ServerPlayerEntity> players, int killerCount, ServerWorld serverWorld) {
        // Clear the groups that were previously present
        gameWorldComponent.clearSecretMurderRoundGroups();

        // Get list of all playing players
        List<ServerPlayerEntity> playersCopy = new ArrayList<>(players
                .stream()
                .filter(GameFunctions::isPlayerAliveAndSurvival)
                .toList()
        );

        // Now decide groups of killers
        while (!playersCopy.isEmpty()) {
            List<UUID> group = new ArrayList<>();

            for (int i = 0; i < killerCount; i++) {
                UUID randomUUID;

                // If the playersCopy is now empty that means we started a group, but didn't have enough players to
                // finish it, so we find random players that are not in this current group and add them
                if (playersCopy.isEmpty()) {
                    List<ServerPlayerEntity> playersNotInCurrentGroup = players
                            .stream()
                            .filter(GameFunctions::isPlayerAliveAndSurvival)
                            .filter(player -> !group.contains(player.getUuid()))
                            .toList();

                    int randomIndex = serverWorld.random.nextInt(playersNotInCurrentGroup.size());
                    randomUUID = playersNotInCurrentGroup.get(randomIndex).getUuid();

                    // We only add the UUID to the group, but do add an entry for the map as we do in the 'else'
                    group.add(randomUUID);
                } else {
                    int randomIndex = serverWorld.random.nextInt(playersCopy.size());
                    randomUUID = playersCopy.get(randomIndex).getUuid();

                    group.add(randomUUID);
                    gameWorldComponent.addSecretMurderRoundGroup(randomUUID, group);

                    playersCopy.remove(randomIndex);
                }
            }
        }
    }

    @Override
    public void tickServerGameLoop(ServerWorld serverWorld, GameWorldComponent gameWorldComponent) {
        GameFunctions.WinStatus winStatus = GameFunctions.WinStatus.NONE;

        // check if out of time
        if (!GameTimeComponent.KEY.get(serverWorld).hasTime())
            winStatus = GameFunctions.WinStatus.TIME;

        // check if last person standing in secret murder
        int playersLeft = 0;
        ServerPlayerEntity lastPlayer = null;
        for (ServerPlayerEntity player : serverWorld.getPlayers()) {
            // passive money
            Integer balanceToAdd = GameConstants.PASSIVE_MONEY_TICKER.apply(serverWorld.getTime());
            if (balanceToAdd > 0) PlayerShopComponent.KEY.get(player).addToBalance(balanceToAdd);

            if (GameFunctions.isPlayerAliveAndSurvival(player)) {
                playersLeft++;
                lastPlayer = player;
            }
        }

        if (playersLeft <= 0) {
            GameFunctions.stopGame(serverWorld);
        }

        if (playersLeft == 1) {
            gameWorldComponent.setLooseEndWinner(lastPlayer.getUuid());
            winStatus = GameFunctions.WinStatus.LOOSE_END;
        }

        // game end on win and display
        if (winStatus != GameFunctions.WinStatus.NONE && gameWorldComponent.getGameStatus() == GameWorldComponent.GameStatus.ACTIVE) {
            GameRoundEndComponent.KEY.get(serverWorld).setRoundEndData(serverWorld.getPlayers(), winStatus);

            GameFunctions.stopGame(serverWorld);
        }
    }
}
