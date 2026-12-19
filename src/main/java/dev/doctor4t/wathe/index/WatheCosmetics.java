package dev.doctor4t.wathe.index;

import dev.doctor4t.wathe.network.WeaponSkinSyncC2SPayload;
import dev.doctor4t.wathe.util.WeaponSkinsSupporterData;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public interface WatheCosmetics {
    ItemSkinsManager KNIFE_SKINS_MANAGER = new ItemSkinsManager();
    ItemSkinsManager REVOLVER_SKINS_MANAGER = new ItemSkinsManager();

    // client-side cache of every player's skin data, kept up to date by WeaponSkinSyncS2CPayload
    Map<UUID, WeaponSkinsSupporterData> WEAPON_SKINS_CACHE = new ConcurrentHashMap<>();

    static void initialize() {
        KNIFE_SKINS_MANAGER.registerKnifeSkin("default", 0xFF404040, "Kitchen Knife");
        KNIFE_SKINS_MANAGER.registerKnifeSkin("feather", 0xFFEDA400, "The Harpy's Feather");
        KNIFE_SKINS_MANAGER.registerKnifeSkin("ceremonial", 0xFFFFA93E, "Ceremonial Dagger");
        KNIFE_SKINS_MANAGER.registerKnifeSkin("pick", 0xFF8D4A51, "Ice Pick");

        REVOLVER_SKINS_MANAGER.registerRevolverSkin("default", 0xFF404040, "Revolver", null);
        REVOLVER_SKINS_MANAGER.registerRevolverSkin("duelist", 0xFFEDA400, "The Duelist", new Vec3d(0.1f, 0.175f, -0.35f));
        REVOLVER_SKINS_MANAGER.registerRevolverSkin("broomhandle", 0xFF6E4B47, "Broomhandle", null);
        REVOLVER_SKINS_MANAGER.registerRevolverSkin("blundabust", 0xFF6E3B2A, "Blundabust", new Vec3d(0.1f, 0.21f, -0.35f));
        REVOLVER_SKINS_MANAGER.registerRevolverSkin("western", 0xFF8E8770, "Western", null);
        REVOLVER_SKINS_MANAGER.registerRevolverSkin("bayonet", 0xFF811A2B, "Bayonet", null);
    }

    static String getSkin(ItemStack itemStack) {
        UUID owner = UUID.fromString(itemStack.getOrDefault(WatheDataComponentTypes.OWNER, "98eaa37f-7712-4809-b709-504d3be0b6ef")); // random uuid
        String itemName = itemStack.getItem().getName().getString().toLowerCase(Locale.ROOT);
        Optional<WeaponSkinsSupporterData> optional = Optional.ofNullable(WEAPON_SKINS_CACHE.get(owner));
        if (optional.isPresent()) {
            String serialized = optional.get().serialized();
            String[] namesAndSkins = serialized.split(";");
            for (String nameAndSkin : namesAndSkins) {
                if (nameAndSkin.matches(itemName + ":.+")) {
                    String[] split = nameAndSkin.split(":");
                    return split[1];
                }
            }
        }

        return "default";
    }

    static ItemSkinsManager.Skin getSkin(ItemSkinsManager skinsManager, ItemStack itemStack) {
        return skinsManager.fromString(getSkin(itemStack));
    }

    static void setSkin(PlayerEntity player, ItemStack itemStack, String skinName) {
        // only send from the client; the server owns the data now
        if (player.getWorld().isClient()) {
            StringBuilder serializedBuilder = new StringBuilder();
            Optional<WeaponSkinsSupporterData> optional = Optional.ofNullable(WEAPON_SKINS_CACHE.get(player.getUuid()));
            String itemName = itemStack.getItem().getName().getString().toLowerCase(Locale.ROOT);

            String[] namesAndSkins = new String[]{};
            if (optional.isPresent()) {
                namesAndSkins = optional.get().serialized().split(";");
            }

            for (String nameAndSkin : namesAndSkins) {
                if (!nameAndSkin.matches(itemName + ":.+")) {
                    serializedBuilder.append(nameAndSkin).append(";");
                }
            }

            serializedBuilder.append(itemName).append(":").append(skinName);
            ClientPlayNetworking.send(new WeaponSkinSyncC2SPayload(serializedBuilder.toString()));
            WEAPON_SKINS_CACHE.put(player.getUuid(), new WeaponSkinsSupporterData(serializedBuilder.toString()));
        }
    }


    class ItemSkinsManager {
        public final List<Skin> skinList;

        public ItemSkinsManager() {
            this.skinList = new ArrayList<>();
        }

        public final void registerKnifeSkin(String name, int color, @Nullable String tooltipName) {
            Skin skin = new Skin(name, color, tooltipName, null);
            this.skinList.add(skin);
        }

        public final void registerRevolverSkin(String name, int color, @Nullable String tooltipName, Vec3d flashOffset) {
            Skin skin = new Skin(name, color, tooltipName, flashOffset);
            this.skinList.add(skin);
        }

        public Skin fromString(String name) {
            for (Skin skin : this.skinList) if (skin.getName().equalsIgnoreCase(name)) return skin;
            return this.skinList.getFirst();
        }

        public Skin getNext(Skin skin) {
            return this.skinList.get((this.skinList.indexOf(skin) + 1) % this.skinList.size());
        }

        public static class Skin {
            public final String name;
            public final int color;
            public final @Nullable String tooltipName;
            public final Random random;
            public final @Nullable Vec3d flashOffset;

            Skin(String name, int color, @Nullable String tooltipName, @Nullable Vec3d flashOffset) {
                this.name = name;
                this.color = color;
                this.tooltipName = tooltipName;
                this.random = new Random();
                this.flashOffset = flashOffset;
            }

            public String getName() {
                return name.toLowerCase(Locale.ROOT);
            }

            public int getColor() {
                return this.color;
            }

        }
    }

}
