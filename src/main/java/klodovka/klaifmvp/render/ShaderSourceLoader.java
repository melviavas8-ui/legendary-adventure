package klodovka.klaifmvp.render;

import com.mojang.renderpearl.api.pipeline.ShaderType;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.resources.Identifier;

public final class ShaderSourceLoader {

    private static final Pattern IMPORT = Pattern.compile("^\\s*#(?:moj_import|include)\\s+<(\\w+):([\\w./]+)>\\s*$", 8);

    private static final int MAX_DEPTH = 8;

    private static final String BUILTIN_PROJECTION = "layout(std140) uniform Projection {\n    mat4 ProjMat;\n};\n\nvec4 projection_from_position(vec4 position) {\n    vec4 projection = position * 0.5;\n    projection.xy = vec2(projection.x + projection.w, projection.y + projection.w);\n    projection.zw = position.zw;\n    return projection;\n}\n";

    private static final Pattern VERSION = Pattern.compile("^\\s*#version\\s+\\d+\\b", 8);

    private static final String BUILTIN_DYNAMIC_TRANSFORMS = "layout(std140) uniform DynamicTransforms {\n    mat4 ModelViewMat;\n    mat4 TextureMat;\n    vec4 ColorModulator;\n    vec3 ModelOffset;\n};\n";

    private static final Pattern GLSL_DECLARATION = Pattern.compile("^\\s*(?:layout\\s*\\(|(?:const\\s+)?(?:void|float|double|u?int|bool|[biud]?vec[234]|d?mat[234](?:x[234])?)\\s+\\w+)", 8);

    private static String inlineBuiltin(String var0, String var1, String var2, String var3) {
        Pattern pattern = Pattern.compile("^\\s*#(?:moj_import|include)\\s+<" + var1 + ":" + Pattern.quote(var2) + ">\\s*$", 8);
        Matcher matcher = pattern.matcher(var0);
        StringBuilder textBuilder = new StringBuilder(var0.length());
        while (matcher.find()) {
            matcher.appendReplacement(textBuilder, Matcher.quoteReplacement(stripVersionDirectives(var3)));
        }
        matcher.appendTail(textBuilder);
        return textBuilder.toString();
    }

    private ShaderSourceLoader() {
    }

    private static boolean isPlainText(String var0) {
        return var0 != null && !var0.isBlank() && var0.indexOf(0) < 0 && var0.indexOf(65533) < 0;
    }

    private static String resolveImports(String var0, int var1) {
        if (var1 >= 8) {
            return var0;
        } else {
            Matcher matcher = IMPORT.matcher(var0);
            StringBuilder textBuilder = new StringBuilder(var0.length());
            while (matcher.find()) {
                String include = readInclude(matcher.group(1), matcher.group(2));
                if (include == null) {
                    include = "";
                }
                include = stripVersionDirectives(resolveImports(include, var1 + 1));
                matcher.appendReplacement(textBuilder, Matcher.quoteReplacement(include));
            }
            matcher.appendTail(textBuilder);
            return textBuilder.toString();
        }
    }

    public static String prepare(String var0) {
        return var0 == null ? null : inlineBuiltinUniforms(resolveDaamkyIncludes(var0));
    }

    private static String readInclude(String var0, String var1) {
        String classpath = readClasspath(var0, "include/" + var1);
        if (classpath != null) {
            return classpath;
        } else {
            if (var0.equals("minecraft")) {
                if (var1.equals("dynamictransforms.glsl")) {
                    return "layout(std140) uniform DynamicTransforms {\n    mat4 ModelViewMat;\n    mat4 TextureMat;\n    vec4 ColorModulator;\n    vec3 ModelOffset;\n};\n";
                }
                if (var1.equals("projection.glsl")) {
                    return "layout(std140) uniform Projection {\n    mat4 ProjMat;\n};\n\nvec4 projection_from_position(vec4 position) {\n    vec4 projection = position * 0.5;\n    projection.xy = vec2(projection.x + projection.w, projection.y + projection.w);\n    projection.zw = position.zw;\n    return projection;\n}\n";
                }
            }
            return null;
        }
    }

    public static String prepare(Identifier identifier, ShaderType shaderType, String var2) {
        return identifier.getNamespace().equals("daamky") && !isShaderText(var2) ? load(identifier, shaderType) : prepare(var2);
    }

