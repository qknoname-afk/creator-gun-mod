package dev.aeronautics.fabric.physics;

import org.joml.Matrix3d;
import org.joml.Quaterniond;
import org.joml.Vector3d;

/**
 * 6-DOF rigid body state and semi-implicit symplectic integrator for assembled contraptions.
 * Reconstructs the core rigid-body dynamics of Sable / Create Aeronautics natively for Fabric 26.4.
 */
public class RigidBodyState {
    public final Vector3d position = new Vector3d();
    public final Vector3d linearVelocity = new Vector3d();
    public final Quaterniond orientation = new Quaterniond();
    public final Vector3d angularVelocity = new Vector3d();

    public final Vector3d centerOfMassLocal = new Vector3d();
    public double mass = 100.0;
    public double invMass = 0.01;
    public final Matrix3d localInertia = new Matrix3d().identity().scale(100.0);
    public final Matrix3d localInvInertia = new Matrix3d().identity().scale(0.01);

    private final Vector3d forceAccum = new Vector3d();
    private final Vector3d torqueAccum = new Vector3d();

    public double linearDamping = 0.08;
    public double angularDamping = 0.35;
    public double maxLinearSpeed = 60.0;
    public double maxAngularSpeed = 4.0;

    public void setMassProperties(double mass, Vector3d comLocal, Matrix3d inertiaTensor) {
        this.mass = Math.max(1.0, mass);
        this.invMass = 1.0 / this.mass;
        this.centerOfMassLocal.set(comLocal);
        this.localInertia.set(inertiaTensor);
        Matrix3d inv = new Matrix3d(inertiaTensor);
        if (Math.abs(inv.determinant()) < 1e-6) {
            inv.identity().scale(1.0 / Math.max(1.0, this.mass));
        } else {
            inv.invert();
        }
        this.localInvInertia.set(inv);
    }

    public void applyWorldForce(Vector3d force) {
        forceAccum.add(force);
    }

    public void applyWorldForceAtLocalPoint(Vector3d worldForce, Vector3d localPoint) {
        forceAccum.add(worldForce);
        Vector3d rLocal = new Vector3d(localPoint).sub(centerOfMassLocal);
        Vector3d rWorld = orientation.transform(rLocal);
        Vector3d torque = new Vector3d(rWorld).cross(worldForce);
        torqueAccum.add(torque);
    }

    public void applyLocalForceAtLocalPoint(Vector3d localForce, Vector3d localPoint) {
        Vector3d worldForce = orientation.transform(new Vector3d(localForce));
        applyWorldForceAtLocalPoint(worldForce, localPoint);
    }

    public void applyWorldTorque(Vector3d torque) {
        torqueAccum.add(torque);
    }

    public void applyLocalTorque(Vector3d localTorque) {
        torqueAccum.add(orientation.transform(new Vector3d(localTorque)));
    }

    public Vector3d localToWorld(Vector3d localPos) {
        return orientation.transform(new Vector3d(localPos).sub(centerOfMassLocal)).add(position);
    }

    public Vector3d worldToLocal(Vector3d worldPos) {
        Quaterniond invQ = new Quaterniond(orientation).conjugate();
        return invQ.transform(new Vector3d(worldPos).sub(position)).add(centerOfMassLocal);
    }

    public Vector3d getPointVelocityWorld(Vector3d localPoint) {
        Vector3d rWorld = orientation.transform(new Vector3d(localPoint).sub(centerOfMassLocal));
        return new Vector3d(angularVelocity).cross(rWorld).add(linearVelocity);
    }

