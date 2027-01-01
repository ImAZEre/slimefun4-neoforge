package io.github.imazere.slimefun.bridge.gadget;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

import net.minecraft.core.BlockPos;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import io.github.imazere.slimefun.Slimefun;
import io.github.imazere.slimefun.api.catalog.gameplay.VeinMiningLogic;
import io.github.imazere.slimefun.api.energy.EnergyNode;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.api.machine.MachineLocation;
import io.github.imazere.slimefun.api.machine.PlacedMachine;
import io.github.imazere.slimefun.api.catalog.gameplay.JetpackSpec;
import io.github.imazere.slimefun.api.item.ItemCharge;
import io.github.imazere.slimefun.bridge.combat.ProjectileSpawner;
import io.github.imazere.slimefun.bridge.food.FoodGameEvents;
import io.github.imazere.slimefun.bridge.inventory.LogicalItemStackBridge;
import io.github.imazere.slimefun.api.combat.ProjectileDefinition;
import io.github.imazere.slimefun.api.combat.DamageType;

/**
 * Long-tail specialty tools / gadgets: vein mining, seismic axe, combat swords, multimeter,
 * portable crafter, wearables, cooler juices.
 */
@EventBusSubscriber(modid = Slimefun.MOD_ID)
public final class SpecialtyToolGameEvents {
    private static final Map<UUID, Integer> LAST_FOOD = new ConcurrentHashMap<>();
    private static final int VEIN_CAP = 24;
    private static final int VEIN_SPREAD = 8;

    private SpecialtyToolGameEvents() {}

