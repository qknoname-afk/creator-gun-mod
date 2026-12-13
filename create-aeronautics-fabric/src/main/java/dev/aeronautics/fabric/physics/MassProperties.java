package dev.aeronautics.fabric.physics;

import org.joml.Matrix3d;
import org.joml.Vector3d;

import java.util.Map;

/**
 * Computes total mass, center of mass, and 3x3 inertia tensor for a block-assembled contraption
 * using the parallel-axis theorem for unit-cube voxel cells.
 */
public final class MassProperties {
    public record VoxelPos(int x, int y, int z) {}

    public record Result(double totalMass, Vector3d centerOfMass, Matrix3d inertiaTensor) {}

    private MassProperties() {}

    public static Result compute(Map<VoxelPos, Double> blockMasses) {
        if (blockMasses.isEmpty()) {
            return new Result(100.0, new Vector3d(), new Matrix3d().identity().scale(100.0));
        }

        double totalMass = 0.0;
        Vector3d weightedPos = new Vector3d();
        for (var entry : blockMasses.entrySet()) {
            double m = Math.max(0.5, entry.getValue());
            VoxelPos p = entry.getKey();
            totalMass += m;
            weightedPos.add(m * (p.x() + 0.5), m * (p.y() + 0.5), m * (p.z() + 0.5));
        }

        Vector3d com = weightedPos.div(totalMass);

        double ixx = 0, iyy = 0, izz = 0;
        double ixy = 0, ixz = 0, iyz = 0;

        for (var entry : blockMasses.entrySet()) {
            double m = Math.max(0.5, entry.getValue());
            VoxelPos p = entry.getKey();
            double rx = (p.x() + 0.5) - com.x;
            double ry = (p.y() + 0.5) - com.y;
            double rz = (p.z() + 0.5) - com.z;

            // Unit cube self-inertia = (1/6) * m * s^2 (s = 1)
            double cubeI = m / 6.0;
            ixx += cubeI + m * (ry * ry + rz * rz);
            iyy += cubeI + m * (rx * rx + rz * rz);
            izz += cubeI + m * (rx * rx + ry * ry);
            ixy -= m * rx * ry;
            ixz -= m * rx * rz;
            iyz -= m * ry * rz;
        }

        Matrix3d inertia = new Matrix3d(
                Math.max(1.0, ixx), ixy, ixz,
                ixy, Math.max(1.0, iyy), iyz,
                ixz, iyz, Math.max(1.0, izz)
        );
        return new Result(totalMass, com, inertia);
    }
}
