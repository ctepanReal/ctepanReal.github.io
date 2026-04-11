package ru.ctepan.cases.command;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import ru.ctepan.cases.FunTimeCasesPlugin;
import ru.ctepan.cases.model.CaseReward;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class CaseCommand implements CommandExecutor, TabCompleter {

    private final FunTimeCasesPlugin plugin;

    public CaseCommand(FunTimeCasesPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender,
                             @NotNull Command command,
                             @NotNull String label,
                             @NotNull String[] args) {

        if (args.length == 0) {
            sender.sendMessage(color("&e/case give <ник> [кол-во] &7— выдать ключ"));
            sender.sendMessage(color("&e/case open &7— открыть кейс"));
            sender.sendMessage(color("&e/case preview &7— список наград"));
            sender.sendMessage(color("&e/case reload &7— перезагрузить конфиг"));
            return true;
        }

        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "give" -> handleGive(sender, args);
            case "open" -> handleOpen(sender);
            case "preview" -> handlePreview(sender);
            case "reload" -> handleReload(sender);
            default -> sender.sendMessage(color("&cНеизвестная подкоманда."));
        }
        return true;
    }

    private void handleGive(CommandSender sender, String[] args) {
        if (!sender.hasPermission("funtimecases.admin")) {
            sender.sendMessage(color("&cНедостаточно прав."));
            return;
        }

        if (args.length < 2) {
            sender.sendMessage(color("&cИспользование: /case give <ник> [кол-во]"));
            return;
        }

        Player target = Bukkit.getPlayerExact(args[1]);
        if (target == null) {
            sender.sendMessage(color("&cИгрок не найден."));
            return;
        }

        int amount = 1;
        if (args.length >= 3) {
            try {
                amount = Math.max(1, Integer.parseInt(args[2]));
            } catch (NumberFormatException ex) {
                sender.sendMessage(color("&cКоличество должно быть числом."));
                return;
            }
        }

        ItemStack key = plugin.createCaseKey();
        key.setAmount(Math.min(64, amount));
        target.getInventory().addItem(key);
        sender.sendMessage(color("&aВыдано " + key.getAmount() + " ключ(ей) игроку &e" + target.getName()));
        target.sendMessage(color("&6Вам выдали ключ от кейса!"));
    }

    private void handleOpen(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(color("&cТолько для игроков."));
            return;
        }

        ItemStack handItem = player.getInventory().getItemInMainHand();
        if (!plugin.isCaseKey(handItem)) {
            player.sendMessage(color("&cВозьмите ключ в основную руку."));
            return;
        }

        CaseReward reward = plugin.rollReward();
        if (reward == null) {
            player.sendMessage(color("&cНаграды не настроены."));
            return;
        }

        int newAmount = handItem.getAmount() - 1;
        if (newAmount <= 0) {
            player.getInventory().setItemInMainHand(null);
        } else {
            handItem.setAmount(newAmount);
        }

        for (String raw : reward.commands()) {
            String command = raw.replace("{player}", player.getName());
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command);
        }

        String message = plugin.color(plugin.getConfig().getString("messages.win", "&6{player} &fвыбил: &e{reward}"))
                .replace("{player}", player.getName())
                .replace("{reward}", reward.displayName());

        Bukkit.broadcastMessage(message);
    }

    private void handlePreview(CommandSender sender) {
        sender.sendMessage(color("&6========== Кейсы =========="));
        for (String line : plugin.buildRewardPreview()) {
            sender.sendMessage(line);
        }
        sender.sendMessage(color("&6==========================="));
    }

    private void handleReload(CommandSender sender) {
        if (!sender.hasPermission("funtimecases.admin")) {
            sender.sendMessage(color("&cНедостаточно прав."));
            return;
        }

        plugin.reloadPluginConfig();
        sender.sendMessage(color("&aКонфиг кейсов перезагружен."));
    }

    private String color(String text) {
        return ChatColor.translateAlternateColorCodes('&', text);
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender,
                                                 @NotNull Command command,
                                                 @NotNull String alias,
                                                 @NotNull String[] args) {
        if (args.length == 1) {
            List<String> subs = new ArrayList<>();
            Collections.addAll(subs, "give", "open", "preview", "reload");
            return filter(subs, args[0]);
        }

        if (args.length == 2 && args[0].equalsIgnoreCase("give")) {
            List<String> names = new ArrayList<>();
            for (Player player : Bukkit.getOnlinePlayers()) {
                names.add(player.getName());
            }
            return filter(names, args[1]);
        }

        return Collections.emptyList();
    }

    private List<String> filter(List<String> values, String input) {
        String lower = input.toLowerCase(Locale.ROOT);
        List<String> filtered = new ArrayList<>();
        for (String value : values) {
            if (value.toLowerCase(Locale.ROOT).startsWith(lower)) {
                filtered.add(value);
            }
        }
        return filtered;
    }
}
