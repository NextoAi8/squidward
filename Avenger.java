package ut;

import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public class Avenger extends Monster {
    private UUID target;

    public Avenger(EntityType<? extends Avenger> type, Level level) { super(type, level); }

    void hunt(Player player) { target = player.getUUID(); setTarget(player); }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.1, true) {
            // No wait between punches.
            @Override
            protected boolean isTimeToAttack() { return true; }
        });
        goalSelector.addGoal(2, new WaterAvoidingRandomStrollGoal(this, 0.8));
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (target == null) return;
        Player player = level.getPlayerByUUID(target);
        if (player != null && player.isAlive() && !player.isCreative() && !player.isSpectator()) setTarget(player);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out);
        if (target != null) out.store("Target", UUIDUtil.CODEC, target);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in);
        target = in.read("Target", UUIDUtil.CODEC).orElse(null);
    }
}
