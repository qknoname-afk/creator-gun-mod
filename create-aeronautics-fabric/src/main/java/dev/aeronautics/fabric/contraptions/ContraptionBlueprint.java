package dev.aeronautics.fabric.contraptions;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import dev.aeronautics.fabric.aerodynamics.BalloonVolumeSolver;
import dev.aeronautics.fabric.physics.MassProperties;
import dev.aeronautics.fabric.physics.MassProperties.VoxelPos;

import java.util.*;

/**
 * Serializable blueprint representing an assembled flying or wheeled contraption.
 * Tracks individual block entries, functional roles (propellers, burners, envelopes,
 * levitite, wheels, steering helm, kinetic shafts), mass properties, and balloon cavity.
 */
public class ContraptionBlueprint {
    public enum BlockRole {
        STRUCTURAL,
        ENVELOPE,
        HOT_AIR_BURNER,
        STEAM_VENT,
        PROPELLER_WOODEN,
        PROPELLER_ANDESITE,
        PROPELLER_SMART,
        PROPELLER_GYRO,
        LEVITITE,
        WHEEL_MOUNT,
        HELM,
        THROTTLE_LEVER,
        KINETIC_SHAFT,
        SEAT
    }

    public record BlockEntry(int x, int y, int z, String blockId, BlockRole role, double mass, int facingOrdinal) {
        public VoxelPos pos() {
            return new VoxelPos(x, y, z);
        }
    }

    private static final Gson GSON = new GsonBuilder().create();
    private final List<BlockEntry> blocks = new ArrayList<>();
    private transient MassProperties.Result massProperties;
    private transient BalloonVolumeSolver.BalloonCavity balloonCavity;

    public void addBlock(BlockEntry entry) {
        blocks.add(entry);
        massProperties = null;
        balloonCavity = null;
    }

    public List<BlockEntry> getBlocks() {
        return Collections.unmodifiableList(blocks);
    }

    public int getBlockCount() {
        return blocks.size();
    }

    public MassProperties.Result getMassProperties() {
        if (massProperties == null) {
            Map<VoxelPos, Double> map = new HashMap<>();
            for (BlockEntry b : blocks) {
                map.put(b.pos(), b.mass());
            }
            massProperties = MassProperties.compute(map);
        }
        return massProperties;
    }

    public BalloonVolumeSolver.BalloonCavity getBalloonCavity() {
        if (balloonCavity == null) {
            Set<VoxelPos> envelopes = new HashSet<>();
            Set<VoxelPos> solids = new HashSet<>();
            for (BlockEntry b : blocks) {
                solids.add(b.pos());
                if (b.role() == BlockRole.ENVELOPE) {
                    envelopes.add(b.pos());
                }
            }
            balloonCavity = BalloonVolumeSolver.detectCavity(envelopes, solids);
        }
        return balloonCavity;
    }

    public List<BlockEntry> getBlocksByRole(BlockRole role) {
        List<BlockEntry> result = new ArrayList<>();
        for (BlockEntry b : blocks) {
            if (b.role() == role) result.add(b);
        }
        return result;
    }

    public int countRole(BlockRole role) {
        int c = 0;
        for (BlockEntry b : blocks) {
            if (b.role() == role) c++;
        }
        return c;
    }

    public double estimateFrontalArea() {
        Set<Long> xyProj = new HashSet<>();
        for (BlockEntry b : blocks) {
            xyProj.add((((long) b.x()) << 32) | (b.y() & 0xFFFFFFFFL));
        }
        return Math.max(1.0, xyProj.size());
    }

    public double estimateWingArea() {
        int wingBlocks = 0;
        for (BlockEntry b : blocks) {
            if (b.role() == BlockRole.ENVELOPE || b.blockId().contains("sail") || b.blockId().contains("slab")) {
                wingBlocks++;
            }
        }
        return wingBlocks * 0.65;
    }

    public String toJson() {
        return GSON.toJson(blocks);
    }

    public static ContraptionBlueprint fromJson(String json) {
        ContraptionBlueprint bp = new ContraptionBlueprint();
        if (json == null || json.isBlank()) return bp;
        BlockEntry[] arr = GSON.fromJson(json, BlockEntry[].class);
        if (arr != null) {
            for (BlockEntry e : arr) {
                bp.addBlock(e);
            }
        }
        return bp;
    }
}
