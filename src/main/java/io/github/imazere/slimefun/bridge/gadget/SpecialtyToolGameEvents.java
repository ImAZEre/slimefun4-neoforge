package io.github.imazere.slimefun.bridge.gadget;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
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
import io.github.imazere.slimefun.bridge.inventory.LogicalItemStackBridge;
import io.github.imazere.slimefun.api.combat.ProjectileDefinition;
import io.github.imazere.slimefun.api.combat.DamageType;

/**
 * Long-tail specialty tools / gadgets: vein mining, seismic axe, combat swords, multimeter,
 * portable crafter, wearables, cooler juices.
 */
@EventBusSubscriber(modid = Slimefun.MOD_ID)
public final class SpecialtyToolGameEvents {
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
        if (ThreadLocalRandom.current().nextDouble() > 0.12) {
            return;
        }
        LivingEntity dead = event.getEntity();
        ItemStack head = headDropFor(dead);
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
            shootStaff(player, path);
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
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide() || player.tickCount % 20 != 0) {
            return;
        }
        Level level = player.level();
        if (pathEquals(player.getItemBySlot(EquipmentSlot.HEAD), "night_vision_goggles")) {
            player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 240, 0, true, false));
        }
        if (pathEquals(player.getItemBySlot(EquipmentSlot.HEAD), "scuba_helmet")) {
            player.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 240, 0, true, false));
        }
        if (pathEquals(player.getItemBySlot(EquipmentSlot.HEAD), "solar_helmet")
                && level.canSeeSky(player.blockPosition())
                && level.getBrightness(LightLayer.SKY, player.blockPosition()) > 10) {
            solarChargeHeldJetGadgets(player);
        }
        if (carriesItem(player, "parachute") && player.getDeltaMovement().y < -0.5) {
            Vec3 motion = player.getDeltaMovement();
            player.setDeltaMovement(motion.x, Math.max(motion.y, -0.35), motion.z);
        }
        if (player.getFoodData().getFoodLevel() < 18 && carriesItem(player, "cooler")) {
            feedJuiceFromInventory(player);
        }
        if (pathEquals(player.getMainHandItem(), "grandmas_walking_stick")
                || pathEquals(player.getMainHandItem(), "grandpas_walking_stick")) {
            player.addEffect(new MobEffectInstance(MobEffects.SPEED, 10, 0, true, false));
        }
    }

    private static void feedJuiceFromInventory(Player player) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            Optional<SlimefunItemId> id = LogicalItemStackBridge.fromItemStack(stack).slimefunId();
            if (id.isEmpty() || !id.get().path().endsWith("_juice")) {
                continue;
            }
            stack.shrink(1);
            player.getFoodData().eat(4, 0.4f);
            return;
        }
    }

    private static void solarChargeHeldJetGadgets(Player player) {
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        Optional<SlimefunItemId> id = LogicalItemStackBridge.fromItemStack(chest).slimefunId();
        if (id.isEmpty()) {
            return;
        }
        Optional<JetpackSpec> spec = JetpackSpec.get(id.get());
        if (spec.isEmpty()) {
            return;
        }
        ItemCharge charge = JetpackGameEvents.readCharge(chest, spec.get().capacity());
        if (charge.insert(4f) > 0f) {
            JetpackGameEvents.writeCharge(chest, charge);
        }
    }

    private static void shootStaff(Player player, String path) {
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        DamageType type = path.contains("fire") ? DamageType.EXPLOSION : DamageType.PROJECTILE;
        float damage = path.contains("storm") ? 10f : 6f;
        SlimefunItemId projectileId = SlimefunItemId.parse("slimefun:staff_" + path);
        var def = ProjectileDefinition.builder(projectileId)
                .baseDamage(damage)
                .speed(2f)
                .damageType(type)
                .build();
        var arrow = ProjectileSpawner.spawnFromShooter(serverLevel, player, def);
        if (path.contains("fire")) {
            arrow.setRemainingFireTicks(100);
        }
    }

    private static ItemStack headDropFor(LivingEntity entity) {
        return entity.getType().getCategory() == net.minecraft.world.entity.MobCategory.MONSTER
                ? new ItemStack(Items.ZOMBIE_HEAD)
                : ItemStack.EMPTY;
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