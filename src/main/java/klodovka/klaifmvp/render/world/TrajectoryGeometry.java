package klodovka.klaifmvp.render.world;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.phys.Vec3;

public final class TrajectoryGeometry {

    public static final double NEAR = 0.08;

    private TrajectoryGeometry() {
    }

    public static Frame flightFrame(Vec3 vector, Frame frame) {
        if (vector.lengthSqr() <= 1.0E-10 && frame != null) {
            return frame;
        } else {
            Vec3 vector2 = vector.lengthSqr() > 1.0E-10 ? vector.normalize() : new Vec3(0.0, 0.0, 1.0);
            if (frame != null) {
                Vec3 vector3 = frame.u.subtract(vector2.scale(frame.u.dot(vector2)));
                if (vector3.lengthSqr() > 1.0E-8) {
                    Vec3 vector4 = vector3.normalize();
                    return new Frame(vector4, vector2.cross(vector4).normalize());
                }
            }
            Vec3 vector5 = Math.abs(vector2.y) < 0.98 ? new Vec3(0.0, 1.0, 0.0) : new Vec3(1.0, 0.0, 0.0);
            Vec3 vector6 = vector2.cross(vector5).normalize();
            return new Frame(vector6, vector2.cross(vector6).normalize());
        }
    }

    private static Vec3 direction(Vec3 vector, Vec3 vector2) {
        return new Vec3(vector2.x / -vector2.z - vector.x / -vector.z, vector2.y / -vector2.z - vector.y / -vector.z, 0.0).normalize();
    }

    public static List<Vec3> revealFromEnd(List<Vec3> vectors, double var1) {
        if (vectors.size() >= 2 && !(var1 <= 0.0)) {
            if (var1 >= 1.0) {
                return vectors;
            } else {
                double var3 = 0.0;
                for (int index = 1; index < vectors.size(); index++) {
                    var3 += ((Vec3) vectors.get(index)).distanceTo((Vec3) vectors.get(index - 1));
                }
                double var11 = var3 * (1.0 - var1);
                for (int index2 = 1; index2 < vectors.size(); index2++) {
                    double var8 = ((Vec3) vectors.get(index2)).distanceTo((Vec3) vectors.get(index2 - 1));
                    if (var8 > 1.0E-9 && var11 < var8) {
                        ArrayList<Vec3> vectors2 = new ArrayList();
                        vectors2.add(((Vec3) vectors.get(index2 - 1)).lerp((Vec3) vectors.get(index2), var11 / var8));
                        vectors2.addAll(vectors.subList(index2, vectors.size()));
                        return vectors2;
                    }
                    var11 -= var8;
                }
                return List.of();
            }
        } else {
            return List.of();
        }
    }

    public static Frame flightFrame(Vec3 vector) {
        return flightFrame(vector, null);
    }

    public static Vec3 side(List<Vec3> vectors, int var1, double var2, double var4) {
        Vec3 vector = (Vec3) vectors.get(var1);
        Vec3 vector2 = (Vec3) vectors.get(Math.max(0, var1 - 1));
        Vec3 vector3 = (Vec3) vectors.get(Math.min(vectors.size() - 1, var1 + 1));
        Vec3 vector4 = direction(vector2, vector);
        Vec3 vector5 = direction(vector, vector3);
        if (vector4.lengthSqr() < 1.0E-12) {
            vector4 = vector5;
        }
        if (vector5.lengthSqr() < 1.0E-12) {
            vector5 = vector4;
        }
        Vec3 vector6 = new Vec3(-vector4.y, vector4.x, 0.0);
        Vec3 vector7 = new Vec3(-vector5.y, vector5.x, 0.0);
        Vec3 vector8 = vector6.add(vector7).normalize();
        if (vector8.lengthSqr() < 1.0E-12) {
            vector8 = vector7.lengthSqr() < 1.0E-12 ? new Vec3(1.0, 0.0, 0.0) : vector7;
        }
        double var14 = Math.max(0.08, -vector.z) * var4 * var2;
        return vector8.scale(var14 / Math.max(0.5, Math.abs(vector8.dot(vector7))));
    }

