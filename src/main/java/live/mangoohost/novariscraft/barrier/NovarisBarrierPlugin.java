package live.mangoohost.novariscraft.barrier;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

public final class NovarisBarrierPlugin extends JavaPlugin {

    private BukkitTask barrierTask;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        startBarrierTask();
    }

    @Override
    public void onDisable() {
        if (barrierTask != null) {
            barrierTask.cancel();
            barrierTask = null;
        }
    }

    private void startBarrierTask() {
        if (barrierTask != null) {
            barrierTask.cancel();
        }

        FileConfiguration cfg = getConfig();
        long interval = Math.max(1L, cfg.getLong("particles.interval-ticks", 4L));

        barrierTask = Bukkit.getScheduler().runTaskTimer(this, () -> {
            FileConfiguration current = getConfig();
            String worldName = current.getString("world", "practice");
            World world = Bukkit.getWorld(worldName);
            if (world == null || world.getPlayers().isEmpty()) {
                return;
            }

            double minX = current.getDouble("barrier.min-x");
            double maxX = current.getDouble("barrier.max-x");
            double minY = current.getDouble("barrier.min-y");
            double maxY = current.getDouble("barrier.max-y");
            double minZ = current.getDouble("barrier.min-z");
            double maxZ = current.getDouble("barrier.max-z");

            double viewDistanceSq = Math.pow(current.getDouble("particles.view-distance", 28.0), 2);
            double stepY = Math.max(0.25, current.getDouble("particles.step-y", 0.75));
            double stepZ = Math.max(0.25, current.getDouble("particles.step-z", 0.75));

            int r = clampColor(current.getInt("particles.red", 0));
            int g = clampColor(current.getInt("particles.green", 170));
            int b = clampColor(current.getInt("particles.blue", 255));
            float size = (float) current.getDouble("particles.size", 1.4);
            Particle.DustOptions dust = new Particle.DustOptions(Color.fromRGB(r, g, b), size);

            double centerX = (minX + maxX) / 2.0;
            double centerY = (minY + maxY) / 2.0;
            double centerZ = (minZ + maxZ) / 2.0;
            Location centerLoc = new Location(world, centerX, centerY, centerZ);

            boolean hasNearbyPlayer = false;
            for (Player player : world.getPlayers()) {
                if (player.getLocation().distanceSquared(centerLoc) <= viewDistanceSq) {
                    hasNearbyPlayer = true;
                    break;
                }
            }

            if (hasNearbyPlayer) {
                for (double y = minY; y <= maxY; y += stepY) {
                    for (double z = minZ; z <= maxZ; z += stepZ) {
                        world.spawnParticle(Particle.DUST, minX, y, z, 1, 0, 0, 0, 0, dust, true);
                    }
                }
            }

            String bypassPerm = current.getString("bypass-permission", "");
            String rawMsg = current.getString("message", "&cBu alana geçemezsin!");
            String coloredMsg = ChatColor.translateAlternateColorCodes('&', rawMsg);

            double pushX = current.getDouble("pushback.x");
            double pushY = current.getDouble("pushback.y");
            double pushZ = current.getDouble("pushback.z");

            for (Player player : world.getPlayers()) {
                if (bypassPerm != null && !bypassPerm.isEmpty() && player.hasPermission(bypassPerm)) {
                    continue;
                }
                Location loc = player.getLocation();
                boolean insideX = loc.getX() >= Math.min(minX, maxX) && loc.getX() <= Math.max(minX, maxX);
                boolean insideY = loc.getY() >= Math.min(minY, maxY) - 1.0 && loc.getY() <= Math.max(minY, maxY) + 1.0;
                boolean insideZ = loc.getZ() >= Math.min(minZ, maxZ) && loc.getZ() <= Math.max(minZ, maxZ);

                if (insideX && insideY && insideZ) {
                    Location safe = new Location(world, pushX, pushY, pushZ, loc.getYaw(), loc.getPitch());
                    player.teleport(safe);
                    player.sendMessage(coloredMsg);
                }
            }
        }, 20L, interval);
    }

    private int clampColor(int value) {
        return Math.max(0, Math.min(255, value));
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!command.getName().equalsIgnoreCase("novarisbarrier")) {
            return false;
        }
        reloadConfig();
        startBarrierTask();
        sender.sendMessage(ChatColor.AQUA + "NovarisBarrier config yeniden yüklendi.");
        return true;
    }
}
