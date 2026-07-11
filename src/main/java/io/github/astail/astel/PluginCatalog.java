package io.github.astail.astel;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

import org.bukkit.command.CommandSender;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginDescriptionFile;
import org.jetbrains.annotations.NotNull;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;

/**
 * サーバーに読み込まれているプラグインを列挙し、その plugin.yml に書かれた
 * コマンド定義（使い方・説明・別名・権限）を Adventure {@link Component} に整形する。
 *
 * <p>mc-astel 固有のロジックは持たず、あくまで「他プラグインの案内板」として動く。
 * 表示はクリック（入力欄に呼び出し）・ホバー（説明表示）に対応する。
 */
final class PluginCatalog {

    /** astail 製プラグインの目印（main クラスのパッケージ接頭辞）。 */
    private static final String FAMILY_PREFIX = "io.github.astail";

    private final AstelPlugin self;

    PluginCatalog(@NotNull AstelPlugin self) {
        this.self = self;
    }

    // ------------------------------------------------------------------
    // 一覧ビュー（/astel, /astel all）
    // ------------------------------------------------------------------

    /**
     * プラグイン一覧を返す。{@code includeAll=false} なら astail 製のみ、
     * {@code true} ならサーバー内の全プラグイン（mc-astel 自身を除く）。
     */
    List<Component> overview(@NotNull CommandSender viewer, boolean includeAll) {
        List<Component> out = new ArrayList<>();
        out.add(header(includeAll ? "Astel — サーバー内の全プラグイン" : "Astel — astail 製プラグイン"));

        List<Plugin> plugins = listPlugins(includeAll);
        if (plugins.isEmpty()) {
            out.add(Component.text(includeAll
                            ? "mc-astel 以外のプラグインは見つかりませんでした。"
                            : "astail 製プラグインが見つかりませんでした。",
                    NamedTextColor.GRAY));
            if (!includeAll) {
                out.add(hint("全プラグインを表示 ▶ /astel all", "/astel all"));
            }
            return out;
        }

        out.add(Component.text((includeAll ? "読み込み済みプラグイン " : "astail 製プラグイン ")
                + plugins.size() + " 個（名前をクリックで詳細）:", NamedTextColor.WHITE));
        for (Plugin p : plugins) {
            out.add(pluginLine(p));
            out.add(commandsInline(p, viewer));
        }

        out.add(Component.empty());
        out.add(hint("詳しい使い方 ▶ /astel <プラグイン名>", "/astel "));
        if (!includeAll) {
            out.add(hint("他社製プラグインも含めて表示 ▶ /astel all", "/astel all"));
        }
        return out;
    }

    /** 「● 名前 vX.Y」の行。クリックで詳細、ホバーで説明。 */
    private Component pluginLine(Plugin p) {
        PluginDescriptionFile d = p.getDescription();
        Component name = Component.text(p.getName(), NamedTextColor.AQUA).decorate(TextDecoration.BOLD);
        Component version = Component.text(" v" + d.getVersion() + (p.isEnabled() ? "" : " (無効)"),
                p.isEnabled() ? NamedTextColor.GRAY : NamedTextColor.RED);

        String desc = d.getDescription();
        Component hover = Component.text("クリックで詳細 ▶ /astel " + p.getName(), NamedTextColor.YELLOW)
                .append(Component.newline())
                .append(desc == null || desc.isBlank()
                        ? Component.text("（説明なし）", NamedTextColor.GRAY)
                        : Component.text(desc, NamedTextColor.WHITE));

        return Component.text("● ", NamedTextColor.GOLD)
                .append(name)
                .append(version)
                .clickEvent(ClickEvent.runCommand("/astel " + p.getName()))
                .hoverEvent(HoverEvent.showText(hover));
    }

    /** 「    コマンド: /a /b」のインライン行。各コマンドはクリックで入力・ホバーで説明。 */
    private Component commandsInline(Plugin p, CommandSender viewer) {
        List<CommandInfo> cmds = commandsOf(p);
        if (cmds.isEmpty()) {
            return Component.text("    （実行コマンドなし）", NamedTextColor.DARK_GRAY);
        }
        Component line = Component.text("    コマンド: ", NamedTextColor.GRAY);
        boolean first = true;
        for (CommandInfo ci : cmds) {
            if (!first) {
                line = line.append(Component.text("  ", NamedTextColor.GRAY));
            }
            line = line.append(commandChip(ci, viewer));
            first = false;
        }
        return line;
    }

