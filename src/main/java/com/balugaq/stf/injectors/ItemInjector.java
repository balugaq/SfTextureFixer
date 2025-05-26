package com.balugaq.stf.injectors;

import com.balugaq.stf.interfaces.TextureFixed;
import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItem;
import io.github.thebusybiscuit.slimefun4.core.attributes.DistinctiveItem;
import io.github.thebusybiscuit.slimefun4.implementation.Slimefun;
import lombok.SneakyThrows;
import net.bytebuddy.ByteBuddy;
import net.bytebuddy.implementation.InvocationHandlerAdapter;
import net.bytebuddy.matcher.ElementMatchers;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.util.ArrayList;

public class ItemInjector {

    @SneakyThrows
    public static void injectAll() {
        for (var item : new ArrayList<>(Slimefun.getRegistry().getAllSlimefunItems())) {
            if (item != null) {
                var newItem = implementDistinctive(item, new DistinctiveItem() {
                    // Apply method
                    @Override
                    public boolean canStack(@NotNull ItemMeta m1, @NotNull ItemMeta m2) {
                        boolean a = m1.getPersistentDataContainer().equals(m2.getPersistentDataContainer());
                        if (a) {
                            return true;
                        }

                        if (m1.hasCustomModelData()) {
                            if (m2.hasCustomModelData()) {
                                return m1.getCustomModelData() == m2.getCustomModelData();
                            } else {
                                return true;
                            }
                        } else {
                            return true;
                        }
                    }

                    @Override
                    public @NotNull String getId() {
                        return item.getId();
                    }
                });

                Slimefun.getRegistry().getAllSlimefunItems().add(newItem);
                Slimefun.getRegistry().getSlimefunItemIds().put(item.getId(), newItem);
            }
        }
    }

    public static SlimefunItem implementDistinctive(SlimefunItem original, DistinctiveItem distinctive) throws Exception {
        return new ByteBuddy()
                .subclass(original.getClass())
                .implement(DistinctiveItem.class)
                .implement(TextureFixed.class)
                .method(ElementMatchers.named("canStack"))
                .intercept(InvocationHandlerAdapter.of(new StackHandler(original, distinctive)))
                .make()
                .load(original.getClass().getClassLoader())
                .getLoaded()
                .getDeclaredConstructor()
                .newInstance();
    }

    public static class StackHandler implements InvocationHandler {
        public final SlimefunItem original;
        public final DistinctiveItem distinctive;

        public StackHandler(SlimefunItem original, DistinctiveItem distinctive) {
            this.original = original;
            this.distinctive = distinctive;
        }

        @Override
        public Object invoke(Object proxy, Method method, Object[] args) {
            if ("canStack".equals(method.getName())) {
                // Call origin
                var meta1 = (ItemMeta) args[0];
                var meta2 = (ItemMeta) args[1];
                if (original instanceof DistinctiveItem di) {
                    if (di.canStack(meta1, meta2)) {
                        return true;
                    }
                }

                // Call applied
                return distinctive.canStack(meta1, meta2);
            }

            return null;
        }
    }
}
