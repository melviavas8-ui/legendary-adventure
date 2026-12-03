package klodovka.klaifmvp.voice;

public final class VoiceEqualizer {

    private VoiceEqualizer() {
    }

    public static float gain(double var0, double var2, double var4, double var6, double var8) {
        if (var0 == 0.0 && var2 == 0.0 && var4 == 0.0 && var6 == 0.0) {
            return 1.0F;
        } else {
            double var10 = 1.0;
            for (double var15 : new double[] { 44100.0, 48000.0 }) {
                Filter[] filters = new Filter[] { shelf(var0, var8, var15, false), peaking(var2, 500.0, var15), peaking(var4, 3000.0, var15), shelf(var6, 6000.0, var15, true) };
                for (int index = 0; index <= 256; index++) {
                    double var19 = 20.0 * Math.pow(1000.0, index / 256.0);
                    double var21 = (Math.PI * 2) * var19 / var15;
                    double var23 = 1.0;
                    for (Filter filter : filters) {
                        var23 *= filter.magnitude(var21);
                    }
                    var10 = Math.max(var10, var23);
                }
            }
            return var10 <= 1.0001 ? 1.0F : (float) (Math.pow(10.0, -0.025) / var10);
        }
    }

    private static Filter shelf(double var0, double var2, double var4, boolean var6) {
        double var7 = Math.pow(10.0, var0 / 40.0);
        double var9 = (Math.PI * 2) * var2 / var4;
        double var11 = Math.cos(var9);
        double var13 = Math.sqrt(var7) * Math.sin(var9) * Math.sqrt((var7 + 1.0 / var7) * 0.33333333333333326 + 2.0);
        return var6 ? new Filter(
            var7 * (var7 + 1.0 + (var7 - 1.0) * var11 + var13), 
            -2.0 * var7 * (var7 - 1.0 + (var7 + 1.0) * var11), 
            var7 * (var7 + 1.0 + (var7 - 1.0) * var11 - var13), 
            var7 + 1.0 - (var7 - 1.0) * var11 + var13, 
            2.0 * (var7 - 1.0 - (var7 + 1.0) * var11), 
            var7 + 1.0 - (var7 - 1.0) * var11 - var13) : new Filter(
            var7 * (var7 + 1.0 - (var7 - 1.0) * var11 + var13), 
            2.0 * var7 * (var7 - 1.0 - (var7 + 1.0) * var11), 
            var7 * (var7 + 1.0 - (var7 - 1.0) * var11 - var13), 
            var7 + 1.0 + (var7 - 1.0) * var11 + var13, 
            -2.0 * (var7 - 1.0 + (var7 + 1.0) * var11), 
            var7 + 1.0 + (var7 - 1.0) * var11 - var13);
    }

    private static Filter peaking(double var0, double var2, double var4) {
        double var6 = Math.pow(10.0, var0 / 40.0);
        double var8 = (Math.PI * 2) * var2 / var4;
        double var10 = Math.cos(var8);
        double var12 = Math.sin(var8);
        double var14 = var12 * Math.sinh(Math.log(2.0) / 2.0 * var8 / var12);
        return new Filter(1.0 + var14 * var6, -2.0 * var10, 1.0 - var14 * var6, 1.0 + var14 / var6, -2.0 * var10, 1.0 - var14 / var6);
    }

    record Filter(double b0, double b1, double b2, double a0, double a1, double a2) {

        double magnitude(double var1) {
            double var3 = Math.cos(var1);
            double var5 = Math.cos(2.0 * var1);
            double var7 = Math.sin(var1);
            double var9 = Math.sin(2.0 * var1);
            double var11 = this.b0 + this.b1 * var3 + this.b2 * var5;
            double var13 = this.b1 * var7 + this.b2 * var9;
            double var15 = this.a0 + this.a1 * var3 + this.a2 * var5;
            double var17 = this.a1 * var7 + this.a2 * var9;
            return Math.sqrt((var11 * var11 + var13 * var13) / (var15 * var15 + var17 * var17));
        }
    }
}
