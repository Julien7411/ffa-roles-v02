package fr.ffaroles.roles;

import fr.ffaroles.FFARolesPlugin;
import fr.ffaroles.Role;
import fr.ffaroles.fx.Fx;
import fr.ffaroles.fx.Ring;
import fr.ffaroles.fx.Shapes;
import fr.ffaroles.util.Targets;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

public final class SukunaRole extends Role {

    private static final Particle.DustOptions DARK_RED = Fx.dust(150, 10, 20, 1.5f);
    private static final BlockData WHITE = Material.WHITE_CONCRETE.createBlockData();
    private static final BlockData BLACK = Material.BLACKSTONE.createBlockData();
    private static final BlockData CRIMSON = Material.RED_NETHER_BRICKS.createBlockData();

    public SukunaRole(FFARolesPlugin plugin) {
        super(plugin, "sukuna", "Sukuna", "Jujutsu Kaisen", NamedTextColor.DARK_RED, Material.BONE,
                "Demantelement", 6, "Fendre", 10, "Sanctuaire",
                "Roi des fleaux : recupere 3 coeurs a chaque kill");
    }

    // ---------- Demantelement : rafale de 5 grandes entailles en X ----------
    @Override
    public boolean ability1(Player p) {
        for (int i = 0; i < 5; i++) {
            Bukkit.getScheduler().runTaskLater(plugin, () -> slash(p), i * 2L);
        }
        return true;
    }

    private void slash(Player p) {
        if (!p.isOnline() || p.isDead()) {
            return;
        }
        ThreadLocalRandom r = ThreadLocalRandom.current();
        Location eye = p.getEyeLocation();
        Vector dir = eye.getDirection().clone().rotateAroundY(Math.toRadians(r.nextDouble(-14, 14)));
        dir.setY(dir.getY() + r.nextDouble(-0.12, 0.12));
        dir.normalize();

        World w = eye.getWorld();
        w.playSound(eye, Sound.ENTITY_PLAYER_ATTACK_SWEEP, 1f, 0.7f + (float) r.nextDouble(0.5));
        Set<UUID> hit = new HashSet<>();
        double reach = 14.0;
        for (double d = 1.0; d <= 14.0; d += 0.6) {
            Location l = eye.clone().add(dir.clone().multiply(d));
            if (!l.getBlock().isPassable()) {
                reach = d;
                break;
            }
            Fx.p(l, Particle.DUST, 1, 0.05, DARK_RED);
            Fx.p(l, Particle.CRIT, 1, 0.05, null);
            for (LivingEntity target : Targets.near(p, l, 1.4)) {
                if (hit.add(target.getUniqueId())) {
                    Targets.hurt(p, target, 3.5);
                    Vector push = dir.clone().multiply(0.5);
                    push.setY(0.2);
                    target.setVelocity(push);
                }
            }
        }

        // grande croix de lames 3D au milieu de la trajectoire + petite a l'impact
        Location mid = eye.clone().add(dir.clone().multiply(Math.min(reach, 7.0)));
        mid.setDirection(dir);
        Shapes.cross(plugin, mid, WHITE, 6.5f, 3.2f, 5);
        Location end = eye.clone().add(dir.clone().multiply(reach));
        end.setDirection(dir);
        Shapes.cross(plugin, end, WHITE, 3.0f, 2.0f, 4);
    }

    // ---------- Fendre : dash tranchant qui laisse une traine de lames ----------
    @Override
    public boolean ability2(Player p) {
        World w = p.getWorld();
        w.playSound(p.getLocation(), Sound.ENTITY_PLAYER_ATTACK_SWEEP, 1.2f, 0.5f);
        Vector dir = p.getLocation().getDirection().clone();
        dir.setY(Math.max(-0.3, Math.min(dir.getY(), 0.35)));
        dir.normalize();
        Vector velocity = dir.clone().multiply(1.9);
        velocity.setY(velocity.getY() + 0.12);
        Set<UUID> hit = new HashSet<>();

        new BukkitRunnable() {
            int t = 0;

            @Override
            public void run() {
                t++;
                if (t > 6 || !p.isOnline() || p.isDead()) {
                    if (p.isOnline()) {
                        Shapes.shockwave(plugin, p.getLocation().add(0, 1, 0), 4.0, 10, WHITE, 0.35f, 6);
                    }
                    cancel();
                    return;
                }
                p.setVelocity(velocity);
                p.setFallDistance(0f);
                Location body = p.getLocation().add(0, 1.0, 0);
                Fx.sphere(body, 1.3, 16, Particle.DUST, DARK_RED);
                Fx.p(body, Particle.SWEEP_ATTACK, 1, 0.4, null);

                Location bladeLoc = body.clone();
                bladeLoc.setDirection(dir);
                Shapes.cross(plugin, bladeLoc, WHITE, 3.5f, 3.0f, 5);

                for (LivingEntity target : Targets.near(p, body, 2.2)) {
                    if (hit.add(target.getUniqueId())) {
                        Targets.hurt(p, target, 5.0);
                        Vector push = dir.clone().multiply(1.0);
                        push.setY(0.35);
                        target.setVelocity(push);
                    }
                }
            }
        }.runTaskTimer(plugin, 0L, 1L);
        return true;
    }

