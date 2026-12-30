package dev.sacdj.scdcc;

import net.md_5.bungee.api.ChatColor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mannequin;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Straight port of SCDI's own DummyManager - a static {@link Mannequin}
 * target for testing without a second real player. Reads its own {@code
 * dummy.*} config directly from SCDCC's config.yml, independent of either
 * product's own (now-unused-when-this-is-present) dummy settings. Each
 * product's own {@code DummyListener} still decides whether a dummy hit
 * tags the attacker (that needs ITS OWN CombatManager, so it's never
 * centralized here) - this only owns the entity/health/damage simulation
 * itself.
 */
public final class FamilyDummyService implements FamilyDummyApi {

    private final JavaPlugin plugin;
    private final NamespacedKey ownerKey;

    private final Map<UUID, Long> spawnCooldownUntil = new ConcurrentHashMap<>();
    private final Map<UUID, DummyState> dummies = new ConcurrentHashMap<>();

    private BukkitTask regenTask;
    private BukkitTask lookTask;
    private BukkitTask pickupTask;
    private BukkitTask pinTask;
    private long regenTickCounter;
    private long lookTickCounter;
    private final Map<UUID, Long> pickupCooldownUntil = new ConcurrentHashMap<>();

    public FamilyDummyService(JavaPlugin plugin) {
        this.plugin = plugin;
        this.ownerKey = new NamespacedKey(plugin, "dummy_owner");
    }

    public void start() {
        regenTask = plugin.getServer().getScheduler().runTaskTimer(plugin, this::tickRegen, 0L, 1L);
        lookTask = plugin.getServer().getScheduler().runTaskTimer(plugin, this::tickLook, 0L, 1L);
        pickupTask = plugin.getServer().getScheduler().runTaskTimer(plugin, this::tickPickup, 0L, 10L);
        pinTask = plugin.getServer().getScheduler().runTaskTimer(plugin, this::tickPin, 0L, 1L);
    }

    public void stop() {
        if (regenTask != null) {
            regenTask.cancel();
        }
        if (lookTask != null) {
            lookTask.cancel();
        }
        if (pickupTask != null) {
            pickupTask.cancel();
        }
        if (pinTask != null) {
            pinTask.cancel();
        }
    }

    private void tickPin() {
        if (dummies.isEmpty()) {
            return;
        }
        for (Map.Entry<UUID, DummyState> entry : dummies.entrySet()) {
            DummyState state = entry.getValue();
            if (!state.pinned || state.spawnLocation == null) {
                continue;
            }
            Entity entity = plugin.getServer().getEntity(entry.getKey());
            if (!(entity instanceof Mannequin dummy)) {
                continue;
            }
            Location loc = dummy.getLocation();
            Location home = state.spawnLocation;
            if (loc.getX() != home.getX() || loc.getY() != home.getY() || loc.getZ() != home.getZ()) {
                dummy.teleport(new Location(home.getWorld(), home.getX(), home.getY(), home.getZ(),
                        loc.getYaw(), loc.getPitch()));
            }
        }
    }

    @Override
    public boolean isDummy(Entity entity) {
        return dummies.containsKey(entity.getUniqueId());
    }

    @Override
    public List<Mannequin> currentDummies() {
        List<Mannequin> result = new ArrayList<>();
        for (UUID id : dummies.keySet()) {
            Entity entity = plugin.getServer().getEntity(id);
            if (entity instanceof Mannequin mannequin) {
                result.add(mannequin);
            }
        }
        return result;
    }

