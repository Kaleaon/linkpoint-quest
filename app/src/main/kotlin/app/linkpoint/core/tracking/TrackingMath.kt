package app.linkpoint.core.tracking

import app.linkpoint.core.scene.Quat
import app.linkpoint.core.scene.Vec3
import kotlin.math.acos
import kotlin.math.sqrt

/**
 * Quaternion / vector helpers the tracking solvers need that the
 * vendored scene [Vec3] / [Quat] do not carry. The vendored types
 * are the only math types — these are functions over them, never
 * new types (docs/SEAM.md rule: the seam's math is not re-derived).
 */

/** The rotation that carries unit direction [from] onto unit direction [to]. */
fun quatFromTo(from: Vec3, to: Vec3): Quat {
    val f = from.normalized()
    val t = to.normalized()
    val dot = f.dot(t).coerceIn(-1f, 1f)
    if (dot > 0.99999f) return Quat.IDENTITY
    if (dot < -0.99999f) {
        // Opposite directions: any orthogonal axis works; pick the
        // most stable one against [f].
        val axis = if (kotlin.math.abs(f.x) < 0.9f) {
            f.cross(Vec3(1f, 0f, 0f)).normalized()
        } else {
            f.cross(Vec3(0f, 1f, 0f)).normalized()
        }
        return Quat(axis.x, axis.y, axis.z, 0f)
    }
    val axis = f.cross(t)
    val s = sqrt((1f + dot) * 2f)
    val inv = 1f / s
    return Quat(axis.x * inv, axis.y * inv, axis.z * inv, s * 0.5f).normalizedQuat()
}

/** Renormalised copy — solver arithmetic drifts off unit length. */
fun Quat.normalizedQuat(): Quat {
    val l = sqrt(x * x + y * y + z * z + w * w)
    return if (l > 1e-12f) Quat(x / l, y / l, z / l, w / l) else Quat.IDENTITY
}

/**
 * A rotation whose +X axis points along [forward], with +Z as
 * close to [upHint] as orthogonality allows. The solvers aim
 * bones with +X along the bone (the avatar-local convention).
 * Degenerate hints fall back to world up, then world left.
 */
fun aimRotation(forward: Vec3, upHint: Vec3): Quat {
    val xAxis = forward.normalized()
    var zAxis = upHint - xAxis * upHint.dot(xAxis)
    if (zAxis.length() < 1e-6f) zAxis = Vec3(0f, 0f, 1f) - xAxis * xAxis.z
    if (zAxis.length() < 1e-6f) zAxis = Vec3(0f, 1f, 0f) - xAxis * xAxis.y
    zAxis = zAxis.normalized()
    val yAxis = zAxis.cross(xAxis)
    return quatFromBasis(xAxis, yAxis, zAxis)
}

/** Quaternion from an orthonormal basis (columns are the rotated X / Y / Z axes). */
fun quatFromBasis(xAxis: Vec3, yAxis: Vec3, zAxis: Vec3): Quat {
    // Rotation matrix with columns xAxis/yAxis/zAxis, rows read off per axis.
    val m00 = xAxis.x; val m01 = yAxis.x; val m02 = zAxis.x
    val m10 = xAxis.y; val m11 = yAxis.y; val m12 = zAxis.y
    val m20 = xAxis.z; val m21 = yAxis.z; val m22 = zAxis.z
    val trace = m00 + m11 + m22
    val q: Quat = when {
        trace > 0f -> {
            val s = sqrt(trace + 1f) * 2f
            Quat((m21 - m12) / s, (m02 - m20) / s, (m10 - m01) / s, 0.25f * s)
        }
        m00 > m11 && m00 > m22 -> {
            val s = sqrt(1f + m00 - m11 - m22) * 2f
            Quat(0.25f * s, (m01 + m10) / s, (m02 + m20) / s, (m21 - m12) / s)
        }
        m11 > m22 -> {
            val s = sqrt(1f + m11 - m00 - m22) * 2f
            Quat((m01 + m10) / s, 0.25f * s, (m12 + m21) / s, (m02 - m20) / s)
        }
        else -> {
            val s = sqrt(1f + m22 - m00 - m11) * 2f
            Quat((m02 + m20) / s, (m12 + m21) / s, 0.25f * s, (m10 - m01) / s)
        }
    }
    return q.normalizedQuat()
}

/** Yaw (rotation about +Z, from +X toward +Y) of a rotation's forward axis. */
fun yawOf(rotation: Quat): Float {
    val f = rotation.rotate(Vec3(1f, 0f, 0f))
    return kotlin.math.atan2(f.y, f.x)
}

/** Pitch of a rotation's forward axis: asin of its rise, + = looking up. */
fun pitchOf(rotation: Quat): Float {
    val f = rotation.rotate(Vec3(1f, 0f, 0f))
    return kotlin.math.asin(f.z.coerceIn(-1f, 1f))
}

/** A pure yaw rotation about +Z. */
fun yawQuat(yaw: Float): Quat = Quat.aroundZ(yaw)

/** A pure pitch rotation: [pitch] > 0 tips +X up toward +Z. */
fun pitchQuat(pitch: Float): Quat =
    Quat(0f, -kotlin.math.sin(pitch / 2f), 0f, kotlin.math.cos(pitch / 2f))

/** Wrap an angle to (-π, π]. */
fun wrapAngle(angle: Float): Float {
    var a = angle
    val twoPi = (2.0 * Math.PI).toFloat()
    while (a > Math.PI.toFloat()) a -= twoPi
    while (a <= -Math.PI.toFloat()) a += twoPi
    return a
}

/** Angle (radians, 0..π) between two quaternions' orientations. */
fun quatAngleBetween(a: Quat, b: Quat): Float {
    var dot = a.x * b.x + a.y * b.y + a.z * b.z + a.w * b.w
    dot = kotlin.math.abs(dot).coerceIn(0f, 1f)
    return 2f * acos(dot)
}
