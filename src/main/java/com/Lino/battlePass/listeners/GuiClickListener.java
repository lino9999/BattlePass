package com.Lino.battlePass.listeners;

import com.Lino.battlePass.BattlePass;
import com.Lino.battlePass.events.BattlePassXPGainEvent;
import com.Lino.battlePass.gui.BaseHolder;
import com.Lino.battlePass.models.PlayerData;
import com.Lino.battlePass.utils.ExperienceProgression;
import com.Lino.battlePass.utils.DailyRewardCooldown;
import com.Lino.battlePass.utils.Pagination;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

import java.util.List;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class GuiClickListener implements Listener {

    private final BattlePass plugin;
    private final Set<UUID> dailyRewardClaims = new HashSet<>();

    public GuiClickListener(BattlePass plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onInventoryClick(InventoryClickEvent event) {
        if (!BaseHolder.isBattlePassInventory(event.getView().getTopInventory())) return;

        if (!(event.getWhoClicked() instanceof Player)) return;

        BaseHolder.MenuContext context = BaseHolder.contextOf(event.getView().getTopInventory());
        if (!isMainMenu(context)) return;
        Player player = (Player) event.getWhoClicked();

        event.setCancelled(true);

        if (event.getRawSlot() < 0 || event.getRawSlot() >= event.getView().getTopInventory().getSize()) return;

        ItemStack clicked = event.getCurrentItem();
        if (clicked == null || !clicked.hasItemMeta()) return;

        switch (context.type()) {
            case BATTLE_PASS -> handleBattlePassClick(player, clicked, event.getSlot(), context.page());
            case LEADERBOARD -> {
                if (clicked.getType() == Material.BARRIER && event.getSlot() == 49) {
                    int page = plugin.getGuiManager().getCurrentPages().getOrDefault(player.getEntityId(), 1);
                    plugin.getGuiManager().openBattlePassGUI(player, page);
                }
            }
            case MISSIONS -> handleMissionsClick(player, clicked, event.getSlot());
            case SHOP -> handleShopClick(player, clicked, event.getSlot());
            default -> { }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onInventoryDrag(InventoryDragEvent event) {
        if (!BaseHolder.isBattlePassInventory(event.getView().getTopInventory())) return;
        if (!(event.getWhoClicked() instanceof Player)) return;

        boolean mainMenu = isMainMenu(BaseHolder.contextOf(event.getView().getTopInventory()));
        int size = event.getView().getTopInventory().getSize();
        if (mainMenu && event.getRawSlots().stream().anyMatch(slot -> slot >= 0 && slot < size)) {
            event.setCancelled(true);
        }
    }

    private boolean isMainMenu(BaseHolder.MenuContext context) {
        return context != null && switch (context.type()) {
            case BATTLE_PASS, LEADERBOARD, MISSIONS, SHOP -> true;
            default -> false;
        };
    }

    private void handleMissionsClick(Player player, ItemStack clicked, int slot) {
        if (clicked.getType() == Material.BARRIER && slot == 49) {
            int page = plugin.getGuiManager().getCurrentPages().getOrDefault(player.getEntityId(), 1);
            plugin.getGuiManager().openBattlePassGUI(player, page);
        } else if (clicked.getType() == Material.TNT && slot == 45) {
            if (player.hasPermission("battlepass.admin")) {
                player.closeInventory();
                plugin.getMissionManager().forceResetMissions();
                player.sendMessage(plugin.getMessageManager().getPrefix() +
                        plugin.getMessageManager().getMessage("messages.mission.reset-complete"));

                plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
                    plugin.getGuiManager().openMissionsGUI(player);
                }, 20L);
            }
        } else if (clicked.getType() == Material.WRITABLE_BOOK && slot == 53) {
            if (player.hasPermission("battlepass.admin")) {
                plugin.getMissionEditorManager().openMissionEditor(player, 1);
            }
        }
    }

    private void handleBattlePassClick(Player player, ItemStack clicked, int slot, int currentPage) {

        // Reward materials are configurable and may also be used by action buttons.
        if ((slot >= 9 && slot <= 17) || (slot >= 27 && slot <= 35)) {
            if (clicked.getType() == plugin.getConfigManager().getGuiRewardAvailableMaterial()) {
                handleRewardClaim(player, slot, currentPage);
            }
            return;
        }

        if (clicked.getType() == Material.ARROW && clicked.hasItemMeta()) {
            var meta = clicked.getItemMeta();
            if (meta.getPersistentDataContainer().has(plugin.getEventManager().getNavigationKey(), PersistentDataType.STRING)) {
                String action = meta.getPersistentDataContainer().get(plugin.getEventManager().getNavigationKey(), PersistentDataType.STRING);

                // Calcolo dinamico delle pagine massime
                int maxPages = plugin.getRewardManager().getMaxPage();
                if (maxPages < 1) maxPages = 1;

                if ("previous".equals(action) && currentPage > 1) {
                    plugin.getGuiManager().openBattlePassGUI(player, currentPage - 1);
                } else if ("next".equals(action) && currentPage < maxPages) {
                    plugin.getGuiManager().openBattlePassGUI(player, currentPage + 1);
                }
                return;
            }
        }

        switch (clicked.getType()) {
            case BOOK:
                if (slot == 49) plugin.getGuiManager().openMissionsGUI(player);
                break;

            case GOLDEN_HELMET:
                if (slot == 48) plugin.getGuiManager().openLeaderboardGUI(player);
                break;

            case GOLD_INGOT:
                if (slot == 47 && plugin.getConfigManager().isShopEnabled()) plugin.getGuiManager().openShopGUI(player);
                break;

            case SUNFLOWER:
                if (slot == 50) handleDailyRewardClaim(player, currentPage);
                break;

            case COMMAND_BLOCK:
                if (player.hasPermission("battlepass.admin") && slot == 46) {
                    new com.Lino.battlePass.gui.RewardsEditorGui(plugin, player).open();
                }
                break;

            default:
                break;
        }
    }

    private void handleShopClick(Player player, ItemStack clicked, int slot) {
        if (clicked.getType() == Material.BARRIER && slot == 49) {
            int page = plugin.getGuiManager().getCurrentPages().getOrDefault(player.getEntityId(), 1);
            plugin.getGuiManager().openBattlePassGUI(player, page);
            return;
        }

        if (slot == 4) return;

        plugin.getShopManager().purchaseItem(player, slot);
    }

    private void handleRewardClaim(Player player, int slot, int currentPage) {
        PlayerData data = plugin.getPlayerDataManager().getPlayerData(player.getUniqueId());
        if (data == null) {
            player.sendMessage(plugin.getMessageManager().getPrefix() +
                    plugin.getMessageManager().getMessage("messages.data-loading"));
            return;
        }

        if (slot >= 9 && slot <= 17) {
            int index = slot - 9;
            int level = Pagination.levelAt(currentPage, 9, index);
            if (level == 0) return;

            if (!data.hasPremium) {
                player.sendMessage(plugin.getMessageManager().getPrefix() +
                        plugin.getMessageManager().getMessage("messages.premium.required"));
                player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
                return;
            }

            List<com.Lino.battlePass.models.Reward> levelRewards =
                    plugin.getRewardManager().getPremiumRewardsByLevel().get(level);
            if (levelRewards != null && !levelRewards.isEmpty()) {
                if (data.level >= level && !data.claimedPremiumRewards.contains(level)) {
                    plugin.getRewardManager().claimRewards(player, data, levelRewards, level, true);
                    plugin.getGuiManager().openBattlePassGUI(player, currentPage);
                } else {
                    player.sendMessage(plugin.getMessageManager().getPrefix() +
                            plugin.getMessageManager().getMessage("messages.rewards.cannot-claim"));
                }
            }

        } else if (slot >= 27 && slot <= 35) {
            int index = slot - 27;
            int level = Pagination.levelAt(currentPage, 9, index);
            if (level == 0) return;

            List<com.Lino.battlePass.models.Reward> levelRewards =
                    plugin.getRewardManager().getFreeRewardsByLevel().get(level);
            if (levelRewards != null && !levelRewards.isEmpty()) {
                if (data.level >= level && !data.claimedFreeRewards.contains(level)) {
                    plugin.getRewardManager().claimRewards(player, data, levelRewards, level, false);
                    plugin.getGuiManager().openBattlePassGUI(player, currentPage);
                } else {
                    player.sendMessage(plugin.getMessageManager().getPrefix() +
                            plugin.getMessageManager().getMessage("messages.rewards.cannot-claim"));
                }
            }
        }
    }

    private void handleDailyRewardClaim(Player player, int currentPage) {
        UUID uuid = player.getUniqueId();
        if (plugin.isStopping() || !player.isOnline() || !dailyRewardClaims.add(uuid)) return;
        try {
            PlayerData data = plugin.getPlayerDataManager().getPlayerData(uuid);
            if (data == null) {
                player.sendMessage(plugin.getMessageManager().getPrefix() +
                        plugin.getMessageManager().getMessage("messages.data-loading"));
                return;
            }
            long now = System.currentTimeMillis();

            if (DailyRewardCooldown.isAvailable(data.lastDailyReward, now)) {
                int xpReward = plugin.getConfigManager().getDailyRewardXP();
                long revision = data.getProgressRevision();

                BattlePassXPGainEvent xpGainEvent = new BattlePassXPGainEvent(player, BattlePassXPGainEvent.XPSource.DAILY_REWARD, xpReward);
                Bukkit.getPluginManager().callEvent(xpGainEvent);
                if (plugin.isStopping() || !player.isOnline() || plugin.getPlayerDataManager().getPlayerData(uuid) != data
                        || data.getProgressRevision() != revision
                        || !DailyRewardCooldown.isAvailable(data.lastDailyReward, now)) return;
                xpReward = xpGainEvent.isCancelled() ? 0 : Math.max(0, xpGainEvent.getAmount());

                try {
                    data.lastDailyReward = now;

                    var configManager = plugin.getConfigManager();
                    int xpPerLevel = configManager.getXpPerLevel();
                    double xpMultiplier = configManager.getXpMultiplier();
                    int maxXpPerLevel = configManager.getMaxXpPerLevel();
                    int maxLevel = plugin.getRewardManager().getMaxLevel();

                    ExperienceProgression.addWithLimitedFeedback(data, xpReward, xpPerLevel, xpMultiplier, maxXpPerLevel, maxLevel, () -> {
                        player.sendMessage(plugin.getMessageManager().getPrefix() +
                                plugin.getMessageManager().getMessage("messages.level-up",
                                        "%level%", String.valueOf(data.level)));
                        player.playSound(player.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 1.0f);

                        int available = plugin.getRewardManager().countAvailableRewards(data);
                        if (available > 0) {
                            player.sendMessage(plugin.getMessageManager().getPrefix() +
                                    plugin.getMessageManager().getMessage("messages.new-rewards"));
                        }
                    });
                } finally {
                    plugin.getPlayerDataManager().markForSave(uuid);
                }

                player.sendMessage(plugin.getMessageManager().getPrefix() +
                        plugin.getMessageManager().getMessage("messages.daily-reward.claimed",
                                "%amount%", String.valueOf(xpReward)));
                player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.0f);

                plugin.getGuiManager().openBattlePassGUI(player, currentPage);
            } else {
                player.sendMessage(plugin.getMessageManager().getPrefix() +
                        plugin.getMessageManager().getMessage("messages.daily-reward.already-claimed"));
                player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
            }
        } finally {
            dailyRewardClaims.remove(uuid);
        }
    }
}
