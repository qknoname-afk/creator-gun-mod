package dev.aeronautics.fabric.aerodynamics;

import dev.aeronautics.fabric.physics.MassProperties.VoxelPos;
import org.joml.Vector3d;

import java.util.*;

/**
 * Enclosed-cavity hot-air balloon volume solver and thermodynamic buoyancy simulator.
 * Models Create Aeronautics' BalloonGraph: detects enclosed air cavities bounded by
 * envelope blocks on top/sides, computes cavity volume & centroid, tracks internal temperature
 * heated by Hot Air Burners and vented by Steam Vents, and outputs buoyant lift force.
 */
public class BalloonVolumeSolver {
    public static final double AMBIENT_TEMP_K = 293.15; // 20 C
    public static final double MAX_HOT_AIR_TEMP_K = 430.0; // ~157 C
    public static final double SEA_LEVEL_AIR_DENSITY = 1.225; // kg/m^3

    public record BalloonCavity(int volumeBlocks, Vector3d centroidLocal, int surfaceArea) {}

    private double internalTempK = AMBIENT_TEMP_K;

    public double getInternalTempK() {
        return internalTempK;
    }

    public void setInternalTempK(double tempK) {
        this.internalTempK = Math.max(AMBIENT_TEMP_K, Math.min(MAX_HOT_AIR_TEMP_K, tempK));
    }

    /**
     * Scans air cells inside the bounding box of envelope blocks that have an envelope roof
     * overhead and are laterally enclosed (cannot escape horizontally to the exterior).
     */
    public static BalloonCavity detectCavity(Set<VoxelPos> envelopeBlocks, Set<VoxelPos> allSolidBlocks) {
        if (envelopeBlocks.isEmpty()) {
            return new BalloonCavity(0, new Vector3d(), 0);
        }

        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
        for (VoxelPos p : envelopeBlocks) {
            minX = Math.min(minX, p.x());
            minY = Math.min(minY, p.y());
            minZ = Math.min(minZ, p.z());
            maxX = Math.max(maxX, p.x());
            maxY = Math.max(maxY, p.y());
            maxZ = Math.max(maxZ, p.z());
        }

        // Pad bounding box by 1 on all sides to flood-fill exterior air
        int pMinX = minX - 1, pMaxX = maxX + 1;
        int pMinY = minY - 1, pMaxY = maxY + 1;
        int pMinZ = minZ - 1, pMaxZ = maxZ + 1;

        Set<VoxelPos> exterior = new HashSet<>();
        ArrayDeque<VoxelPos> queue = new ArrayDeque<>();
        VoxelPos start = new VoxelPos(pMinX, pMaxY, pMinZ);
        exterior.add(start);
        queue.add(start);

        // Hot air rises: exterior air leaks sideways and upward, NOT downward through an open bottom skirt
        int[][] dirs = {{1,0,0},{-1,0,0},{0,1,0},{0,0,1},{0,0,-1}};
        // Also allow exterior flood from top layer and side boundaries
        for (int x = pMinX; x <= pMaxX; x++) {
            for (int y = pMinY; y <= pMaxY; y++) {
                for (int z = pMinZ; z <= pMaxZ; z++) {
                    boolean onBoundary = x == pMinX || x == pMaxX || y == pMaxY || z == pMinZ || z == pMaxZ;
                    if (onBoundary) {
                        VoxelPos bp = new VoxelPos(x, y, z);
                        if (!allSolidBlocks.contains(bp) && exterior.add(bp)) {
                            queue.add(bp);
                        }
                    }
                }
            }
        }

        while (!queue.isEmpty()) {
            VoxelPos cur = queue.poll();
            // Flood sideways and downward from top/sides to find all cells NOT trapped under an envelope canopy
            int[][] floodDirs = {{1,0,0},{-1,0,0},{0,-1,0},{0,0,1},{0,0,-1}};
            for (int[] d : floodDirs) {
                int nx = cur.x() + d[0];
                int ny = cur.y() + d[1];
                int nz = cur.z() + d[2];
                if (nx < pMinX || nx > pMaxX || ny < pMinY || ny > pMaxY || nz < pMinZ || nz > pMaxZ) continue;
                VoxelPos next = new VoxelPos(nx, ny, nz);
                if (!allSolidBlocks.contains(next) && exterior.add(next)) {
                    queue.add(next);
                }
            }
        }

        // Any air cell strictly inside the envelope bounds that wasn't reached from top/sides is trapped hot air!
        int volume = 0;
        Vector3d sum = new Vector3d();
        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    VoxelPos p = new VoxelPos(x, y, z);
                    if (!allSolidBlocks.contains(p) && !exterior.contains(p)) {
                        volume++;
                        sum.add(x + 0.5, y + 0.5, z + 0.5);
                    }
                }
            }
        }

        Vector3d centroid = volume > 0 ? sum.div(volume) : new Vector3d();
        return new BalloonCavity(volume, centroid, envelopeBlocks.size());
    }

    /**
     * Updates hot air temperature and computes upward buoyant lift force (Newtons).
     */
    public double stepThermodynamicsAndLift(
            BalloonCavity cavity,
            int activeBurnerCount,
            double burnerThrottle,
            boolean ventOpen,
            double altitudeY,
            double gravity,
            double dt
    ) {
        if (cavity.volumeBlocks() <= 0) {
            internalTempK = AMBIENT_TEMP_K;
            return 0.0;
        }

        // Heating from burners vs natural cooling + optional steam vent
        double heatInput = activeBurnerCount * Math.max(0.0, Math.min(1.0, burnerThrottle)) * 28.0;
        double coolingRate = 0.045 * (internalTempK - AMBIENT_TEMP_K);
        double ventRate = ventOpen ? 0.35 * (internalTempK - AMBIENT_TEMP_K) : 0.0;

        internalTempK += (heatInput - coolingRate - ventRate) * dt;
        internalTempK = Math.max(AMBIENT_TEMP_K, Math.min(MAX_HOT_AIR_TEMP_K, internalTempK));

        // Ideal gas law buoyancy: rho_hot / rho_ambient = T_ambient / T_hot
        double altDensityFactor = Math.max(0.15, Math.exp(-Math.max(0.0, altitudeY - 64.0) / 320.0));
        double rhoAmbient = SEA_LEVEL_AIR_DENSITY * altDensityFactor;
        double deltaRho = rhoAmbient * (1.0 - (AMBIENT_TEMP_K / internalTempK));

        // Scale lift so realistic Minecraft airships (30-300 volume blocks) lift wooden/envelope hulls smoothly
        double gameLiftMultiplier = 18.0;
        return cavity.volumeBlocks() * deltaRho * gravity * gameLiftMultiplier;
    }
}
