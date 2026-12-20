package dev.doctor4t.wathe.util;

import net.minecraft.client.network.AbstractClientPlayerEntity;

import java.util.Comparator;

public class PlayerUUIDComparator implements Comparator<AbstractClientPlayerEntity> {
    @Override
    public int compare(AbstractClientPlayerEntity o1, AbstractClientPlayerEntity o2) {
        return o1.getUuid().compareTo(o2.getUuid());
    }
}
