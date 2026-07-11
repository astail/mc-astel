package io.github.astail.astel;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.jetbrains.annotations.NotNull;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;

/**
 * {@code /astel} … サーバー内プラグインのコマンド一覧・使い方・説明を表示する。
 *
 * <ul>
 *   <li>{@code /astel} … astail 製プラグインの一覧</li>
 *   <li>{@code /astel all} … 読み込み済みの全プラグイン</li>
 *   <li>{@code /astel <プラグイン名>} … そのプラグインのコマンド詳細</li>
 *   <li>{@code /astel help} … このコマンド自体の使い方</li>
 * </ul>
 */
public final class AstelCommand implements TabExecutor {

    private static final List<String> META = List.of("all", "help");

    private final PluginCatalog catalog;

    public AstelCommand(@NotNull AstelPlugin plugin) {
        this.catalog = new PluginCatalog(plugin);
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {
        // astel.use の有無は plugin.yml の commands.astel.permission で Bukkit が事前チェック済み。
        List<Component> lines;
        if (args.length == 0) {
            lines = catalog.overview(sender, false);
        } else {
            switch (args[0].toLowerCase(Locale.ROOT)) {
                case "all" -> lines = catalog.overview(sender, true);
                case "help", "?" -> lines = catalog.help();
                default -> {
                    Optional<List<Component>> detail = catalog.detail(sender, args[0]);
                    if (detail.isEmpty()) {
                        sender.sendMessage(Component.text(
                                "プラグイン『" + args[0] + "』は見つかりませんでした。/astel で一覧を表示します。",
                                NamedTextColor.RED));
                        return true;
                    }
                    lines = detail.get();
                }
            }
        }
        lines.forEach(sender::sendMessage);
        return true;
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                      @NotNull String alias, @NotNull String[] args) {
        // 第1引数のみ候補を返す。既定のプレイヤー名補完を抑止するため、該当なしでも空リストを返す。
        if (args.length != 1) {
            return List.of();
        }
        String prefix = args[0].toLowerCase(Locale.ROOT);
        List<String> options = new ArrayList<>(META);
        options.addAll(catalog.pluginNames(true));
        return options.stream()
                .filter(s -> s.toLowerCase(Locale.ROOT).startsWith(prefix))
                .toList();
    }
}
