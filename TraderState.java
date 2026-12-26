package ut;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/** One server-wide record, saved with the world. */
public class TraderState extends SavedData {
    String uuid = "";
    long readyAt;

    private static final Codec<TraderState> CODEC = RecordCodecBuilder.create(i -> i.group(
        Codec.STRING.fieldOf("uuid").forGetter(s -> s.uuid),
        Codec.LONG.fieldOf("readyAt").forGetter(s -> s.readyAt)
    ).apply(i, (uuid, readyAt) -> {
        TraderState s = new TraderState();
        s.uuid = uuid;
        s.readyAt = readyAt;
        return s;
    }));
    private static final SavedDataType<TraderState> TYPE =
        new SavedDataType<>("universaltrader", TraderState::new, CODEC, null);

    static TraderState get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(TYPE);
    }
    boolean alive() { return !uuid.isEmpty(); }
    void set(String id, long ready) { uuid = id; readyAt = ready; setDirty(); }
    void clear(String id) { if (uuid.equals(id)) { uuid = ""; setDirty(); } }
}
