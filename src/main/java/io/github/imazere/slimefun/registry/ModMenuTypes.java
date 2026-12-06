package io.github.imazere.slimefun.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import io.github.imazere.slimefun.Slimefun;
import io.github.imazere.slimefun.bridge.guide.GuideBookMenu;

/**
 * Custom menu types (guide book Screen beyond vanilla chest navigator).
 */
public final class ModMenuTypes {
    public static final DeferredRegister<MenuType<?>> MENU_TYPES =
            DeferredRegister.create(Registries.MENU, Slimefun.MOD_ID);

    public static final DeferredHolder<MenuType<?>, MenuType<GuideBookMenu>> GUIDE =
            MENU_TYPES.register("guide", () -> IMenuTypeExtension.create(GuideBookMenu::fromNetwork));

    private ModMenuTypes() {}
}
