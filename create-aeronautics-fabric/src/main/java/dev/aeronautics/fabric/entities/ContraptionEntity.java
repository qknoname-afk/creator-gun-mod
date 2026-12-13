package dev.aeronautics.fabric.entities;

import dev.aeronautics.fabric.aerodynamics.AerodynamicModel;
import dev.aeronautics.fabric.aerodynamics.BalloonVolumeSolver;
import dev.aeronautics.fabric.config.AeroConfig;
import dev.aeronautics.fabric.contraptions.ContraptionBlueprint;
import dev.aeronautics.fabric.controls.VehicleControlInput;
import dev.aeronautics.fabric.physics.MassProperties;
import dev.aeronautics.fabric.physics.RigidBodyState;
import dev.aeronautics.fabric.propulsion.KineticPowerNetwork;
import dev.aeronautics.fabric.propulsion.PropellerPhysics;
import dev.aeronautics.fabric.propulsion.WheelPhysics;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;

import java.util.HashMap;
import java.util.Map;

/**
 * Server-authoritative 6-DOF rigid-body flying/wheeled contraption entity.
 * Integrates buoyancy, propellers, levitite, aerodynamic drag/lift, wheel suspension,
 * kinetic power network, collision response, and persistence.
 */
public class ContraptionEntity extends Entity {
    private static final EntityDataAccessor<String> DATA_BLUEPRINT =
            SynchedEntityData.defineId(ContraptionEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Float> DATA_QUAT_X =
            SynchedEntityData.defineId(ContraptionEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_QUAT_Y =
            SynchedEntityData.defineId(ContraptionEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_QUAT_Z =
            SynchedEntityData.defineId(ContraptionEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_QUAT_W =
            SynchedEntityData.defineId(ContraptionEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_BALLOON_TEMP =
            SynchedEntityData.defineId(ContraptionEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_RPM =
            SynchedEntityData.defineId(ContraptionEntity.class, EntityDataSerializers.FLOAT);

    private ContraptionBlueprint blueprint = new ContraptionBlueprint();
    private final RigidBodyState rigidBody = new RigidBodyState();
    private final BalloonVolumeSolver balloonSolver = new BalloonVolumeSolver();
    private final KineticPowerNetwork kineticNetwork = new KineticPowerNetwork();
    private VehicleControlInput currentInput = VehicleControlInput.ZERO;
    private final Map<Integer, Double> wheelCompressions = new HashMap<>();

    public ContraptionEntity(EntityType<? extends ContraptionEntity> type, Level level) {
        super(type, level);
        this.blocksBuilding = true;
    }

    public void initializeFromBlueprint(ContraptionBlueprint bp, double x, double y, double z) {
        this.blueprint = bp;
        MassProperties.Result mp = bp.getMassProperties();
        this.rigidBody.setMassProperties(mp.totalMass(), mp.centerOfMass(), mp.inertiaTensor());
        this.rigidBody.position.set(x, y, z);
        this.rigidBody.maxLinearSpeed = AeroConfig.get().maxLinearSpeed;
        this.setPos(x, y, z);
        this.entityData.set(DATA_BLUEPRINT, bp.toJson());
        syncOrientationData();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_BLUEPRINT, "[]");
        builder.define(DATA_QUAT_X, 0.0f);
        builder.define(DATA_QUAT_Y, 0.0f);
        builder.define(DATA_QUAT_Z, 0.0f);
        builder.define(DATA_QUAT_W, 1.0f);
        builder.define(DATA_BALLOON_TEMP, (float) BalloonVolumeSolver.AMBIENT_TEMP_K);
        builder.define(DATA_RPM, 0.0f);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide()) {
            // Pull synced quaternion & blueprint on client
            String bpJson = this.entityData.get(DATA_BLUEPRINT);
            if (blueprint.getBlockCount() == 0 && bpJson != null && bpJson.length() > 2) {
                blueprint = ContraptionBlueprint.fromJson(bpJson);
            }
            rigidBody.orientation.set(
                    this.entityData.get(DATA_QUAT_X),
                    this.entityData.get(DATA_QUAT_Y),
                    this.entityData.get(DATA_QUAT_Z),
                    this.entityData.get(DATA_QUAT_W)
            ).normalize();
            balloonSolver.setInternalTempK(this.entityData.get(DATA_BALLOON_TEMP));
            return;
        }

        if (getFirstPassenger() == null) {
            currentInput = VehicleControlInput.ZERO;
        }

        stepServerPhysics(1.0 / 20.0);
    }

    private void stepServerPhysics(double tickDt) {
        AeroConfig cfg = AeroConfig.get();
        int substeps = Math.max(1, cfg.physicsSubsteps);
        double dt = tickDt / substeps;

        int shaftCount = blueprint.countRole(ContraptionBlueprint.BlockRole.KINETIC_SHAFT);
        int propCount = blueprint.countRole(ContraptionBlueprint.BlockRole.PROPELLER_WOODEN)
                + blueprint.countRole(ContraptionBlueprint.BlockRole.PROPELLER_ANDESITE)
                + blueprint.countRole(ContraptionBlueprint.BlockRole.PROPELLER_SMART)
                + blueprint.countRole(ContraptionBlueprint.BlockRole.PROPELLER_GYRO);
        int burnerCount = blueprint.countRole(ContraptionBlueprint.BlockRole.HOT_AIR_BURNER);
        int levititeCount = blueprint.countRole(ContraptionBlueprint.BlockRole.LEVITITE);

        boolean engineActive = Math.abs(currentInput.throttle()) > 0.01f;
        kineticNetwork.recalculate(shaftCount, propCount, currentInput.throttle(), engineActive);
        double rpm = kineticNetwork.getTargetRpm();

        BalloonVolumeSolver.BalloonCavity cavity = blueprint.getBalloonCavity();
        double frontalArea = blueprint.estimateFrontalArea();
        double wingArea = blueprint.estimateWingArea();

        for (int s = 0; s < substeps; s++) {
            // 1. Gravity
            rigidBody.applyWorldForce(new Vector3d(0.0, -rigidBody.mass * cfg.gravity, 0.0));

            // 2. Hot-Air Balloon Buoyancy
            if (cfg.enableHotAirBuoyancy && cavity.volumeBlocks() > 0) {
                double lift = balloonSolver.stepThermodynamicsAndLift(
                        cavity, burnerCount, currentInput.burner(),
                        currentInput.brakeOrVent(), rigidBody.position.y, cfg.gravity, dt
                );
                rigidBody.applyWorldForceAtLocalPoint(new Vector3d(0.0, lift, 0.0), cavity.centroidLocal());
            }

            // 3. Levitite anti-gravity buoyancy
            if (levititeCount > 0) {
                double levLift = levititeCount * cfg.levititeLiftPerBlock;
                rigidBody.applyWorldForce(new Vector3d(0.0, levLift, 0.0));
            }

            // 4. Propeller thrust (per propeller block)
            double forwardSpeed = rigidBody.linearVelocity.dot(rigidBody.getForwardWorld());
            for (ContraptionBlueprint.BlockEntry b : blueprint.getBlocks()) {
                PropellerPhysics.PropellerType pType = switch (b.role()) {
                    case PROPELLER_WOODEN -> PropellerPhysics.PropellerType.WOODEN;
                    case PROPELLER_ANDESITE -> PropellerPhysics.PropellerType.ANDESITE;
                    case PROPELLER_SMART -> PropellerPhysics.PropellerType.SMART;
                    case PROPELLER_GYRO -> PropellerPhysics.PropellerType.GYROSCOPIC;
                    default -> null;
                };
                if (pType != null) {
                    Vector3d localThrust = PropellerPhysics.computeLocalThrustVector(
                            pType, new Vector3d(0, 0, 1), rpm, 22.0, forwardSpeed, rigidBody.position.y
                    );
                    rigidBody.applyLocalForceAtLocalPoint(localThrust, new Vector3d(b.x() + 0.5, b.y() + 0.5, b.z() + 0.5));
                }
            }

            // 5. Pilot control torque (pitch, yaw, roll) + self-righting attitude damping
            double torqueScale = Math.max(450.0, rigidBody.mass * 2.5);
            rigidBody.applyLocalTorque(new Vector3d(
                    currentInput.pitch() * torqueScale,
                    currentInput.yaw() * torqueScale,
                    currentInput.roll() * torqueScale
            ));

            // 6. Aerodynamic drag & wing lift
            if (cfg.enableAerodynamicLift) {
                AerodynamicModel.applyAerodynamics(rigidBody, frontalArea, wingArea, rigidBody.position.y);
            }

            // 7. Offroad Wheel Suspension & Traction
            if (cfg.enableWheelSuspension) {
                int wIdx = 0;
                Vector3d worldUp = new Vector3d(0, 1, 0);
                Vector3d fwd = rigidBody.getForwardWorld();
                Vector3d right = rigidBody.getRightWorld();
                for (ContraptionBlueprint.BlockEntry w : blueprint.getBlocksByRole(ContraptionBlueprint.BlockRole.WHEEL_MOUNT)) {
                    Vector3d localWheel = new Vector3d(w.x() + 0.5, w.y(), w.z() + 0.5);
                    Vector3d worldWheel = rigidBody.localToWorld(localWheel);
                    double restLen = 1.25;
                    double hitDist = probeGroundDistance(worldWheel, restLen);
                    double prevComp = wheelCompressions.getOrDefault(wIdx, 0.0);
                    Vector3d ptVel = rigidBody.getPointVelocityWorld(localWheel);
                    WheelPhysics.SuspensionResult res = WheelPhysics.evaluateWheel(
                            restLen, hitDist, prevComp,
                            rigidBody.mass * 14.0, rigidBody.mass * 3.2,
                            worldUp, fwd, right, ptVel,
                            currentInput.throttle(), currentInput.brakeOrVent(), dt
                    );
                    wheelCompressions.put(wIdx, res.compression());
                    if (res.worldForce().lengthSquared() > 1e-6) {
                        rigidBody.applyWorldForceAtLocalPoint(res.worldForce(), localWheel);
                    }
                    wIdx++;
                }
            }

            // 8. Integrate 6-DOF state
            rigidBody.integrate(dt);

            // 9. World ground collision resolution
            double groundY = findGroundHeight(rigidBody.position.x, rigidBody.position.y, rigidBody.position.z);
            double minClearance = 0.6;
            if (rigidBody.position.y < groundY + minClearance) {
                double pen = (groundY + minClearance) - rigidBody.position.y;
                rigidBody.resolveCollisionImpulse(
                        new Vector3d(rigidBody.position.x, groundY, rigidBody.position.z),
                        new Vector3d(0, 1, 0),
                        pen, 0.12, 0.75
                );
            }
        }

        // Apply authoritative position & velocity to MC Entity
        this.setPos(rigidBody.position.x, rigidBody.position.y, rigidBody.position.z);
        this.setDeltaMovement(rigidBody.linearVelocity.x / 20.0, rigidBody.linearVelocity.y / 20.0, rigidBody.linearVelocity.z / 20.0);
        syncOrientationData();
    }

    private double probeGroundDistance(Vector3d worldOrigin, double maxDist) {
        int bx = (int) Math.floor(worldOrigin.x);
        int bz = (int) Math.floor(worldOrigin.z);
        int startY = (int) Math.floor(worldOrigin.y);
        for (int dy = 0; dy <= (int) Math.ceil(maxDist) + 1; dy++) {
            BlockPos bp = new BlockPos(bx, startY - dy, bz);
            if (!level().getBlockState(bp).isAir()) {
                double topY = bp.getY() + 1.0;
                double dist = worldOrigin.y - topY;
                if (dist >= 0 && dist < maxDist) return dist;
            }
        }
        return maxDist;
    }

    private double findGroundHeight(double x, double y, double z) {
        int bx = (int) Math.floor(x);
        int bz = (int) Math.floor(z);
        int startY = (int) Math.floor(y);
        for (int dy = 0; dy < 4; dy++) {
            BlockPos bp = new BlockPos(bx, startY - dy, bz);
            if (!level().getBlockState(bp).isAir()) {
                return bp.getY() + 1.0;
            }
        }
        return level().getMinY();
    }

    private void syncOrientationData() {
        this.entityData.set(DATA_QUAT_X, (float) rigidBody.orientation.x);
        this.entityData.set(DATA_QUAT_Y, (float) rigidBody.orientation.y);
        this.entityData.set(DATA_QUAT_Z, (float) rigidBody.orientation.z);
        this.entityData.set(DATA_QUAT_W, (float) rigidBody.orientation.w);
        this.entityData.set(DATA_BALLOON_TEMP, (float) balloonSolver.getInternalTempK());
        this.entityData.set(DATA_RPM, (float) kineticNetwork.getTargetRpm());
    }

    public void applyPilotInput(VehicleControlInput input) {
        this.currentInput = input.clamped();
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
        if (!this.level().isClientSide()) {
            if (!this.hasPassenger(player)) {
                player.startRiding(this);
                return InteractionResult.CONSUME;
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        String json = input.getStringOr("Blueprint", "[]");
        this.blueprint = ContraptionBlueprint.fromJson(json);
        MassProperties.Result mp = blueprint.getMassProperties();
        this.rigidBody.setMassProperties(mp.totalMass(), mp.centerOfMass(), mp.inertiaTensor());
        this.rigidBody.position.set(this.getX(), this.getY(), this.getZ());
        this.rigidBody.orientation.set(
                input.getFloatOr("QuatX", 0f),
                input.getFloatOr("QuatY", 0f),
                input.getFloatOr("QuatZ", 0f),
                input.getFloatOr("QuatW", 1f)
        ).normalize();
        this.balloonSolver.setInternalTempK(input.getDoubleOr("BalloonTempK", BalloonVolumeSolver.AMBIENT_TEMP_K));
        this.entityData.set(DATA_BLUEPRINT, json);
        syncOrientationData();
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        output.putString("Blueprint", blueprint.toJson());
        output.putFloat("QuatX", (float) rigidBody.orientation.x);
        output.putFloat("QuatY", (float) rigidBody.orientation.y);
        output.putFloat("QuatZ", (float) rigidBody.orientation.z);
        output.putFloat("QuatW", (float) rigidBody.orientation.w);
        output.putDouble("BalloonTempK", balloonSolver.getInternalTempK());
    }

    public ContraptionBlueprint getBlueprint() {
        return blueprint;
    }

    public RigidBodyState getRigidBody() {
        return rigidBody;
    }

    public BalloonVolumeSolver getBalloonSolver() {
        return balloonSolver;
    }

    public KineticPowerNetwork getKineticNetwork() {
        return kineticNetwork;
    }

    public float getSyncedRpm() {
        return this.entityData.get(DATA_RPM);
    }

    public float getSyncedBalloonTemp() {
        return this.entityData.get(DATA_BALLOON_TEMP);
    }
}
