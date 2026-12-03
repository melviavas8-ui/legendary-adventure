package klodovka.klaifmvp.render.font;

public final class Fonts {

    public static FontFamily googleSans() {
        return Holder.GOOGLE_SANS;
    }

    public static FontFamily sfPro() {
        return Holder.SF_PRO;
    }

    public static SdfFont googleSansFlex(int var0) {
        return Holder.GOOGLE_SANS_FLEX.resolve(var0);
    }

    public static SdfFont googleSans(int var0) {
        return Holder.GOOGLE_SANS.resolve(var0);
    }

    public static SdfFont getFontForText(String var0, int var1) {
        if (var0 != null && !var0.isEmpty()) {
            boolean var2 = false;
            for (int index = 0; index < var0.length(); index++) {
                char var4 = var0.charAt(index);
                if (var4 >= 1024 && var4 <= 1279) {
                    var2 = true;
                    break;
                }
            }
            if (var2) {
                SdfFont sdfFont = googleSans(var1);
                if (sdfFont.canRender(var0)) {
                    return sdfFont;
                } else {
                    SdfFont sdfFont2 = onest(var1);
                    return sdfFont2.canRender(var0) ? sdfFont2 : sdfFont;
                }
            } else {
                SdfFont sdfFont3 = googleSansFlex(var1);
                if (sdfFont3.canRender(var0)) {
                    return sdfFont3;
                } else {
                    SdfFont sdfFont4 = onest(var1);
                    return sdfFont4.canRender(var0) ? sdfFont4 : sdfFont3;
                }
            }
        } else {
            return googleSansFlex(var1);
        }
    }

    public static SdfFont sfPro(int var0) {
        return Holder.SF_PRO.resolve(var0);
    }

    private Fonts() {
    }

    public static SdfFont onest(int var0) {
        return Holder.ONEST.resolve(var0);
    }

    public static SdfFont sfProDisplay() {
        return Holder.SF_PRO.regular();
    }

    public static FontFamily googleSansFlex() {
        return Holder.GOOGLE_SANS_FLEX;
    }

    static final class Holder {

        private static final FontFamily ONEST = FontFamily.builder()
            .variant(400, "daamky:fonts/onest_400.json")
            .variant(500, "daamky:fonts/onest_500.json")
            .variant(600, "daamky:fonts/onest_600.json")
            .build();

        private static final FontFamily GOOGLE_SANS_FLEX = FontFamily.builder()
            .variant(400, "daamky:fonts/google_sans_flex_regular.json")
            .variant(500, "daamky:fonts/google_sans_flex_medium.json")
            .variant(600, "daamky:fonts/google_sans_flex_semibold.json")
            .variant(700, "daamky:fonts/google_sans_flex_bold.json")
            .build();

        private static final FontFamily GOOGLE_SANS = FontFamily.builder()
            .variant(400, "daamky:fonts/google_sans_regular.json")
            .variant(500, "daamky:fonts/google_sans_medium.json")
            .variant(600, "daamky:fonts/google_sans_semibold.json")
            .variant(700, "daamky:fonts/google_sans_bold.json")
            .build();

        private static final FontFamily SF_PRO = FontFamily.builder()
            .variant(400, "daamky:fonts/sf_pro_regular.json")
            .variant(500, "daamky:fonts/sf_pro_medium.json")
            .variant(600, "daamky:fonts/sf_pro_semibold.json")
            .variant(700, "daamky:fonts/sf_pro_bold.json")
            .build();

        private Holder() {
        }
    }
}
