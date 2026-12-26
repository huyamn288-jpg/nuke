package com.skybomb;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;

public class RemoteItem extends Item {
    public RemoteItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player user, InteractionHand hand) {
        if (level instanceof ServerLevel world && user instanceof ServerPlayer player) {
            HitResult hit = player.pick(200.0, 1.0f, false);
            if (hit.getType() == HitResult.Type.MISS) {
                player.sendOverlayMessage(Component.literal("§cصوّب على بلوك (لحد 200 بلوك)"));
            } else {
                ItemStack stack = player.getItemInHand(hand);
                player.getCooldowns().addCooldown(stack, 400);
                Strikes.launch(world, hit.getLocation());
            }
        }
        return InteractionResult.SUCCESS;
    }
}
