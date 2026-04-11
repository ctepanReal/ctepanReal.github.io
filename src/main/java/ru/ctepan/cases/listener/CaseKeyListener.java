package ru.ctepan.cases.listener;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import ru.ctepan.cases.FunTimeCasesPlugin;

public class CaseKeyListener implements Listener {

    private final FunTimeCasesPlugin plugin;

    public CaseKeyListener(FunTimeCasesPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        Action action = event.getAction();
        if (action != Action.RIGHT_CLICK_BLOCK && action != Action.RIGHT_CLICK_AIR) {
            return;
        }

        ItemStack item = event.getItem();
        if (!plugin.isCaseKey(item)) {
            return;
        }

        if (event.getClickedBlock() != null && event.getClickedBlock().getType() != Material.ENDER_CHEST) {
            return;
        }

        Player player = event.getPlayer();
        event.setCancelled(true);
        player.performCommand("case open");
    }
}