    @SubscribeEvent
    public static void onBreak(BreakBlockEvent event) {
        if (event.getLevel().isClientSide()) {
            return;
        }
        Player player = event.getPlayer();
        ItemStack tool = player.getMainHandItem();
        String path = slimefunPath(tool).orElse("");
        if (!(event.getLevel() instanceof ServerLevel serverLevel)) {
            return;
        }
        BlockPos origin = event.getPos();
        BlockState broken = event.getState();
        if ("pickaxe_of_vein_mining".equals(path)) {
            List<BlockPos> vein = VeinMiningLogic.collectVein(
                    origin,
                    pos -> serverLevel.getBlockState(pos).is(broken.getBlock()),
                    VEIN_CAP,
                    VEIN_SPREAD);
            for (BlockPos at : vein) {
                if (at.equals(origin)) {
                    continue;
                }
                serverLevel.destroyBlock(at, true, player);
            }
        } else if ("seismic_axe".equals(path)) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        BlockPos at = origin.offset(dx, dy, dz);
                        if (at.equals(origin)) {
                            continue;
                        }
                        BlockState state = serverLevel.getBlockState(at);
                        if (!state.isAir() && state.getDestroySpeed(serverLevel, at) >= 0) {
                            serverLevel.destroyBlock(at, true, player);
                        }
                    }
                }
            }
        }
    }

    @SubscribeEvent
    public static void onDamage(LivingIncomingDamageEvent event) {
        if (!(event.getSource().getEntity() instanceof Player attacker)) {
            return;
        }
        ItemStack weapon = attacker.getMainHandItem();
        if (!"blade_of_vampires".equals(slimefunPath(weapon).orElse(""))) {
            return;
        }
        float heal = Math.min(4.0f, event.getAmount() * 0.25f);
        attacker.heal(heal);
    }

    @SubscribeEvent
    public static void onKill(LivingDeathEvent event) {
        if (!(event.getSource().getEntity() instanceof Player killer)) {
            return;
        }
        if (!"sword_of_beheading".equals(slimefunPath(killer.getMainHandItem()).orElse(""))) {
            return;
        }
        LivingEntity dead = event.getEntity();
        if (ThreadLocalRandom.current().nextDouble() > beheadChance(dead)) {
            return;
        }
        ItemStack head = headDropFor(dead, killer);
        if (!head.isEmpty() && dead.level() instanceof ServerLevel level) {
            dead.spawnAtLocation(level, head);
        }
    }

    @SubscribeEvent
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        Player player = event.getEntity();
        if (player.level().isClientSide()) {
            return;
        }
        String path = slimefunPath(event.getItemStack()).orElse("");
        if ("portable_crafter".equals(path) && player instanceof ServerPlayer serverPlayer) {
            serverPlayer.openMenu(new SimpleMenuProvider(
                    (id, inv, p) -> new CraftingMenu(id, inv),
                    Component.translatable("container.crafting")));
            event.setCanceled(true);
        } else if (path.startsWith("staff_elemental")) {
            useStaff(player, path, event.getItemStack());
            event.setCanceled(true);
        } else if ("magic_eye_of_ender".equals(path)) {
            MagicEyeEnderArmor.tryLaunchPearl(player);
            event.setCanceled(true);
        } else if ("cooler".equals(path) && player instanceof ServerPlayer serverPlayer) {
            CoolerBackpack.open(serverPlayer, event.getItemStack());
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        Player player = event.getEntity();
        if (player.level().isClientSide()) {
            return;
        }
        if (!"multimeter".equals(slimefunPath(event.getItemStack()).orElse(""))) {
            return;
        }
        BlockPos pos = event.getPos();
        String dim = player.level().dimension().identifier().toString();
        MachineLocation loc = MachineLocation.of(dim, pos.getX(), pos.getY(), pos.getZ());
        Optional<PlacedMachine> machine = Slimefun.api().worldMachines().get(loc);
        if (machine.isEmpty()) {
            player.sendSystemMessage(Component.literal("§7No Slimefun energy node at this block."));
            return;
        }
        Optional<EnergyNode> node = machine.get().energy();
        if (node.isEmpty()) {
            player.sendSystemMessage(Component.literal("§7Machine has no energy component."));
            return;
        }
        long stored = node.get().stored();
        long cap = node.get().capacity();
        player.sendSystemMessage(Component.literal("§eEnergy: §f" + stored + "§7/§f" + cap + " §7J"));
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onStarvationDamage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof Player player) || player.level().isClientSide()) {
            return;
        }
        if (event.getSource().is(DamageTypes.STARVE) && playerCarriesCooler(player)) {
            feedJuiceFromCooler(player);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide()) {
            return;
        }
        Level level = player.level();
        if (player.tickCount % 20 == 0) {
            if (pathEquals(player.getItemBySlot(EquipmentSlot.HEAD), "night_vision_goggles")) {
                player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 240, 0, true, false));
            }
            if (pathEquals(player.getItemBySlot(EquipmentSlot.HEAD), "scuba_helmet")) {
                player.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 240, 0, true, false));
            }
        }
        if (player.tickCount % 40 == 0) {
            ensureWalkingStickKnockback(player, "grandmas_walking_stick", 2);
            ensureWalkingStickKnockback(player, "grandpas_walking_stick", 5);
        }
        int food = player.getFoodData().getFoodLevel();
        int last = LAST_FOOD.getOrDefault(player.getUUID(), food);
        if (food < last && playerCarriesCooler(player)) {
            feedJuiceFromCooler(player);
        }
        LAST_FOOD.put(player.getUUID(), food);
    }

    private static void ensureWalkingStickKnockback(Player player, String path, int level) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (!pathEquals(stack, path)) {
                continue;
            }
            if (!EnchantmentHelper.getEnchantmentsForCrafting(stack).isEmpty()) {
                return;
            }
            if (!(player.level() instanceof ServerLevel serverLevel)) {
                return;
            }
            var lookup = serverLevel.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT);
            var key = net.minecraft.resources.ResourceKey.create(
                    net.minecraft.core.registries.Registries.ENCHANTMENT,
                    Identifier.parse("minecraft:knockback"));
            lookup.get(key).ifPresent(holder -> {
                ItemEnchantments.Mutable mutable = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
                mutable.set(holder, level);
                EnchantmentHelper.setEnchantments(stack, mutable.toImmutable());
            });
            return;
        }
    }

    private static boolean playerCarriesCooler(Player player) {
        return carriesItem(player, "cooler") || pathEquals(player.getOffhandItem(), "cooler");
    }

    private static void feedJuiceFromCooler(Player player) {
        for (java.util.UUID coolerId : allCoolerBackpackIds(player)) {
            var menu = CoolerBackpack.store().openOrCreate(coolerId);
            boolean consumed = false;
            for (int i = 0; i < menu.size(); i++) {
                var logical = menu.get(i);
                if (logical.isEmpty()) {
                    continue;
                }
                String path = logical.slimefunId().map(SlimefunItemId::path).orElse("");
                if (!CoolerBackpack.isBeveragePath(path)) {
                    continue;
                }
                menu.set(i, io.github.imazere.slimefun.api.inventory.LogicalItemStack.EMPTY);
                FoodGameEvents.applyJuiceEffects(player, path);
                player.getFoodData().setSaturation(6.0f);
                consumed = true;
                break;
            }
            if (consumed) {
                CoolerBackpack.store().save(coolerId);
            }
        }
    }

    private static java.util.List<java.util.UUID> allCoolerBackpackIds(Player player) {
        java.util.List<java.util.UUID> ids = new java.util.ArrayList<>();
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            addCoolerId(player.getInventory().getItem(i), ids);
        }
        addCoolerId(player.getOffhandItem(), ids);
        return ids;
    }

    private static void addCoolerId(ItemStack stack, java.util.List<java.util.UUID> ids) {
        if (!pathEquals(stack, "cooler")) {
            return;
        }
        String raw = stack.get(io.github.imazere.slimefun.registry.ModDataComponents.BACKPACK_ID.get());
        if (raw == null || raw.isBlank()) {
            return;
        }
        try {
            java.util.UUID parsed = java.util.UUID.fromString(raw);
            if (!ids.contains(parsed)) {
                ids.add(parsed);
            }
        } catch (IllegalArgumentException ignored) {
            // ignore malformed id
        }
    }

    private static void useStaff(Player player, String path, ItemStack staff) {
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        if (path.contains("fire")) {
            return;
        }
        if (path.contains("storm")) {
            if (player.getFoodData().getFoodLevel() < 4) {
                return;
            }
            int uses = staff.getOrDefault(io.github.imazere.slimefun.registry.ModDataComponents.LIMITED_USES.get(), 8);
            if (uses <= 0) {
                return;
            }
            var hit = player.level().clip(new net.minecraft.world.level.ClipContext(
                    player.getEyePosition(),
                    player.getEyePosition().add(player.getLookAngle().scale(30)),
                    net.minecraft.world.level.ClipContext.Block.COLLIDER,
                    net.minecraft.world.level.ClipContext.Fluid.NONE,
                    player));
            var strikePos = hit.getLocation();
            var boltType =
                    net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getValue(
                            Identifier.parse("minecraft:lightning_bolt"));
            if (boltType != null) {
                var bolt = boltType.create(serverLevel, net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
                if (bolt != null) {
                    bolt.setPos(strikePos.x, strikePos.y, strikePos.z);
                    serverLevel.addFreshEntity(bolt);
                }
            }
            player.getFoodData().eat(-4, 0f);
            staff.set(io.github.imazere.slimefun.registry.ModDataComponents.LIMITED_USES.get(), uses - 1);
            return;
        }
        if (path.contains("water")) {
            player.clearFire();
            for (LivingEntity near :
                    serverLevel.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(4))) {
                near.clearFire();
            }
            return;
        }
        if (path.contains("wind")) {
            if (player.getFoodData().getFoodLevel() < 2) {
                return;
            }
            player.getFoodData().eat(-2, 0f);
            Vec3 look = player.getLookAngle();
            player.setDeltaMovement(look.scale(1.4).add(0, 1.1, 0));
            player.fallDistance = 0f;
        }
    }

    private static double beheadChance(LivingEntity entity) {
        var key = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType());
        if (key == null) {
            return 0.0;
        }
        return switch (key.getPath()) {
            case "wither_skeleton" -> 0.25;
            case "piglin" -> 0.40;
            case "player" -> 0.70;
            default -> 0.40;
        };
    }

    private static ItemStack headDropFor(LivingEntity entity, Player killer) {
        var key = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType());
        if (key == null) {
            return ItemStack.EMPTY;
        }
        return switch (key.getPath()) {
            case "zombie" -> new ItemStack(Items.ZOMBIE_HEAD);
            case "skeleton" -> new ItemStack(Items.SKELETON_SKULL);
            case "creeper" -> new ItemStack(Items.CREEPER_HEAD);
            case "wither_skeleton" -> new ItemStack(Items.WITHER_SKELETON_SKULL);
            case "piglin" -> new ItemStack(Items.PIGLIN_HEAD);
            case "player" -> {
                ItemStack head = new ItemStack(Items.PLAYER_HEAD);
                if (entity instanceof Player victim) {
                    head.set(
                            net.minecraft.core.component.DataComponents.PROFILE,
                            net.minecraft.world.item.component.ResolvableProfile.createResolved(victim.getGameProfile()));
                } else {
                    head.set(
                            net.minecraft.core.component.DataComponents.PROFILE,
                            net.minecraft.world.item.component.ResolvableProfile.createResolved(killer.getGameProfile()));
                }
                yield head;
            }
            default -> ItemStack.EMPTY;
        };
    }

    private static boolean carriesItem(Player player, String path) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            if (pathEquals(player.getInventory().getItem(i), path)) {
                return true;
            }
        }
        return false;
    }

    private static boolean pathEquals(ItemStack stack, String path) {
        return slimefunPath(stack).filter(path::equals).isPresent();
    }

    private static Optional<String> slimefunPath(ItemStack stack) {
        return LogicalItemStackBridge.fromItemStack(stack).slimefunId().map(SlimefunItemId::path);
    }

    @SubscribeEvent
    public static void onSeekerUse(PlayerInteractEvent.RightClickItem event) {
        if (event.getLevel().isClientSide()) {
            return;
        }
        String path = slimefunPath(event.getItemStack()).orElse("");
        if (!"pickaxe_of_the_seeker".equals(path)) {
            return;
        }
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        BlockPos origin = event.getEntity().blockPosition();
        int found = 0;
        for (BlockPos at : BlockPos.betweenClosed(origin.offset(-8, -4, -8), origin.offset(8, 4, 8))) {
            var bs = level.getBlockState(at);
            if (!bs.isAir()
                    && (bs.is(Blocks.IRON_ORE) || bs.is(Blocks.COPPER_ORE) || bs.is(Blocks.GOLD_ORE))) {
                event.getEntity().sendSystemMessage(Component.literal(
                        "§eSeeker: ore at " + at.getX() + "," + at.getY() + "," + at.getZ()));
                if (++found >= 3) {
                    break;
                }
            }
        }
        event.setCanceled(true);
    }
}