    /** 「/name」のクリック可能チップ（ホバーで使い方・説明・権限）。 */
    private Component commandChip(CommandInfo ci, CommandSender viewer) {
        return Component.text("/" + ci.name(), NamedTextColor.YELLOW)
                .clickEvent(ClickEvent.suggestCommand("/" + ci.name() + " "))
                .hoverEvent(HoverEvent.showText(commandHover(ci, viewer)));
    }

    private Component commandHover(CommandInfo ci, CommandSender viewer) {
        Component hover = Component.text(ci.usageOrDefault(), NamedTextColor.YELLOW);
        if (ci.description() != null && !ci.description().isBlank()) {
            hover = hover.append(Component.newline())
                    .append(Component.text(ci.description(), NamedTextColor.WHITE));
        }
        if (!ci.aliases().isEmpty()) {
            hover = hover.append(Component.newline())
                    .append(Component.text("別名: " + String.join(", ", ci.aliases()), NamedTextColor.GRAY));
        }
        return hover.append(Component.newline()).append(permissionStatus(ci, viewer));
    }

    // ------------------------------------------------------------------
    // 詳細ビュー（/astel <プラグイン名>）
    // ------------------------------------------------------------------

    /** 指定名（プラグイン名／コマンド名／別名）のプラグイン詳細。見つからなければ empty。 */
    Optional<List<Component>> detail(@NotNull CommandSender viewer, @NotNull String query) {
        Optional<Plugin> found = resolve(query);
        if (found.isEmpty()) {
            return Optional.empty();
        }
        Plugin p = found.get();
        PluginDescriptionFile d = p.getDescription();

        List<Component> out = new ArrayList<>();
        out.add(header(p.getName() + " v" + d.getVersion()));

        String desc = d.getDescription();
        out.add(desc == null || desc.isBlank()
                ? Component.text("（説明なし）", NamedTextColor.GRAY)
                : Component.text(desc, NamedTextColor.WHITE));

        String authors = d.getAuthors().isEmpty() ? "不明" : String.join(", ", d.getAuthors());
        out.add(Component.text("作者: " + authors + " ／ 状態: " + (p.isEnabled() ? "有効" : "無効"),
                NamedTextColor.GRAY));
        out.add(Component.empty());

        List<CommandInfo> cmds = commandsOf(p);
        if (cmds.isEmpty()) {
            out.add(Component.text("このプラグインは plugin.yml にコマンドを定義していません。", NamedTextColor.GRAY));
            return Optional.of(out);
        }

        out.add(Component.text("コマンド (" + cmds.size() + ") — 使い方をクリックで入力欄へ:", NamedTextColor.WHITE));
        for (CommandInfo ci : cmds) {
            out.add(Component.text(" ▸ ", NamedTextColor.GOLD)
                    .append(Component.text(ci.usageOrDefault(), NamedTextColor.YELLOW))
                    .clickEvent(ClickEvent.suggestCommand("/" + ci.name() + " ")));
            if (ci.description() != null && !ci.description().isBlank()) {
                out.add(Component.text("     " + ci.description(), NamedTextColor.WHITE));
            }
            if (!ci.aliases().isEmpty()) {
                out.add(Component.text("     別名: " + String.join(", ", ci.aliases()), NamedTextColor.GRAY));
            }
            out.add(Component.text("     ", NamedTextColor.GRAY).append(permissionStatus(ci, viewer)));
        }
        return Optional.of(out);
    }

    // ------------------------------------------------------------------
    // ヘルプ（/astel help）
    // ------------------------------------------------------------------

    List<Component> help() {
        List<Component> out = new ArrayList<>();
        out.add(header("Astel の使い方"));
        out.add(helpRow("/astel", "astail 製プラグインの一覧を表示", "/astel"));
        out.add(helpRow("/astel all", "サーバー内の全プラグインを表示", "/astel all"));
        out.add(helpRow("/astel <プラグイン名>", "そのプラグインのコマンド詳細を表示", "/astel "));
        out.add(helpRow("/astel help", "このヘルプを表示", "/astel help"));
        out.add(Component.empty());
        out.add(Component.text("黄色の表示はクリックで入力欄に呼び出せます（ホバーで説明）。", NamedTextColor.GRAY));
        return out;
    }