    public static String resolveDaamkyIncludes(String var0) {
        return var0 != null && var0.contains("daamky:") ? resolveDaamkyIncludes(var0, 0) : var0;
    }

    private static String stripVersionDirectives(String var0) {
        StringBuilder textBuilder = new StringBuilder(var0.length());
        for (String var5 : var0.split("\n", -1)) {
            if (!var5.stripLeading().startsWith("#version")) {
                textBuilder.append(var5).append('\n');
            }
        }
        return textBuilder.toString();
    }

    private static String inlineBuiltinUniforms(String var0) {
        var0 = inlineBuiltin(var0, "minecraft", "dynamictransforms.glsl", "layout(std140) uniform DynamicTransforms {\n    mat4 ModelViewMat;\n    mat4 TextureMat;\n    vec4 ColorModulator;\n    vec3 ModelOffset;\n};\n");
        var0 = inlineBuiltin(var0, "minecraft", "projection.glsl", "layout(std140) uniform Projection {\n    mat4 ProjMat;\n};\n\nvec4 projection_from_position(vec4 position) {\n    vec4 projection = position * 0.5;\n    projection.xy = vec2(projection.x + projection.w, projection.y + projection.w);\n    projection.zw = position.zw;\n    return projection;\n}\n");
        Matcher matcher = IMPORT.matcher(var0);
        StringBuilder textBuilder = new StringBuilder(var0.length());
        while (matcher.find()) {
            String var3 = matcher.group(0);
            if (var3.contains("#moj_import")) {
                matcher.appendReplacement(textBuilder, Matcher.quoteReplacement(var3.replace("#moj_import", "#include")));
            }
        }
        matcher.appendTail(textBuilder);
        return textBuilder.toString();
    }

    public static String load(Identifier identifier, ShaderType shaderType) {
        if (!identifier.getNamespace().equals("daamky")) {
            return null;
        } else {
            String var2 = shaderType == ShaderType.VERTEX ? ".vsh" : ".fsh";
            String classpath = readClasspath("daamky", identifier.getPath() + var2);
            if (!isShaderText(classpath)) {
                classpath = EmbeddedShaderSources.get(identifier.getPath() + var2);
            }
            if (classpath == null) {
                return null;
            } else {
                classpath = resolveDaamkyIncludes(classpath);
                return inlineBuiltinUniforms(classpath);
            }
        }
    }

    private static boolean isIncludeText(String var0, String var1) {
        return isPlainText(var1) && 
            GLSL_DECLARATION.matcher(var1)
            .find() ? !var0.equals("include/stable_noise.glsl") || 
            var1.contains("#define DAAMKY_STABLE_NOISE_GLSL") : false;
    }

    private static boolean isShaderText(String var0) {
        return isPlainText(var0) && VERSION.matcher(var0).find();
    }

    private static String readClasspath(String var0, String var1) {
        String var2 = "/assets/" + var0 + "/shaders/" + var1;
        String var3 = null;
        try (InputStream resourceAsStream = ShaderSourceLoader.class.getResourceAsStream(var2)) {
            if (resourceAsStream != null) {
                var3 = StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(resourceAsStream.readAllBytes())).toString();
            }
        } catch (Throwable failure) {
        }
        return !var0.equals("daamky") || 
            (var1.endsWith(".glsl") ? isIncludeText(var1, var3) : isShaderText(var3)) ? var3 : EmbeddedShaderSources.get(var1);
    }

    private static String resolveDaamkyIncludes(String var0, int var1) {
        if (var1 >= 8) {
            throw new IllegalStateException("Daamky shader include depth exceeds 8");
        } else {
            Matcher matcher = IMPORT.matcher(var0);
            StringBuilder textBuilder = new StringBuilder(var0.length());
            boolean var4 = false;
            while (matcher.find()) {
                if (matcher.group(1).equals("daamky")) {
                    var4 = true;
                    String classpath = readClasspath("daamky", "include/" + matcher.group(2));
                    if (classpath == null) {
                        throw new IllegalStateException("Missing or unreadable shader include daamky:" + matcher.group(2));
                    }
                    classpath = stripVersionDirectives(resolveDaamkyIncludes(classpath, var1 + 1));
                    matcher.appendReplacement(textBuilder, Matcher.quoteReplacement(classpath));
                }
            }
            matcher.appendTail(textBuilder);
            return var4 ? textBuilder.toString() : var0;
        }
    }
}
