package ru.ctepan.cases;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import ru.ctepan.cases.command.CaseCommand;
import ru.ctepan.cases.listener.CaseKeyListener;
import ru.ctepan.cases.model.CaseReward;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class FunTimeCasesPlugin extends JavaPlugin {

    private final List<CaseReward> rewards = new ArrayList<>();
    private NamespacedKey caseKeyTag;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        reloadPluginConfig();

        CaseCommand caseCommand = new CaseCommand(this);
        getCommand("case").setExecutor(caseCommand);
        getCommand("case").setTabCompleter(caseCommand);
        Bukkit.getPluginManager().registerEvents(new CaseKeyListener(this), this);
        getLogger().info("FunTimeCases enabled");
    }

    public void reloadPluginConfig() {
        reloadConfig();
        caseKeyTag = new NamespacedKey(this, "case_key");
        rewards.clear();

        FileConfiguration config = getConfig();
        ConfigurationSection section = config.getConfigurationSection("rewards");
        if (section == null) {
            getLogger().warning("Config section 'rewards' not found.");
            return;
        }

        for (String id : section.getKeys(false)) {
            String path = "rewards." + id;
            String name = color(config.getString(path + ".name", "Награда"));
            double chance = config.getDouble(path + ".chance", 0.0D);
            List<String> commands = config.getStringList(path + ".commands");
            if (chance <= 0 || commands.isEmpty()) {
                getLogger().warning("Reward " + id + " has invalid chance or empty commands.");
                continue;
            }
            rewards.add(new CaseReward(name, chance, commands));
        }

        getLogger().info("Loaded rewards: " + rewards.size());
    }

    public ItemStack createCaseKey() {
        ItemStack key = new ItemStack(Material.TRIPWIRE_HOOK);
        ItemMeta meta = key.getItemMeta();
        if (meta == null) {
            return key;
        }

        meta.setDisplayName(color(getConfig().getString("key-item.name", "&6Кейс-ключ")));
        meta.setLore(colorList(getConfig().getStringList("key-item.lore")));
        meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
        meta.addEnchant(Enchantment.DURABILITY, 1, true);
        meta.getPersistentDataContainer().set(caseKeyTag, PersistentDataType.BYTE, (byte) 1);
        key.setItemMeta(meta);
        return key;
    }

    public boolean isCaseKey(ItemStack itemStack) {
        if (itemStack == null || itemStack.getType() != Material.TRIPWIRE_HOOK) {
            return false;
        }
        ItemMeta meta = itemStack.getItemMeta();
        return meta != null && meta.getPersistentDataContainer().has(caseKeyTag, PersistentDataType.BYTE);
    }

    public CaseReward rollReward() {
        double total = rewards.stream().mapToDouble(CaseReward::chance).sum();
        if (total <= 0) {
            return null;
        }

        double roll = Math.random() * total;
        double current = 0.0D;
        for (CaseReward reward : rewards) {
            current += reward.chance();
            if (roll <= current) {
                return reward;
            }
        }

        return rewards.get(rewards.size() - 1);
    }

    public String color(String text) {
        return ChatColor.translateAlternateColorCodes('&', text == null ? "" : text);
    }

    public List<String> colorList(List<String> lines) {
        List<String> result = new ArrayList<>(lines.size());
        for (String line : lines) {
            result.add(color(line));
        }
        return result;
    }

    public List<String> buildRewardPreview() {
        List<String> lore = new ArrayList<>();
        lore.add(color("&7Возможные награды:"));
        for (CaseReward reward : rewards) {
            lore.add(color("&f• " + reward.displayName() + " &7(" + String.format(Locale.US, "%.2f", reward.chance()) + "%)"));
        }
        return lore;
    }
}
