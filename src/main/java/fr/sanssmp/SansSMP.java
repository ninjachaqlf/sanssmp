package fr.sanssmp;

import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;

import java.util.*;

public class SansSMP extends JavaPlugin implements Listener {

    private final String PREFIX = ChatColor.AQUA + "" + ChatColor.BOLD + "[Sans SMP] " + ChatColor.RESET;

    // Clés pour identifier nos items / entités
    private NamespacedKey swordKey;   // tag sur les épées
    private NamespacedKey ritualKey;  // tag sur l'item du rituel

    // Cooldowns : joueur -> (id épée -> timestamp de dernière utilisation)
    private final Map<UUID, Map<String, Long>> cooldowns = new HashMap<>();

    private boolean ritualActive = false; // un seul rituel à la fois

    @Override
    public void onEnable() {
        swordKey = new NamespacedKey(this, "sans_sword");
        ritualKey = new NamespacedKey(this, "ritual_item");
        getServer().getPluginManager().registerEvents(this, this);
        getLogger().info("Sans SMP activé ! Les épées légendaires sont prêtes.");
    }

    // ========================================================================
    //  COMMANDES
    // ========================================================================

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {

        if (command.getName().equalsIgnoreCase("epee")) {
            if (args.length < 1) {
                sender.sendMessage(PREFIX + ChatColor.RED + "Usage : /epee <dash|foudre|glace|vampire|vide|explosive> [joueur]");
                return true;
            }
            SwordType type = SwordType.fromId(args[0]);
            if (type == null) {
                sender.sendMessage(PREFIX + ChatColor.RED + "\u00C9p\u00E9e inconnue : " + args[0]);
                return true;
            }
            Player target;
            if (args.length >= 2) {
                target = Bukkit.getPlayerExact(args[1]);
                if (target == null) {
                    sender.sendMessage(PREFIX + ChatColor.RED + "Joueur introuvable : " + args[1]);
                    return true;
                }
            } else if (sender instanceof Player) {
                target = (Player) sender;
            } else {
                sender.sendMessage(PREFIX + ChatColor.RED + "Pr\u00E9cise un joueur depuis la console.");
                return true;
            }
            target.getInventory().addItem(type.createItem(swordKey));
            target.sendMessage(PREFIX + ChatColor.GREEN + "Tu as re\u00E7u : " + type.getDisplayName());
            return true;
        }

        if (command.getName().equalsIgnoreCase("rituel")) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(PREFIX + ChatColor.RED + "Cette commande doit \u00EAtre utilis\u00E9e en jeu.");
                return true;
            }
            if (ritualActive) {
                sender.sendMessage(PREFIX + ChatColor.RED + "Un rituel est d\u00E9j\u00E0 en cours !");
                return true;
            }
            SwordType type;
            if (args.length >= 1) {
                type = SwordType.fromId(args[0]);
                if (type == null) {
                    sender.sendMessage(PREFIX + ChatColor.RED + "\u00C9p\u00E9e inconnue : " + args[0]);
                    return true;
                }
            } else {
                SwordType[] all = SwordType.values();
                type = all[new Random().nextInt(all.length)];
            }
            startRitual(type, player.getLocation());
            return true;
        }

        return false;
    }

    // ========================================================================
    //  LE RITUEL
    // ========================================================================

    private void startRitual(SwordType type, Location center) {
        World world = center.getWorld();
        if (world == null) return;

        ritualActive = true;

        // L'épée apparaît à 3 blocs au-dessus du joueur
        Location loc = center.clone().add(0, 3, 0);
        ItemStack stack = type.createItem(swordKey);
        Item item = world.dropItem(loc, stack);

        item.setGravity(false);                       // elle flotte
        item.setVelocity(new Vector(0, 0, 0));
        item.setPickupDelay(Integer.MAX_VALUE);       // impossible à ramasser
        item.setInvulnerable(true);                   // indestructible
        item.setGlowing(true);                        // contour lumineux (glowing)
        item.setCustomNameVisible(true);
        item.setCustomName(type.getDisplayName());
        item.setCanMobPickup(false);
        item.setWillAge(false);                        // ne disparaît pas (Paper)
        item.getPersistentDataContainer().set(ritualKey, PersistentDataType.BYTE, (byte) 1);

        world.playSound(loc, Sound.BLOCK_BEACON_ACTIVATE, 1f, 1f);
        Bukkit.broadcastMessage(PREFIX + ChatColor.LIGHT_PURPLE + "Un RITUEL a commenc\u00E9 ! "
                + type.getDisplayName() + ChatColor.LIGHT_PURPLE
                + " flotte dans les airs... Elle tombera dans 2 minutes !");

        // Particules autour de l'épée tant qu'elle flotte
        BukkitTask particles = Bukkit.getScheduler().runTaskTimer(this, () -> {
            if (!item.isValid()) return;
            Location l = item.getLocation();
            world.spawnParticle(Particle.ENCHANT, l.clone().add(0, 0.5, 0), 12, 0.4, 0.4, 0.4, 0.5);
            world.spawnParticle(Particle.PORTAL, l, 8, 0.3, 0.3, 0.3, 0.2);
        }, 0L, 5L);

        // Comptes à rebours (en ticks : 20 ticks = 1 seconde)
        Bukkit.getScheduler().runTaskLater(this, () ->
                Bukkit.broadcastMessage(PREFIX + ChatColor.YELLOW + "L'\u00E9p\u00E9e tombe dans 60 secondes !"), 60 * 20L);
        Bukkit.getScheduler().runTaskLater(this, () ->
                Bukkit.broadcastMessage(PREFIX + ChatColor.GOLD + "L'\u00E9p\u00E9e tombe dans 30 secondes !"), 90 * 20L);
        Bukkit.getScheduler().runTaskLater(this, () ->
                Bukkit.broadcastMessage(PREFIX + ChatColor.RED + "L'\u00E9p\u00E9e tombe dans 10 secondes !"), 110 * 20L);

        // Au bout de 2 minutes : elle tombe, premier arrivé premier servi
        Bukkit.getScheduler().runTaskLater(this, () -> {
            particles.cancel();
            if (!item.isValid()) { ritualActive = false; return; }
            item.setGravity(true);          // elle tombe
            item.setInvulnerable(false);
            item.setPickupDelay(0);         // ramassable
            item.setCanMobPickup(false);
            world.strikeLightningEffect(item.getLocation());
            world.playSound(item.getLocation(), Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 1f, 1.2f);
            Bukkit.broadcastMessage(PREFIX + ChatColor.GREEN + "L'\u00E9p\u00E9e est TOMB\u00C9E ! "
                    + ChatColor.BOLD + "Premier arriv\u00E9, premier servi !");
        }, 120 * 20L);
    }

    @EventHandler
    public void onPickup(EntityPickupItemEvent event) {
        Item item = event.getItem();
        if (!item.getPersistentDataContainer().has(ritualKey, PersistentDataType.BYTE)) return;

        // Sécurité : seuls les joueurs peuvent gagner le rituel
        if (!(event.getEntity() instanceof Player player)) {
            event.setCancelled(true);
            return;
        }

        SwordType type = SwordType.fromItem(item.getItemStack(), swordKey);
        String name = (type != null) ? type.getDisplayName() : ChatColor.AQUA + "l'\u00E9p\u00E9e du rituel";

        Bukkit.broadcastMessage(PREFIX + ChatColor.GOLD + player.getName() + ChatColor.YELLOW
                + " a remport\u00E9 le rituel et obtenu " + name + ChatColor.YELLOW + " !");
        player.getWorld().playSound(player.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1f, 1f);
        ritualActive = false;
    }

    // ========================================================================
    //  CAPACITÉS DES ÉPÉES (clic droit)
    // ========================================================================

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        Action action = event.getAction();
        if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) return;

        Player player = event.getPlayer();
        ItemStack inHand = player.getInventory().getItemInMainHand();
        SwordType type = SwordType.fromItem(inHand, swordKey);
        if (type == null || type == SwordType.VAMPIRE) return; // vampire = passif

        if (isOnCooldown(player, type)) return;

        switch (type) {
            case DASH -> abilityDash(player);
            case FOUDRE -> abilityLightning(player);
            case GLACE -> abilityIce(player);
            case VIDE -> abilityVoid(player);
            case EXPLOSIVE -> abilityExplosive(player);
            default -> { }
        }
    }

    // --- Dash Sword : se propulser en avant ---
    private void abilityDash(Player player) {
        Vector dir = player.getLocation().getDirection().normalize().multiply(2.4);
        dir.setY(Math.max(dir.getY(), 0.35) + 0.25);
        player.setVelocity(dir);
        player.getWorld().playSound(player.getLocation(), Sound.ENTITY_ENDER_DRAGON_FLAP, 1f, 1.6f);

        // Petite traînée d'énergie cyan pendant le dash
        Bukkit.getScheduler().runTaskTimer(this, new Runnable() {
            int ticks = 0;
            @Override public void run() {
                if (ticks++ > 10 || !player.isOnline()) return;
                player.getWorld().spawnParticle(Particle.DRIPPING_DRIPSTONE_WATER,
                        player.getLocation().add(0, 1, 0), 6, 0.2, 0.3, 0.2, 0);
                player.getWorld().spawnParticle(Particle.SOUL_FIRE_FLAME,
                        player.getLocation().add(0, 0.2, 0), 4, 0.2, 0.1, 0.2, 0.01);
            }
        }, 0L, 1L);
    }

    // --- Lame de Foudre : éclair + dégâts de zone ---
    private void abilityLightning(Player player) {
        Block target = player.getTargetBlockExact(30);
        Location loc = (target != null) ? target.getLocation().add(0.5, 1, 0.5)
                : player.getEyeLocation().add(player.getLocation().getDirection().multiply(15));
        World world = player.getWorld();
        world.strikeLightning(loc);
        for (Entity e : world.getNearbyEntities(loc, 4, 4, 4)) {
            if (e instanceof LivingEntity le && !e.equals(player)) {
                le.damage(8.0, player);
            }
        }
    }

    // --- Lame de Glace : geler la cible ---
    private void abilityIce(Player player) {
        World world = player.getWorld();
        RayTraceResult res = world.rayTraceEntities(
                player.getEyeLocation(),
                player.getEyeLocation().getDirection(),
                25, 1.0,
                e -> e != player && e instanceof LivingEntity);

        if (res != null && res.getHitEntity() instanceof LivingEntity le) {
            le.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 100, 4));
            le.addPotionEffect(new PotionEffect(PotionEffectType.MINING_FATIGUE, 100, 2));
            le.setFreezeTicks(160);
            le.getWorld().spawnParticle(Particle.SNOWFLAKE, le.getLocation().add(0, 1, 0), 30, 0.5, 0.8, 0.5, 0.05);
            le.getWorld().playSound(le.getLocation(), Sound.BLOCK_GLASS_BREAK, 1f, 1.4f);
        } else {
            player.sendMessage(PREFIX + ChatColor.GRAY + "Aucune cible \u00E0 geler.");
        }
    }

    // --- Lame du Vide : se téléporter au bloc visé ---
    private void abilityVoid(Player player) {
        Block target = player.getTargetBlockExact(40);
        if (target == null) {
            player.sendMessage(PREFIX + ChatColor.GRAY + "Aucun bloc en vue pour te t\u00E9l\u00E9porter.");
            return;
        }
        Location from = player.getLocation();
        Location dest = target.getLocation().add(0.5, 1, 0.5);
        dest.setYaw(from.getYaw());
        dest.setPitch(from.getPitch());

        from.getWorld().spawnParticle(Particle.PORTAL, from.add(0, 1, 0), 40, 0.4, 0.8, 0.4, 0.6);
        player.teleport(dest);
        dest.getWorld().spawnParticle(Particle.PORTAL, dest.clone().add(0, 1, 0), 40, 0.4, 0.8, 0.4, 0.6);
        player.getWorld().playSound(dest, Sound.ENTITY_ENDERMAN_TELEPORT, 1f, 1f);
    }

    // --- Lame Explosive : explosion sans casser les blocs ---
    private void abilityExplosive(Player player) {
        Block target = player.getTargetBlockExact(40);
        Location loc = (target != null) ? target.getLocation().add(0.5, 1, 0.5)
                : player.getEyeLocation().add(player.getLocation().getDirection().multiply(12));
        // power 3.0, pas de feu, pas de destruction de blocs
        player.getWorld().createExplosion(loc, 3.0f, false, false, player);
    }

    // --- Lame Vampirique : vol de vie (passif, à l'attaque) ---
    @EventHandler
    public void onDamage(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player player)) return;
        SwordType type = SwordType.fromItem(player.getInventory().getItemInMainHand(), swordKey);
        if (type != SwordType.VAMPIRE) return;

        double heal = event.getFinalDamage() * 0.35;
        double max = player.getMaxHealth();
        player.setHealth(Math.min(player.getHealth() + heal, max));
        player.getWorld().spawnParticle(Particle.HEART, player.getLocation().add(0, 2, 0), 3, 0.3, 0.3, 0.3, 0);
    }

    // ========================================================================
    //  COOLDOWNS
    // ========================================================================

    private boolean isOnCooldown(Player player, SwordType type) {
        if (type.getCooldown() <= 0) return false;
        long now = System.currentTimeMillis();
        Map<String, Long> map = cooldowns.computeIfAbsent(player.getUniqueId(), k -> new HashMap<>());
        long readyAt = map.getOrDefault(type.getId(), 0L) + type.getCooldown() * 1000L;
        if (now < readyAt) {
            double left = (readyAt - now) / 1000.0;
            player.sendActionBar(Component.text(String.format("Recharge : %.1fs", left), NamedTextColor.RED));
            return true;
        }
        map.put(type.getId(), now);
        return false;
    }
}