    @Override
    public String spawn(Player requester) {
        long now = System.currentTimeMillis();
        Long cooldownUntil = spawnCooldownUntil.get(requester.getUniqueId());
        if (cooldownUntil != null && now < cooldownUntil) {
            long remainSeconds = (cooldownUntil - now + 999) / 1000;
            return "Dummy spawn is on cooldown - " + remainSeconds + "s left.";
        }

        long perPlayerCount = dummies.values().stream()
                .filter(state -> state.ownerId.equals(requester.getUniqueId())).count();
        if (perPlayerCount >= maxPerPlayer()) {
            return "You already have " + maxPerPlayer() + " dummies out (your limit).";
        }
        if (dummies.size() >= maxTotal()) {
            return "The server-wide dummy limit (" + maxTotal() + ") has been reached.";
        }

        Location loc = requester.getLocation().clone();
        loc.add(loc.getDirection().normalize().multiply(2));
        loc.setY(requester.getLocation().getY());

        Mannequin dummy = requester.getWorld().spawn(loc, Mannequin.class, m -> {
            m.setImmovable(immobile());
            m.setGravity(!noGravity());
            AttributeInstance maxHealth = m.getAttribute(Attribute.MAX_HEALTH);
            if (maxHealth != null) {
                maxHealth.setBaseValue(maxHealth());
            }
            m.setHealth(maxHealth());
        });
        dummy.getPersistentDataContainer().set(ownerKey, PersistentDataType.STRING, requester.getUniqueId().toString());

        DummyState state = new DummyState(requester.getUniqueId());
        state.simHp = oneShotDamage();
        state.invincible = invincibleDefault();
        state.pinned = pinnedDefault();
        state.spawnLocation = dummy.getLocation().clone();
        state.lastHitMillis = now;
        dummies.put(dummy.getUniqueId(), state);

        spawnCooldownUntil.put(requester.getUniqueId(), now + spawnCooldownSeconds() * 1000);

        if (showHealth()) {
            spawnHealthDisplay(dummy, state);
        }
        return null;
    }

    @Override
    public void remove(Mannequin dummy) {
        DummyState state = dummies.remove(dummy.getUniqueId());
        if (state != null && state.healthDisplayId != null) {
            Entity display = plugin.getServer().getEntity(state.healthDisplayId);
            if (display != null) {
                display.remove();
            }
        }
        dummy.remove();
    }

    @Override
    public int removeAll() {
        int count = 0;
        for (UUID id : dummies.keySet()) {
            Entity entity = plugin.getServer().getEntity(id);
            if (entity instanceof Mannequin mannequin) {
                remove(mannequin);
                count++;
            }
        }
        return count;
    }

    @Override
    public void setInvincible(Mannequin dummy, boolean invincible) {
        DummyState state = dummies.get(dummy.getUniqueId());
        if (state != null) {
            state.invincible = invincible;
        }
    }

    @Override
    public boolean isInvincible(Mannequin dummy) {
        DummyState state = dummies.get(dummy.getUniqueId());
        return state != null && state.invincible;
    }

    @Override
    public void setPinned(Mannequin dummy, boolean pinned) {
        DummyState state = dummies.get(dummy.getUniqueId());
        if (state != null) {
            state.pinned = pinned;
            if (pinned) {
                state.spawnLocation = dummy.getLocation().clone();
            }
        }
    }

    @Override
    public boolean isPinned(Mannequin dummy) {
        DummyState state = dummies.get(dummy.getUniqueId());
        return state != null && state.pinned;
    }

    @Override
    public void handleDamage(Mannequin dummy, EntityDamageEvent event) {
        DummyState state = dummies.get(dummy.getUniqueId());
        if (state == null) {
            return;
        }
        event.setCancelled(true);

        long now = System.currentTimeMillis();
        if (now < state.invulnerableUntilMillis) {
            return;
        }

        double damage = event.getFinalDamage();
        if (damage <= 0) {
            return;
        }
        boolean firstHit = state.hitThisEncounter.compareAndSet(false, true);
        if (firstHit) {
            state.encounterStartMillis = now;
            state.damageThisEncounter = 0;
        }
        if (damageNumbers()) {
            spawnDamagePopup(dummy, damage);
        }
        if (extinguishInCombat() && dummy.getFireTicks() > 0) {
            dummy.setFireTicks(0);
        }
        state.lastHitMillis = now;
        state.simHp -= damage;
        state.damageThisEncounter += damage;
        dummy.setHealth(Math.max(1.0, dummy.getHealth() - damage));

        if (state.simHp <= 0) {
            if (state.invincible) {
                cheatDeath(dummy, state);
            } else {
                killDummy(dummy, state, firstHit);
                return;
            }
        }
        updateHealthDisplay(dummy, state);
    }