    private Component helpRow(String usage, String desc, String suggest) {
        return Component.text(" ▸ ", NamedTextColor.GOLD)
                .append(Component.text(usage, NamedTextColor.YELLOW)
                        .clickEvent(ClickEvent.suggestCommand(suggest)))
                .append(Component.text("  " + desc, NamedTextColor.GRAY));
    }

    /** タブ補完用のプラグイン名一覧。 */
    List<String> pluginNames(boolean includeAll) {
        return listPlugins(includeAll).stream().map(Plugin::getName).toList();
    }

    // ------------------------------------------------------------------
    // 内部ヘルパー
    // ------------------------------------------------------------------

    private List<Plugin> listPlugins(boolean includeAll) {
        return Arrays.stream(self.getServer().getPluginManager().getPlugins())
                .filter(p -> p != self)
                .filter(p -> includeAll || isFamily(p))
                .sorted(Comparator.comparing(p -> p.getName().toLowerCase(Locale.ROOT)))
                .toList();
    }

    private boolean isFamily(Plugin p) {
        String main = p.getDescription().getMain();
        return main != null && main.startsWith(FAMILY_PREFIX);
    }

    /** プラグイン名 → 見つからなければコマンド名／別名でも探す。自身も対象に含む。 */
    private Optional<Plugin> resolve(String query) {
        Plugin[] plugins = self.getServer().getPluginManager().getPlugins();
        for (Plugin p : plugins) {
            if (p.getName().equalsIgnoreCase(query)) {
                return Optional.of(p);
            }
        }
        String q = query.toLowerCase(Locale.ROOT);
        for (Plugin p : plugins) {
            for (CommandInfo ci : commandsOf(p)) {
                if (ci.name().equalsIgnoreCase(q)
                        || ci.aliases().stream().anyMatch(a -> a.equalsIgnoreCase(q))) {
                    return Optional.of(p);
                }
            }
        }
        return Optional.empty();
    }

    /** plugin.yml の commands セクションを {@link CommandInfo} のリストへ整形（名前順）。 */
    private List<CommandInfo> commandsOf(Plugin p) {
        Map<String, Map<String, Object>> raw = p.getDescription().getCommands();
        List<CommandInfo> list = new ArrayList<>();
        for (Map.Entry<String, Map<String, Object>> e : raw.entrySet()) {
            Map<String, Object> m = e.getValue();
            list.add(new CommandInfo(
                    e.getKey(),
                    asString(m.get("description")),
                    asString(m.get("usage")),
                    asStringList(m.get("aliases")),
                    asString(m.get("permission"))));
        }
        list.sort(Comparator.comparing(CommandInfo::name));
        return list;
    }

    private Component permissionStatus(CommandInfo ci, CommandSender viewer) {
        if (ci.permission() == null || ci.permission().isBlank()) {
            return Component.text("権限: 不要（誰でも実行可）", NamedTextColor.GREEN);
        }
        boolean ok = viewer.hasPermission(ci.permission());
        return Component.text("権限: " + ci.permission() + " ", NamedTextColor.GRAY)
                .append(ok
                        ? Component.text("[あなた: 実行可 ✔]", NamedTextColor.GREEN)
                        : Component.text("[あなた: 権限なし ✖]", NamedTextColor.RED));
    }

    private Component header(String title) {
        return Component.text("── " + title + " ─────────────", NamedTextColor.GOLD)
                .decorate(TextDecoration.BOLD);
    }

    private Component hint(String text, String suggest) {
        return Component.text(text, NamedTextColor.DARK_AQUA)
                .clickEvent(ClickEvent.suggestCommand(suggest));
    }

    private static String asString(Object o) {
        return o == null ? null : o.toString();
    }

    private static List<String> asStringList(Object o) {
        if (o == null) {
            return List.of();
        }
        if (o instanceof List<?> list) {
            return list.stream().map(String::valueOf).toList();
        }
        return List.of(o.toString());
    }

    /** plugin.yml の 1 コマンド分（使い方・説明・別名・権限）。 */
    private record CommandInfo(String name, String description, String usage,
                               List<String> aliases, String permission) {
        String usageOrDefault() {
            if (usage != null && !usage.isBlank()) {
                // Bukkit 既定の <command> プレースホルダはコマンド名へ置換する。
                return usage.replace("<command>", name);
            }
            return "/" + name;
        }
    }
}
