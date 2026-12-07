package com.kiro.hardcore.listener;

import com.kiro.hardcore.manager.RankManager;
import com.kiro.hardcore.model.Rank;
import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

public final class ChatAndRankListener implements Listener {

    private final RankManager rankManager;

    public ChatAndRankListener(RankManager rankManager) {
        this.rankManager = rankManager;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onAsyncChat(AsyncChatEvent event) {
        Rank rank = rankManager.getRank(event.getPlayer().getUniqueId());
        event.renderer((source, sourceDisplayName, message, viewer) ->
                Component.empty()
                        .append(rank.toComponent())
                        .append(Component.space())
                        .append(Component.text(source.getName(), NamedTextColor.WHITE))
                        .append(Component.text(": ", NamedTextColor.GRAY))
                        .append(message.colorIfAbsent(NamedTextColor.WHITE))
        );
    }
}
