package klodovka.klaifmvp.render.world;

import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;
import klodovka.klaifmvp.module.Module;

public interface WorldEffect {

    static <F, R> WorldEffect lazy(final Supplier<F> supplier, final Supplier<R> supplier2, final RenderCall<F, R> renderCall, final Consumer<R> consumer) {
        return new WorldEffect() {

            private F feature;

            private R renderer;

            @Override
            public String description() {
                return WorldEffect.describe(this.feature);
            }

            @Override
            public void release() {
                if (this.renderer != null) {
                    R var1x = this.renderer;
                    this.renderer = null;
                    consumer.accept(var1x);
                }
            }

            @Override
            public boolean active() {
                this.feature = (F) supplier.get();
                return this.feature != null;
            }

            @Override
            public void render(WorldRenderContext worldRenderContext) {
                if (this.renderer == null) {
                    this.renderer = (R) supplier2.get();
                }
                renderCall.render(this.feature, this.renderer, worldRenderContext);
            }
        };
    }

    static <F> WorldEffect direct(final Supplier<F> supplier, final BiConsumer<F, WorldRenderContext> biConsumer) {
        return new WorldEffect() {

            private F feature;

            @Override
            public String description() {
                return WorldEffect.describe(this.feature);
            }

            @Override
            public void render(WorldRenderContext worldRenderContext) {
                biConsumer.accept(this.feature, worldRenderContext);
            }

            @Override
            public boolean active() {
                this.feature = (F) supplier.get();
                return this.feature != null;
            }
        };
    }

    private static String describe(Object var0) {
        return var0 instanceof Module module ? module.getName() : (var0 == null ? "unavailable module" : var0.getClass().getName());
    }

    default void release() {
    }

    default String description() {
        return this.getClass().getName();
    }

    void render(WorldRenderContext worldRenderContext);

    boolean active();

    @FunctionalInterface
    public interface RenderCall<F, R> {

        void render(F var1, R var2, WorldRenderContext worldRenderContext);
    }
}
