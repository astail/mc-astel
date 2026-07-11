package io.github.astail.astel;

import org.bukkit.command.CommandExecutor;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabCompleter;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * mc-astel（Astel）の本体。
 *
 * <p>このプラグイン自体は状態も設定も持たない「案内板」で、実行時に
 * {@link org.bukkit.plugin.PluginManager} から読み込み済みプラグインを列挙し、
 * 各 plugin.yml のコマンド定義を {@code /astel} で表示するだけ。だから
 * 「どのプラグインを入れたか・コマンドは何だったか」を後から思い出せる。
 */
public final class AstelPlugin extends JavaPlugin {

    @Override
    public void onEnable() {
        if (!register("astel", new AstelCommand(this))) {
            return;
        }
        getLogger().info("Astel を有効化しました。/astel でサーバー内プラグインのコマンド一覧を表示できます。");
    }

    private boolean register(String name, CommandExecutor executor) {
        PluginCommand command = getCommand(name);
        if (command == null) {
            getLogger().severe("コマンド '" + name + "' が plugin.yml に未定義です。プラグインを無効化します。");
            getServer().getPluginManager().disablePlugin(this);
            return false;
        }
        command.setExecutor(executor);
        if (executor instanceof TabCompleter completer) {
            command.setTabCompleter(completer);
        }
        return true;
    }
}