    private void cheatDeath(Mannequin dummy, DummyState state) {
        AttributeInstance maxHealth = dummy.getAttribute(Attribute.MAX_HEALTH);
        double max = maxHealth != null ? maxHealth.getValue() : maxHealth();
        dummy.setHealth(max);
        state.simHp = oneShotDamage();
        state.damageThisEncounter = 0;

        if (extinguishOnCheatDeath() && dummy.getFireTicks() > 0) {
            dummy.setFireTicks(0);
        }
        if (cheatDeathInvulnerability()) {
            state.invulnerableUntilMillis = System.currentTimeMillis() + cheatDeathInvulnerabilityTicks() * 50L;
        }

        dummy.getWorld().spawnParticle(cheatDeathParticle(), dummy.getLocation().add(0, 1, 0), 25);
        if (cheatDeathSoundTotem()) {
            dummy.getWorld().playSound(dummy.getLocation(), org.bukkit.Sound.ITEM_TOTEM_USE, 1.0f, 1.0f);
        }
        if (cheatDeathSoundAllay()) {
            dummy.getWorld().playSound(dummy.getLocation(), org.bukkit.Sound.ENTITY_ALLAY_ITEM_GIVEN, 1.0f, 1.0f);
        }
        if (announceCheatedDeath()) {
            broadcastNear(dummy.getLocation(), ChatColor.LIGHT_PURPLE + "A test dummy cheated death!");
        }
    }

    private void killDummy(Mannequin dummy, DummyState state, boolean wasOneShot) {
        EntityEquipment equipment = dummy.getEquipment();
        if (equipment != null) {
            for (ItemStack item : equipment.getArmorContents()) {
                dropItem(dummy, item);
            }
            dropItem(dummy, equipment.getItemInMainHand());
            dropItem(dummy, equipment.getItemInOffHand());
        }

        if (wasOneShot && announceOneShot()) {
            broadcastNear(dummy.getLocation(), ChatColor.GOLD + "" + ChatColor.BOLD + "ONE SHOT" + ChatColor.RESET
                    + ChatColor.GRAY + " - a test dummy went down in a single hit!");
        }
        if (announceTimeToKill() && state.encounterStartMillis > 0) {
            double seconds = (System.currentTimeMillis() - state.encounterStartMillis) / 1000.0;
            broadcastNear(dummy.getLocation(), ChatColor.GRAY + String.format("Dummy killed in %.2fs", seconds));
        }

        remove(dummy);
    }

    private void broadcastNear(Location origin, String message) {
        double range = announceRange();
        if (range <= 0) {
            Bukkit.broadcastMessage(message);
            return;
        }
        double rangeSq = range * range;
        for (Player player : origin.getWorld().getPlayers()) {
            if (player.getLocation().distanceSquared(origin) <= rangeSq) {
                player.sendMessage(message);
            }
        }
    }

    private void spawnDamagePopup(Mannequin dummy, double damage) {
        double offsetX = (Math.random() - 0.5) * 0.6;
        double offsetZ = (Math.random() - 0.5) * 0.6;
        Location loc = dummy.getLocation().add(offsetX, 2.0, offsetZ);
        TextDisplay popup = dummy.getWorld().spawn(loc, TextDisplay.class, td -> {
            td.setBillboard(org.bukkit.entity.Display.Billboard.CENTER);
            td.setText(ChatColor.RED + String.format("-%.1f", damage));
            td.setSeeThrough(false);
        });
        plugin.getServer().getScheduler().runTaskLater(plugin, popup::remove, 20L);
    }

