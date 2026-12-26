package ut;

import com.mojang.brigadier.tree.CommandNode;
import java.lang.reflect.Field;
import java.util.function.Predicate;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;

public class UniversalTrader implements ModInitializer {
    public static final String ID = "universaltrader";
    public static EntityType<Squidward> SQUIDWARD;
    public static EntityType<Avenger> SPONGEBOB, PATRICK;

    private static <T extends Entity> EntityType<T> register(String name, EntityType.EntityFactory<T> factory) {
        ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(ID, name));
        return Registry.register(BuiltInRegistries.ENTITY_TYPE, key,
            EntityType.Builder.of(factory, MobCategory.MISC).sized(0.6f, 1.95f).clientTrackingRange(10).noSummon().build(key));
    }

    @Override
    public void onInitialize() {
        SQUIDWARD = register("squidward", Squidward::new);
        SPONGEBOB = register("spongebob", Avenger::new);
        PATRICK = register("patrick", Avenger::new);
        FabricDefaultAttributeRegistry.register(SQUIDWARD, Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 20));
        for (EntityType<Avenger> type : java.util.List.of(SPONGEBOB, PATRICK)) {
            FabricDefaultAttributeRegistry.register(type, Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 40).add(Attributes.MOVEMENT_SPEED, 0.6)
                .add(Attributes.ATTACK_DAMAGE, 6).add(Attributes.FOLLOW_RANGE, 64));
        }

        Shop.register();
        CommandRegistrationCallback.EVENT.register((dispatcher, access, env) -> {
            CommandNode<CommandSourceStack> summon = dispatcher.getRoot().getChild("summon");
            openToEveryone(summon);
            summon.addChild(Commands.literal(ID + ":squidward").executes(c -> summon(c.getSource())).build());
        });
    }

    /** Lets everyone use our literal while vanilla /summon stays restricted to operators. */
    private static void openToEveryone(CommandNode<CommandSourceStack> summon) {
        try {
            Field field = CommandNode.class.getDeclaredField("requirement");
            field.setAccessible(true);
            Predicate<CommandSourceStack> original = summon.getRequirement();
            for (CommandNode<CommandSourceStack> child : summon.getChildren()) field.set(child, original);
            Predicate<CommandSourceStack> everyone = s -> true;
            field.set(summon, everyone);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Could not open /summon", e);
        }
    }

    private static int summon(CommandSourceStack source) {
        TraderState state = TraderState.get(source.getServer());
        long now = System.currentTimeMillis();
        if (state.alive()) {
            source.sendFailure(Component.literal("Squidward already exists."));
            return 0;
        }
        if (now < state.readyAt) {
            source.sendFailure(Component.literal("Wait " + ((state.readyAt - now + 999) / 1000) + " more seconds."));
            return 0;
        }
        ServerLevel level = source.getLevel();
        Squidward mob = new Squidward(SQUIDWARD, level);
        mob.setPos(source.getPosition());
        mob.setPersistenceRequired();
        mob.setCustomName(Component.literal("Squidward"));
        if (!level.addFreshEntity(mob)) return 0;
        state.set(mob.getUUID().toString(), now + 60_000);
        return 1;
    }
}