    public static List<TexturedPoint> clipRingNear(List<TexturedPoint> texturedPoints) {
        if (texturedPoints.isEmpty()) {
            return List.of();
        } else {
            ArrayList<TexturedPoint> texturedPoints2 = new ArrayList();
            TexturedPoint last = (TexturedPoint) texturedPoints.getLast();
            for (TexturedPoint texturedPoint : texturedPoints) {
                boolean var5 = last.position.z <= -0.08;
                boolean var6 = texturedPoint.position.z <= -0.08;
                if (var5 != var6) {
                    double var7 = (-0.08 - last.position.z) / (texturedPoint.position.z - last.position.z);
                    Vec3 vector = last.position.lerp(texturedPoint.position, var7);
                    texturedPoints2.add(new TexturedPoint(new Vec3(vector.x, vector.y, -0.08), (float) (last.u + (texturedPoint.u - last.u) * var7), (float) (last.v + (texturedPoint.v - last.v) * var7)));
                }
                if (var6) {
                    texturedPoints2.add(texturedPoint);
                }
                last = texturedPoint;
            }
            return texturedPoints2;
        }
    }

    public static List<List<Vec3>> clipNear(List<Vec3> vectors) {
        ArrayList<List<Vec3>> vectorsList = new ArrayList<>();
        ArrayList<Vec3> vectors2 = new ArrayList();
        for (int index = 1; index < vectors.size(); index++) {
            Vec3 vector = (Vec3) vectors.get(index - 1);
            Vec3 vector2 = (Vec3) vectors.get(index);
            boolean var6 = vector.z <= -0.08;
            boolean var7 = vector2.z <= -0.08;
            if (var6 || var7) {
                if (var6 != var7) {
                    Vec3 vector3 = vector.lerp(vector2, (-0.08 - vector.z) / (vector2.z - vector.z));
                    Vec3 vector4 = new Vec3(vector3.x, vector3.y, -0.08);
                    if (!var6) {
                        vector = vector4;
                    } else {
                        vector2 = vector4;
                    }
                }
                if (vectors2.isEmpty()) {
                    vectors2.add(vector);
                }
                if (((Vec3) vectors2.getLast()).distanceToSqr(vector2) > 1.0E-12) {
                    vectors2.add(vector2);
                }
                if (!var7) {
                    if (vectors2.size() > 1) {
                        vectorsList.add(List.copyOf(vectors2));
                    }
                    vectors2.clear();
                }
            }
        }
        if (vectors2.size() > 1) {
            vectorsList.add(List.copyOf(vectors2));
        }
        return List.copyOf(vectorsList);
    }

    public record Frame(Vec3 u, Vec3 v) {
    }

    public static final class History {

        private final ArrayList<Vec3> points = new ArrayList<>();

        private int tick = Integer.MIN_VALUE;

        private Frame frame;

        public void record(int tick, Vec3 vector) {
            if (tick != this.tick) {
                if (tick < this.tick || !this.points.isEmpty() && this.points.getLast().distanceToSqr(vector) > 256.0) {
                    this.points.clear();
                    this.frame = null;
                }
                this.tick = tick;
                this.points.add(vector);
                if (this.points.size() > 36) {
                    this.points.removeFirst();
                }
            }
        }

        public List<Vec3> through(Vec3 vector) {
            ArrayList<Vec3> vectors = new ArrayList<>(this.points);
            vectors.add(vector);
            return vectors;
        }

        public Frame frame(Vec3 vector) {
            this.frame = TrajectoryGeometry.flightFrame(vector, this.frame);
            return this.frame;
        }
    }

    public record TexturedPoint(Vec3 position, float u, float v) {
    }
}