    private void dropItem(Mannequin dummy, ItemStack item) {
        if (item != null && item.getType() != org.bukkit.Material.AIR) {
            dummy.getWorld().dropItemNaturally(dummy.getLocation(), item);
        }
    }

    private void spawnHealthDisplay(Mannequin dummy, DummyState state) {
        TextDisplay display = dummy.getWorld().spawn(dummy.getLocation().add(0, 2.4, 0), TextDisplay.class, td -> {
            td.setBillboard(org.bukkit.entity.Display.Billboard.CENTER);
            td.setSeeThrough(false);
        });
        state.healthDisplayId = display.getUniqueId();
        dummy.addPassenger(display);
        updateHealthDisplay(dummy, state);
    }

    private void updateHealthDisplay(Mannequin dummy, DummyState state) {
        if (state.healthDisplayId == null) {
            return;
        }
        Entity displayEntity = plugin.getServer().getEntity(state.healthDisplayId);
        if (!(displayEntity instanceof TextDisplay display)) {
            return;
        }
        AttributeInstance maxHealth = dummy.getAttribute(Attribute.MAX_HEALTH);
        double max = maxHealth != null ? maxHealth.getValue() : maxHealth();
        String text = ChatColor.WHITE + String.format("%.0f / %.0f", dummy.getHealth(), max);
        double dps = liveDps(state);
        if (dps > 0) {
            text += ChatColor.GRAY + "  " + ChatColor.RED + String.format("%.1f DPS", dps);
        }
        display.setText(text);
    }

    private double liveDps(DummyState state) {
        if (state.encounterStartMillis <= 0 || state.damageThisEncounter <= 0) {
            return 0;
        }
        long elapsedTicks = (System.currentTimeMillis() - state.encounterStartMillis) / 50;
        long effectiveTicks = Math.max(dpsWindowTicks(), elapsedTicks);
        if (effectiveTicks <= 0) {
            return 0;
        }
        return state.damageThisEncounter / (effectiveTicks / 20.0);
    }

    private void tickRegen() {
        if (dummies.isEmpty()) {
            return;
        }
        regenTickCounter++;
        if (regenTickCounter % regenIntervalTicks() != 0) {
            return;
        }
        if (!regenEnabled()) {
            return;
        }
        long now = System.currentTimeMillis();
        long delayMillis = regenDelaySeconds() * 1000;
        for (Iterator<Map.Entry<UUID, DummyState>> it = dummies.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<UUID, DummyState> entry = it.next();
            Entity entity = plugin.getServer().getEntity(entry.getKey());
            if (!(entity instanceof Mannequin dummy)) {
                it.remove();
                continue;
            }
            DummyState state = entry.getValue();
            if (now - state.lastHitMillis < delayMillis) {
                continue;
            }
            AttributeInstance maxHealth = dummy.getAttribute(Attribute.MAX_HEALTH);
            double max = maxHealth != null ? maxHealth.getValue() : maxHealth();
            if (dummy.getHealth() < max) {
                dummy.setHealth(Math.min(max, dummy.getHealth() + regenAmount()));
            }
            if (state.simHp < oneShotDamage()) {
                state.simHp = Math.min(oneShotDamage(), state.simHp + regenAmount());
            }
            if (dummy.getHealth() >= max) {
                state.hitThisEncounter.set(false);
                state.encounterStartMillis = 0;
                state.damageThisEncounter = 0;
            }
            updateHealthDisplay(dummy, state);
        }
    }

