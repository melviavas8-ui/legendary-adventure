package klodovka.klaifmvp.render.gui;

final class RoundedRectPath {

    final float width;

    final float radius;

    final float height;

    final float length;

    Point at(float var1) {
        float var2 = (var1 % this.length + this.length) % this.length;
        float var3 = this.width - 2.0F * this.radius;
        float var4 = this.height - 2.0F * this.radius;
        float var5 = (float) Math.PI * this.radius / 2.0F;
        for (int index = 0; index < 4; index++) {
            float var7 = index % 2 == 0 ? var3 : var4;
            if (var2 <= var7) {
                return switch(index) {
                    case 0 ->
                        new Point(this.radius + var2, 0.0F);
                    case 1 ->
                        new Point(this.width, this.radius + var2);
                    case 2 ->
                        new Point(this.width - this.radius - var2, this.height);
                    default ->
                        new Point(0.0F, this.height - this.radius - var2);
                };
            }
            float var11 = var2 - var7;
            if (var11 < var5) {
                float var8 = (index - 1) * (float) Math.PI / 2.0F + var11 / this.radius;
                float var9 = index < 2 ? this.width - this.radius : this.radius;
                float var10 = index != 0 && index != 3 ? this.height - this.radius : this.radius;
                return new Point(var9 + (float) Math.cos(var8) * this.radius, var10 + (float) Math.sin(var8) * this.radius);
            }
            var2 = var11 - var5;
        }
        return new Point(this.radius, 0.0F);
    }

    RoundedRectPath(float width, float height, float var3) {
        this.width = width;
        this.height = height;
        this.radius = Math.max(0.0F, Math.min(var3, Math.min(width, height) / 2.0F));
        this.length = 2.0F * (width + height - 4.0F * this.radius) + (float) ((Math.PI * 2) * this.radius);
    }

    record Point(float x, float y) {
    }
}