    // ---------- Sanctuaire : temple geant, anneaux de lames et entailles partout ----------
    @Override
    public void ultimate(Player p) {
        Location c = p.getLocation().clone();
        World w = c.getWorld();
        w.playSound(c, Sound.ENTITY_WITHER_SPAWN, 1.2f, 0.7f);
        Shapes.shockwave(plugin, c.clone().add(0, 1, 0), 11.0, 16, BLACK, 0.6f, 12);

        List<BlockDisplay> parts = new ArrayList<>();
        float[][] corners = {{4.5f, 4.5f}, {-4.5f, 4.5f}, {4.5f, -4.5f}, {-4.5f, -4.5f}};
        for (float[] k : corners) {
            BlockDisplay d = Fx.block(c.clone().add(k[0], 3.0, k[1]), BLACK, new Vector3f(0.05f), new Quaternionf());
            Fx.animate(plugin, d, new Vector3f(1.0f, 6.0f, 1.0f), new Quaternionf(), 14);
            parts.add(d);
        }
        BlockDisplay roof = Fx.block(c.clone().add(0, 6.3, 0), CRIMSON, new Vector3f(0.05f), new Quaternionf());
        Fx.animate(plugin, roof, new Vector3f(13f, 0.6f, 13f), new Quaternionf(), 14);
        parts.add(roof);
        BlockDisplay roofTop = Fx.block(c.clone().add(0, 7.1, 0), CRIMSON, new Vector3f(0.05f), new Quaternionf());
        Fx.animate(plugin, roofTop, new Vector3f(8f, 0.5f, 8f), new Quaternionf(), 14);
        parts.add(roofTop);

        Ring floor = new Ring(c, WHITE, new Vector3f(0.3f), 24);
        Ring blades = new Ring(c, WHITE, new Vector3f(0.08f, 1.4f, 0.08f), 16);

        new BukkitRunnable() {
            int t = 0;

            @Override
            public void run() {
                t++;
                if (t > 120 || !p.isOnline()) {
                    for (BlockDisplay d : parts) {
                        Fx.remove(d);
                    }
                    floor.remove();
                    blades.remove();
                    Shapes.shockwave(plugin, c.clone().add(0, 1, 0), 11.0, 16, WHITE, 0.5f, 10);
                    w.playSound(c, Sound.BLOCK_BEACON_DEACTIVATE, 1f, 0.6f);
                    cancel();
                    return;
                }
                floor.update(c.clone().add(0, 0.3, 0), 9.5, t * 0.05, new Vector(1, 0, 0), new Vector(0, 0, 1));
                blades.update(c.clone().add(0, 2.5, 0), 7.0, -t * 0.12, new Vector(1, 0, 0), new Vector(0, 0, 1));
                if (t % 10 == 1) {
                    Fx.sphere(c, 10, 80, Particle.DUST, DARK_RED);
                }
                ThreadLocalRandom r = ThreadLocalRandom.current();
                if (t % 3 == 0) {
                    double ang = r.nextDouble(Math.PI * 2);
                    double rad = Math.sqrt(r.nextDouble()) * 9.0;
                    Location s = c.clone().add(Math.cos(ang) * rad, r.nextDouble(0.5, 3.5), Math.sin(ang) * rad);
                    Vector dir = new Vector(r.nextDouble(-1, 1), r.nextDouble(-0.6, 0.6), r.nextDouble(-1, 1));
                    if (dir.lengthSquared() < 0.01) {
                        dir = new Vector(1, 0, 0);
                    }
                    dir.normalize();
                    s.setDirection(dir);
                    Shapes.cross(plugin, s, WHITE, 5.0f, 2.6f, 4);
                    Fx.p(s, Particle.SWEEP_ATTACK, 1, 0.0, null);
                }
                if (t % 8 == 0) {
                    for (LivingEntity target : Targets.near(p, c, 10)) {
                        Targets.hurt(p, target, 3.5);
                        Fx.p(target.getBoundingBox().getCenter().toLocation(w), Particle.CRIT, 12, 0.4, null);
                    }
                }
            }
        }.runTaskTimer(plugin, 0L, 1L);
    }

    // ---------- Passif : soin a chaque kill ----------
    @Override
    public void onKill(Player killer) {
        AttributeInstance max = killer.getAttribute(Attribute.MAX_HEALTH);
        double maxHealth = max != null ? max.getValue() : 20.0;
        killer.setHealth(Math.min(maxHealth, killer.getHealth() + 6.0));
    }
}