    private void tickPickup() {
        if (dummies.isEmpty() || !pickupItems()) {
            return;
        }
        long now = System.currentTimeMillis();
        for (UUID id : dummies.keySet()) {
            Entity entity = plugin.getServer().getEntity(id);
            if (!(entity instanceof Mannequin dummy)) {
                continue;
            }
            Long cooldownUntil = pickupCooldownUntil.get(id);
            if (cooldownUntil != null && now < cooldownUntil) {
                continue;
            }
            for (Entity nearby : dummy.getNearbyEntities(1.5, 1.5, 1.5)) {
                if (nearby instanceof Item item && tryEquip(dummy, item.getItemStack())) {
                    item.remove();
                    pickupCooldownUntil.put(id, now + 1000);
                    break;
                }
            }
        }
    }

    private boolean tryEquip(Mannequin dummy, ItemStack stack) {
        EquipmentSlot slot = armorSlotFor(stack.getType());
        if (slot == null) {
            return false;
        }
        EntityEquipment equipment = dummy.getEquipment();
        if (equipment == null) {
            return false;
        }
        ItemStack existing = equipment.getItem(slot);
        if (existing != null && existing.getType() != org.bukkit.Material.AIR) {
            dropItem(dummy, existing);
        }
        equipment.setItem(slot, stack);
        return true;
    }

    private EquipmentSlot armorSlotFor(org.bukkit.Material material) {
        String name = material.name();
        if (name.endsWith("_HELMET")) {
            return EquipmentSlot.HEAD;
        }
        if (name.endsWith("_CHESTPLATE")) {
            return EquipmentSlot.CHEST;
        }
        if (name.endsWith("_LEGGINGS")) {
            return EquipmentSlot.LEGS;
        }
        if (name.endsWith("_BOOTS")) {
            return EquipmentSlot.FEET;
        }
        return null;
    }

    private void tickLook() {
        if (dummies.isEmpty() || !lookAtPlayer()) {
            return;
        }
        lookTickCounter++;
        if (lookTickCounter % 2 != 0) {
            return;
        }
        for (UUID id : dummies.keySet()) {
            Entity entity = plugin.getServer().getEntity(id);
            if (!(entity instanceof Mannequin dummy)) {
                continue;
            }
            LivingEntity nearest = null;
            double nearestDistSq = lookRange() * lookRange();
            for (Entity nearby : dummy.getNearbyEntities(lookRange(), lookRange(), lookRange())) {
                if (nearby instanceof Player player) {
                    double distSq = player.getLocation().distanceSquared(dummy.getLocation());
                    if (distSq < nearestDistSq) {
                        nearestDistSq = distSq;
                        nearest = player;
                    }
                }
            }
            if (nearest != null) {
                Location look = dummy.getLocation().clone();
                Location target = nearest.getEyeLocation();
                Location from = dummy.getEyeLocation();
                double dx = target.getX() - from.getX();
                double dy = target.getY() - from.getY();
                double dz = target.getZ() - from.getZ();
                double distanceXZ = Math.sqrt(dx * dx + dz * dz);
                look.setYaw((float) Math.toDegrees(Math.atan2(-dx, dz)));
                look.setPitch((float) Math.toDegrees(-Math.atan2(dy, distanceXZ)));
                dummy.teleport(look);
            }
        }
    }

    // ---- config (SCDCC's own config.yml, dummy.* section) ----

    private long spawnCooldownSeconds() {
        return plugin.getConfig().getLong("dummy.spawn-cooldown-seconds", 30);
    }

    private int maxPerPlayer() {
        return plugin.getConfig().getInt("dummy.max-per-player", 2);
    }

    private int maxTotal() {
        return plugin.getConfig().getInt("dummy.max-total", 10);
    }

    private double maxHealth() {
        return plugin.getConfig().getDouble("dummy.max-health", 1000.0);
    }

    private double oneShotDamage() {
        return plugin.getConfig().getDouble("dummy.one-shot-damage", 20.0);
    }

    private boolean invincibleDefault() {
        return plugin.getConfig().getBoolean("dummy.invincible-default", false);
    }

