package io.github.tst_038.minigami.paper.nametag;

import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import java.lang.reflect.Proxy;
import java.util.Map;
import net.kyori.adventure.key.Key;
import org.bukkit.Color;
import org.bukkit.Keyed;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.potion.PotionEffectTypeCategory;

/**
 * Lets tests name potion effect types without a server: the effect registry hands out a bare type for any key, and every
 * other registry refuses to be used. Found by the API through {@code META-INF/services}.
 */
public final class EffectsOnlyRegistryAccess implements RegistryAccess {

    @Override
    @SuppressWarnings("unchecked")
    public <T extends Keyed> Registry<T> getRegistry(Class<T> type) {
        return (Registry<T>) registry(type == PotionEffectType.class);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends Keyed> Registry<T> getRegistry(RegistryKey<T> key) {
        return (Registry<T>) registry(key == RegistryKey.MOB_EFFECT);
    }

    private static Registry<?> registry(boolean effects) {
        return (Registry<?>) Proxy.newProxyInstance(Registry.class.getClassLoader(), new Class<?>[] {Registry.class}, (self, method, args) ->
                switch (method.getName()) {
                    case "getOrThrow", "get" -> {
                        if (!effects) {
                            throw new UnsupportedOperationException("No registries in tests but potion effect types");
                        }
                        yield new Effect(NamespacedKey.fromString(((Key) args[0]).asString()));
                    }
                    case "hashCode" -> System.identityHashCode(self);
                    case "equals" -> self == args[0];
                    case "toString" -> "Registry";
                    default -> throw new UnsupportedOperationException(method.getName());
                });
    }

    private static final class Effect extends PotionEffectType {

        private final NamespacedKey key;

        Effect(NamespacedKey key) {
            this.key = key;
        }

        @Override
        public NamespacedKey getKey() {
            return key;
        }

        @Override
        public PotionEffect createEffect(int duration, int amplifier) {
            throw new UnsupportedOperationException();
        }

        @Override
        public boolean isInstant() {
            return false;
        }

        @Override
        public PotionEffectTypeCategory getCategory() {
            throw new UnsupportedOperationException();
        }

        @Override
        public Color getColor() {
            throw new UnsupportedOperationException();
        }

        @Override
        public double getDurationModifier() {
            return 1;
        }

        @Override
        public int getId() {
            throw new UnsupportedOperationException();
        }

        @Override
        public String getName() {
            return key.getKey();
        }

        @Override
        public Map<Attribute, AttributeModifier> getEffectAttributes() {
            return Map.of();
        }

        @Override
        public double getAttributeModifierAmount(Attribute attribute, int amplifier) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Category getEffectCategory() {
            throw new UnsupportedOperationException();
        }

        @Override
        public String getTranslationKey() {
            return key.getKey();
        }

        @Override
        public String translationKey() {
            return key.getKey();
        }
    }
}
