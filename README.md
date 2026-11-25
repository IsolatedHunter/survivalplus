# MyPlugin

A starter [Paper](https://papermc.io) plugin for Minecraft 1.21.4 (Java 21, Gradle).

## Features
- Configurable welcome message on join (`config.yml`, MiniMessage formatting)
- `/hello [player]` — greets you or another player (tab-completes names)
- `/myplugin reload` — reloads the config (op only)

## Build
```bash
./gradlew build
```
The plugin jar is written to `build/libs/`. Drop it into your server's `plugins/` folder.

## Test locally
```bash
./gradlew runServer
```
Downloads a Paper server into `run/` and starts it with the plugin loaded (accept the EULA in `run/eula.txt` on first run).

## Project layout
```
src/main/java/com/example/myplugin/
├── MyPlugin.java              # main class (onEnable/onDisable)
├── commands/                  # command executors
└── listeners/                 # event listeners
src/main/resources/
├── plugin.yml                 # plugin metadata, commands, permissions
└── config.yml                 # default config
```