    private boolean immobile() {
        return plugin.getConfig().getBoolean("dummy.immobile", true);
    }

    private boolean pinnedDefault() {
        return plugin.getConfig().getBoolean("dummy.pinned-default", false);
    }

    private boolean noGravity() {
        return plugin.getConfig().getBoolean("dummy.no-gravity", false);
    }

    private boolean lookAtPlayer() {
        return plugin.getConfig().getBoolean("dummy.look-at-player", true);
    }

    private double lookRange() {
        return plugin.getConfig().getDouble("dummy.look-range", 5.0);
    }

    private boolean regenEnabled() {
        return plugin.getConfig().getBoolean("dummy.regen-enabled", true);
    }

    private long regenDelaySeconds() {
        return plugin.getConfig().getLong("dummy.regen-delay-seconds", 5);
    }

    private double regenAmount() {
        return plugin.getConfig().getDouble("dummy.regen-amount", 1.0);
    }

    private long regenIntervalTicks() {
        return Math.max(1, plugin.getConfig().getLong("dummy.regen-interval-ticks", 20));
    }

    private boolean showHealth() {
        return plugin.getConfig().getBoolean("dummy.show-health", true);
    }

    private boolean damageNumbers() {
        return plugin.getConfig().getBoolean("dummy.damage-numbers", true);
    }

    private boolean announceOneShot() {
        return plugin.getConfig().getBoolean("dummy.announce-one-shot", true);
    }

    private boolean announceTimeToKill() {
        return plugin.getConfig().getBoolean("dummy.announce-time-to-kill", true);
    }

    private boolean pickupItems() {
        return plugin.getConfig().getBoolean("dummy.pickup-items", false);
    }

    private double announceRange() {
        return plugin.getConfig().getDouble("dummy.announce-range", 24.0);
    }

    private boolean announceCheatedDeath() {
        return plugin.getConfig().getBoolean("dummy.announce-cheated-death", false);
    }

    private boolean extinguishInCombat() {
        return plugin.getConfig().getBoolean("dummy.extinguish-in-combat", false);
    }

    private boolean extinguishOnCheatDeath() {
        return plugin.getConfig().getBoolean("dummy.extinguish-on-cheat-death", true);
    }

    private boolean cheatDeathInvulnerability() {
        return plugin.getConfig().getBoolean("dummy.cheat-death-invulnerability", false);
    }

    private long cheatDeathInvulnerabilityTicks() {
        return plugin.getConfig().getLong("dummy.cheat-death-invulnerability-ticks", 20);
    }

    private boolean cheatDeathSoundTotem() {
        return plugin.getConfig().getBoolean("dummy.cheat-death-sound-totem", true);
    }

    private boolean cheatDeathSoundAllay() {
        return plugin.getConfig().getBoolean("dummy.cheat-death-sound-allay", true);
    }

    private Particle cheatDeathParticle() {
        String id = plugin.getConfig().getString("dummy.cheat-death-particle", "minecraft:electric_spark");
        String path = id.startsWith("minecraft:") ? id.substring("minecraft:".length()) : id;
        try {
            return Particle.valueOf(path.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return Particle.ELECTRIC_SPARK;
        }
    }

    private long dpsWindowTicks() {
        return Math.max(1, plugin.getConfig().getLong("dummy.dps-window-ticks", 40));
    }

    private static final class DummyState {
        final UUID ownerId;
        double simHp;
        boolean invincible;
        boolean pinned;
        Location spawnLocation;
        long lastHitMillis;
        long encounterStartMillis;
        double damageThisEncounter;
        long invulnerableUntilMillis;
        final java.util.concurrent.atomic.AtomicBoolean hitThisEncounter = new java.util.concurrent.atomic.AtomicBoolean(false);
        UUID healthDisplayId;

        DummyState(UUID ownerId) {
            this.ownerId = ownerId;
        }
    }
}