    /**
     * Advances the rigid body by dt seconds using semi-implicit Euler integration
     * with world-space transformed inverse inertia tensor.
     */
    public void integrate(double dt) {
        if (dt <= 0.0) return;

        // Linear velocity update
        linearVelocity.fma(dt * invMass, forceAccum);
        double linDamp = Math.max(0.0, 1.0 - linearDamping * dt);
        linearVelocity.mul(linDamp);

        double speed = linearVelocity.length();
        if (speed > maxLinearSpeed) {
            linearVelocity.mul(maxLinearSpeed / speed);
        }

        // World-space inverse inertia tensor: R * I_local^-1 * R^T
        Matrix3d rot = new Matrix3d().set(orientation);
        Matrix3d rotT = new Matrix3d(rot).transpose();
        Matrix3d worldInvInertia = new Matrix3d(rot).mul(localInvInertia).mul(rotT);

        // Angular velocity update
        Vector3d angAccel = worldInvInertia.transform(new Vector3d(torqueAccum));
        angularVelocity.fma(dt, angAccel);
        double angDamp = Math.max(0.0, 1.0 - angularDamping * dt);
        angularVelocity.mul(angDamp);

        double angSpeed = angularVelocity.length();
        if (angSpeed > maxAngularSpeed) {
            angularVelocity.mul(maxAngularSpeed / angSpeed);
        }

        // Position integration
        position.fma(dt, linearVelocity);

        // Orientation quaternion integration: q' = q + 0.5 * dt * (0, w) * q
        Quaterniond omegaQ = new Quaterniond(angularVelocity.x, angularVelocity.y, angularVelocity.z, 0.0);
        omegaQ.mul(orientation);
        orientation.x += 0.5 * dt * omegaQ.x;
        orientation.y += 0.5 * dt * omegaQ.y;
        orientation.z += 0.5 * dt * omegaQ.z;
        orientation.w += 0.5 * dt * omegaQ.w;
        orientation.normalize();

        clearAccumulators();
    }

    /**
     * Applies a collision impulse at a world contact point with given normal and restitution.
     */
    public void resolveCollisionImpulse(Vector3d worldContactPoint, Vector3d normal, double penetrationDepth, double restitution, double friction) {
        // Positional correction (Baumgarte)
        if (penetrationDepth > 0.001) {
            position.fma(penetrationDepth * 0.8, normal);
        }

        Vector3d r = new Vector3d(worldContactPoint).sub(position);
        Vector3d pointVel = new Vector3d(angularVelocity).cross(r).add(linearVelocity);
        double velAlongNormal = pointVel.dot(normal);
        if (velAlongNormal > 0.0) {
            return; // Separating
        }

        Matrix3d rot = new Matrix3d().set(orientation);
        Matrix3d worldInvInertia = new Matrix3d(rot).mul(localInvInertia).mul(new Matrix3d(rot).transpose());

        Vector3d rCrossN = new Vector3d(r).cross(normal);
        Vector3d angularTerm = worldInvInertia.transform(new Vector3d(rCrossN)).cross(r);
        double denom = invMass + angularTerm.dot(normal);
        if (denom < 1e-8) return;

        double j = -(1.0 + restitution) * velAlongNormal / denom;
        Vector3d impulse = new Vector3d(normal).mul(j);

        linearVelocity.fma(invMass, impulse);
        angularVelocity.add(worldInvInertia.transform(new Vector3d(r).cross(impulse)));

        // Coulomb friction impulse
        Vector3d tangent = new Vector3d(pointVel).fma(-velAlongNormal, normal);
        if (tangent.lengthSquared() > 1e-8) {
            tangent.normalize();
            double jt = -pointVel.dot(tangent) / denom;
            double maxFriction = j * friction;
            jt = Math.max(-maxFriction, Math.min(maxFriction, jt));
            Vector3d frictionImpulse = new Vector3d(tangent).mul(jt);
            linearVelocity.fma(invMass, frictionImpulse);
            angularVelocity.add(worldInvInertia.transform(new Vector3d(r).cross(frictionImpulse)));
        }
    }

    public void clearAccumulators() {
        forceAccum.zero();
        torqueAccum.zero();
    }

    public Vector3d getForwardWorld() {
        return orientation.transform(new Vector3d(0, 0, 1));
    }

    public Vector3d getUpWorld() {
        return orientation.transform(new Vector3d(0, 1, 0));
    }

    public Vector3d getRightWorld() {
        return orientation.transform(new Vector3d(1, 0, 0));
    }
}
