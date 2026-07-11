# CLAUDE.md

Claude がこのリポジトリで作業する際の開発メモ（Paper プラグイン）。

## プラグインの目的

Astel は、サーバーに読み込まれているプラグインを実行時に列挙し、その `plugin.yml` に書かれたコマンド定義（使い方・説明・別名・権限）を `/astel` でゲーム内チャットに表示する「案内板」プラグイン。「どのプラグインを入れたか・コマンドは何だったか」を後から思い出すためのもの。サーバー側のみで動き、クライアント MOD は不要。特定プラグインへの依存・ハードコードはしない。

## ビルド要件

- Java 25 + Maven。生成物は `Astel-1.0.0.jar`。
- 唯一の依存は `io.papermc.paper:paper-api:26.2.build.40-alpha`（provided）。
- ローカルビルドは `./deploy.sh`（Homebrew `openjdk@25` を想定）。CI は `.github/workflows/build.yml`（JDK 25 / temurin）。

## アーキテクチャ構成

- **AstelPlugin**: 本体。`onEnable` で `/astel` を登録するだけ。常駐タスク・リスナー・設定・状態は一切持たない（読み取り専用）。
- **AstelCommand**: `/astel [<プラグイン名>|all|help]` の分岐とタブ補完。表示は `PluginCatalog` が作った `Component` のリストを `sender.sendMessage` で流すだけ。
- **PluginCatalog**: 中核。`getServer().getPluginManager().getPlugins()` で列挙し、各 `PluginDescriptionFile` から情報を読み取って Adventure `Component`（クリック／ホバー付き）へ整形する。一覧（overview）・詳細（detail）・ヘルプ（help）・タブ補完名（pluginNames）を提供。内部 record `CommandInfo` が plugin.yml の 1 コマンド分を保持。

## 設計上の要点

- **実行時列挙・ハードコードなし**: 案内対象は Astel の依存ではない。`plugins/` の増減にそのまま追従する。表示ソースは各プラグインの `plugin.yml`（`PluginDescriptionFile#getCommands()` は `Map<String, Map<String,Object>>`）。
- **astail 製の判定**: main クラスのパッケージ接頭辞 `io.github.astail` で判定（`PluginCatalog.FAMILY_PREFIX`）。`/astel` は astail 製のみ、`/astel all` は全プラグイン（Astel 自身は常に除外）。
- **クリック／ホバー UX**: コマンドは `ClickEvent.suggestCommand("/name ")` で入力欄へ、プラグイン名は `ClickEvent.runCommand("/astel <名前>")` で詳細へ。ホバー（`HoverEvent.showText`）で使い方・説明・別名・権限を出す。CommandSender は Paper の Audience なので `sendMessage(Component)` が使える。
- **権限表示**: 各コマンドの `permission` に対し `viewer.hasPermission(...)` を評価し `[あなた: 実行可 ✔]` / `[権限なし ✖]` を出す。`permission` 未指定は「不要（誰でも実行可）」。
- **解決の柔軟性**: `/astel <query>` は プラグイン名 → 見つからなければコマンド名／別名でも検索（`PluginCatalog#resolve`）。詳細は Astel 自身も含め全プラグインが対象。
- **権限**: `/astel` は `astel.use`（既定 true）のみ。状態を持たないので `reload` はない。

## 既知の制限 / 注意

- `plugin.yml` の `commands:` に定義されたコマンドのみ表示。コードから動的登録したコマンドは列挙されない（astail 製は全て yml 定義済み）。
- ローカル開発機に JDK25/Maven が無い場合はビルド不可。ビルドは Mac（`./deploy.sh`）または GitHub Actions（CI）で行う。

## リリース手順

- `pom.xml` / `plugin.yml` の `version` と `deploy.sh` コメント・README の生成物名を合わせて更新。
- `git tag vX.Y.Z && git push --tags` で CI が `target/*.jar` を Release へ添付する（`.github/workflows/build.yml`）。
