package com.veilcoremodels.resourcepack.server;

import com.veilcoremodels.VeilCoreModelsPlugin;
import com.veilcoremodels.resourcepack.ResourcePackZipper;
import net.kyori.adventure.resource.ResourcePackInfo;
import net.kyori.adventure.resource.ResourcePackRequest;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerResourcePackStatusEvent;

import java.net.URI;

public class ResourcePackEnforcer implements Listener {

    private final VeilCoreModelsPlugin plugin;

    public ResourcePackEnforcer(VeilCoreModelsPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            sendPack(event.getPlayer());
        }, 20L);
    }

    @EventHandler
    public void onResourcePackStatus(PlayerResourcePackStatusEvent event) {
        plugin.getLogger().info("Resource pack status for " + event.getPlayer().getName() + ": " + event.getStatus());
        if (event.getStatus() == PlayerResourcePackStatusEvent.Status.DECLINED
            || event.getStatus() == PlayerResourcePackStatusEvent.Status.FAILED_DOWNLOAD) {
            if (plugin.getVeilConfig().isRequirePack()) {
                event.getPlayer().kick(Component.text("You must accept the resource pack to play on this server."));
            }
        }
    }

    public void sendPack(Player player) {
        byte[] hash = plugin.getPackGenerator().getPackHash();
        if (hash == null) {
            plugin.getLogger().warning("Cannot send pack to " + player.getName() + " - pack hash is null");
            return;
        }

        String url = plugin.getVeilConfig().getExternalAddress() + "/veilcore/pack.zip";
        String hashStr = ResourcePackZipper.bytesToHex(hash);
        Component prompt = LegacyComponentSerializer.legacyAmpersand()
            .deserialize(plugin.getVeilConfig().getPackPrompt());

        try {
            ResourcePackInfo packInfo = ResourcePackInfo.resourcePackInfo()
                .uri(URI.create(url))
                .hash(hashStr)
                .build();

            ResourcePackRequest request = ResourcePackRequest.resourcePackRequest()
                .packs(packInfo)
                .required(plugin.getVeilConfig().isRequirePack())
                .prompt(prompt)
                .build();

            player.sendResourcePacks(request);
            plugin.getLogger().info("Sent resource pack to " + player.getName() + " (URL: " + url + ")");
        } catch (Exception e) {
            plugin.getLogger().warning("Failed to send resource pack to " + player.getName() + ": " + e.getMessage());
            e.printStackTrace();
        }
    }

    public void resendToAll() {
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            sendPack(player);
        }
    }
}
