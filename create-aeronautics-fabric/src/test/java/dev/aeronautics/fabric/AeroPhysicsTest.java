package dev.aeronautics.fabric;

import dev.aeronautics.fabric.aerodynamics.AerodynamicModel;
import dev.aeronautics.fabric.aerodynamics.BalloonVolumeSolver;
import dev.aeronautics.fabric.contraptions.ContraptionBlueprint;
import dev.aeronautics.fabric.physics.MassProperties;
import dev.aeronautics.fabric.physics.MassProperties.VoxelPos;
import dev.aeronautics.fabric.physics.RigidBodyState;
import dev.aeronautics.fabric.propulsion.KineticPowerNetwork;
import dev.aeronautics.fabric.propulsion.PropellerPhysics;
import dev.aeronautics.fabric.propulsion.WheelPhysics;
import org.joml.Vector3d;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class AeroPhysicsTest {

    @Test
    void massPropertiesComputesSymmetricCenterAndInertia() {
        Map<VoxelPos, Double> blocks = new HashMap<>();
        blocks.put(new VoxelPos(-1, 0, 0), 10.0);
        blocks.put(new VoxelPos(1, 0, 0), 10.0);
        MassProperties.Result res = MassProperties.compute(blocks);

        assertEquals(20.0, res.totalMass(), 1e-6);
        assertEquals(0.5, res.centerOfMass().x, 1e-6);
        assertTrue(res.inertiaTensor().m11 > res.inertiaTensor().m00, "Y inertia must exceed X inertia for X-separated masses");
    }

    @Test
    void balloonVolumeSolverDetectsEnclosedCavityAndGeneratesLift() {
        // 5x4x5 hollow canopy open at the bottom (y=0)
        Set<VoxelPos> envelopes = new HashSet<>();
        for (int x = 0; x <= 4; x++) {
            for (int z = 0; z <= 4; z++) {
                envelopes.add(new VoxelPos(x, 3, z)); // roof
                for (int y = 0; y <= 2; y++) {
                    if (x == 0 || x == 4 || z == 0 || z == 4) {
                        envelopes.add(new VoxelPos(x, y, z)); // walls
                    }
                }
            }
        }
        BalloonVolumeSolver.BalloonCavity cavity = BalloonVolumeSolver.detectCavity(envelopes, envelopes);
        assertEquals(27, cavity.volumeBlocks(), "3x3x3 interior cavity should be detected");

        BalloonVolumeSolver solver = new BalloonVolumeSolver();
        double lift = 0.0;
        for (int i = 0; i < 40; i++) {
            lift = solver.stepThermodynamicsAndLift(cavity, 2, 1.0, false, 80.0, 9.81, 0.05);
        }
        assertTrue(solver.getInternalTempK() > BalloonVolumeSolver.AMBIENT_TEMP_K + 20.0);
        assertTrue(lift > 500.0, "Heated 27-block balloon must produce substantial upward lift");
    }

    @Test
    void propellerThrustScalesWithRpmAndType() {
        double wooden = PropellerPhysics.computeThrust(PropellerPhysics.PropellerType.WOODEN, 128, 22, 0, 64);
        double gyro = PropellerPhysics.computeThrust(PropellerPhysics.PropellerType.GYROSCOPIC, 256, 22, 0, 64);
        assertTrue(wooden > 0.0);
        assertTrue(gyro > wooden * 3.0);
    }

    @Test
    void rigidBodyIntegratesForcesAndCollisionImpulse() {
        RigidBodyState body = new RigidBodyState();
        body.position.set(0, 1.0, 0);
        body.linearVelocity.set(0, -10.0, 0);
        body.resolveCollisionImpulse(new Vector3d(0, 0, 0), new Vector3d(0, 1, 0), 0.2, 0.5, 0.5);
        assertTrue(body.linearVelocity.y > 0.0, "Bounce impulse should reverse downward velocity");
    }

    @Test
    void aerodynamicDragOpposesMotion() {
        RigidBodyState body = new RigidBodyState();
        body.linearVelocity.set(0, 0, 20.0);
        AerodynamicModel.applyAerodynamics(body, 6.0, 4.0, 100.0);
        body.integrate(0.1);
        assertTrue(body.linearVelocity.z < 20.0, "Aerodynamic drag should decelerate forward motion");
        assertTrue(body.linearVelocity.y > 0.0, "Cambered wing area should generate positive lift");
    }

    @Test
    void wheelSuspensionProducesUpwardSupportAndDrive() {
        WheelPhysics.SuspensionResult res = WheelPhysics.evaluateWheel(
                1.2, 0.6, 0.4, 2000.0, 250.0,
                new Vector3d(0, 1, 0), new Vector3d(0, 0, 1), new Vector3d(1, 0, 0),
                new Vector3d(0, 0, 0), 1.0, false, 0.05
        );
        assertTrue(res.worldForce().y > 500.0);
        assertTrue(res.worldForce().z > 100.0);
    }

    @Test
    void blueprintJsonRoundTripAndKineticNetwork() {
        ContraptionBlueprint bp = new ContraptionBlueprint();
        bp.addBlock(new ContraptionBlueprint.BlockEntry(0, 0, 0, "create_aeronautics:physics_assembler", ContraptionBlueprint.BlockRole.STRUCTURAL, 40, 0));
        bp.addBlock(new ContraptionBlueprint.BlockEntry(0, 0, 1, "create_aeronautics:smart_propeller", ContraptionBlueprint.BlockRole.PROPELLER_SMART, 65, 0));
        ContraptionBlueprint restored = ContraptionBlueprint.fromJson(bp.toJson());
        assertEquals(2, restored.getBlockCount());

        KineticPowerNetwork net = new KineticPowerNetwork();
        net.recalculate(2, 1, 0.75, true);
        assertFalse(net.isOverstressed());
        assertEquals(192.0, net.getTargetRpm(), 1e-3);
    }
}
