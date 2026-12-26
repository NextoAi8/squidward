package ut;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public class Squidward extends PathfinderMob {
    public Squidward(EntityType<? extends Squidward> type, Level level) { super(type, level); }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new LookAtPlayerGoal(this, Player.class, 8));
        goalSelector.addGoal(2, new RandomLookAroundGoal(this));
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!level().isClientSide() && isAlive()) {
            player.openMenu(new SimpleMenuProvider((id, inv, p) -> new ShopMenu(id, inv, this),
                Component.literal("Squidward's Shop")));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (level() instanceof ServerLevel level && source.getEntity() instanceof Player killer) {
            level.getServer().getPlayerList().broadcastSystemMessage(Component.literal("YOU DIDN'T HAVE TO DO THAT."), false);
            spawn(level, UniversalTrader.SPONGEBOB, "SpongeBob", killer, 1.5);
            spawn(level, UniversalTrader.PATRICK, "Patrick", killer, -1.5);
        }
    }

    private void spawn(ServerLevel level, EntityType<Avenger> type, String name, Player killer, double offset) {
        Avenger mob = new Avenger(type, level);
        mob.setPos(getX() + offset, getY(), getZ());
        mob.setCustomName(Component.literal(name));
        mob.setPersistenceRequired();
        mob.hunt(killer);
        level.addFreshEntity(mob);
    }

    // Runs on death and discard, but not on chunk unload.
    @Override
    public void remove(Entity.RemovalReason reason) {
        if (level() instanceof ServerLevel level && reason.shouldDestroy()) {
            TraderState.get(level.getServer()).clear(getUUID().toString());
        }
        super.remove(reason);
    }
}
