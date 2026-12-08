package com.example.gromsekira;

import org.bukkit.*;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

import java.util.List;
import java.util.Random;

public class GromSekiraPlugin extends JavaPlugin implements Listener {

    private final NamespacedKey KEY_GROM = new NamespacedKey(this, "grom_sekira");
    private final Random random = new Random();

    @Override
    public void onEnable() {
        Bukkit.getPluginManager().registerEvents(this, this);
        getLogger().info("GromSekira включён!");
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) return true;
        if (!player.hasPermission("gromsekira.give")) return true;

        player.getInventory().addItem(createGromSekira());
        player.sendMessage("§bГром-секира получена!");
        return true;
    }

    private ItemStack createGromSekira() {
        ItemStack item = new ItemStack(Material.NETHERITE_AXE);
        ItemMeta meta = item.getItemMeta();

        meta.setDisplayName("§b§lГром-секира");
        meta.setLore(List.of(
                "§7ПКМ: притягивает цель (5 блоков)",
                "§7ЛКМ: 30% шанс удара молнией",
                "§8«Гром небесный в руках твоих»"
        ));

        // Простой CustomModelData для привязки ресурспака
        meta.setCustomModelData(1); 

        meta.getPersistentDataContainer().set(KEY_GROM, PersistentDataType.BYTE, (byte) 1);

        item.setItemMeta(meta);
        return item;
    }

    private boolean isGromSekira(ItemStack item) {
        if (item == null || item.getType() != Material.NETHERITE_AXE) return false;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return false;
        return meta.getPersistentDataContainer().has(KEY_GROM, PersistentDataType.BYTE);
    }

    @EventHandler
    public void onRightClick(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;

        Player player = event.getPlayer();
        ItemStack item = player.getInventory().getItemInMainHand();
        if (!isGromSekira(item)) return;

        event.setCancelled(true);

        LivingEntity target = findTargetInFront(player, 5.0);
        if (target == null) {
            player.sendMessage("§cЦель не найдена в радиусе 5 блоков!");
            return;
        }

        Vector pullDirection = player.getLocation().toVector()
                .subtract(target.getLocation().toVector())
                .normalize()
                .multiply(1.8);

        pullDirection.setY(0.35);
        target.setVelocity(pullDirection);

        player.getWorld().spawnParticle(Particle.END_ROD, target.getLocation(), 20, 0.3, 0.3, 0.3, 0.1);
        player.getWorld().playSound(player.getLocation(), Sound.ITEM_TRIDENT_RETURN, 1.0f, 1.2f);
        player.sendMessage("§bПритянуто: §f" + target.getName());
    }

    private LivingEntity findTargetInFront(Player player, double maxDistance) {
        Location eye = player.getEyeLocation();
        Vector direction = eye.getDirection();

        RayTraceResult result = player.getWorld().rayTraceEntities(
                eye,
                direction,
                maxDistance,
                0.5,
                entity -> entity != player && entity instanceof LivingEntity
        );

        if (result != null && result.getHitEntity() instanceof LivingEntity living) {
            return living;
        }
        return null;
    }

    @EventHandler
    public void onAttack(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player player)) return;
        if (!(event.getEntity() instanceof LivingEntity target)) return;

        ItemStack weapon = player.getInventory().getItemInMainHand();
        if (!isGromSekira(weapon)) return;

        if (random.nextDouble() < 0.30) {
            target.getWorld().strikeLightning(target.getLocation());
            player.sendMessage("§e⚡ Гром поразил " + target.getName() + "!");
        }
    }
}
