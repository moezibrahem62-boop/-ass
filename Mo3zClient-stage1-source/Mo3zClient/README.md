# Mo3zClient

Client-side Fabric mod for Minecraft 1.21.11 (Java 21). This is a mod, not a launcher: you put the JAR in `mods/`.

## Build the JAR

1. Install JDK 21.
2. In this folder run:
   - Windows: `gradlew.bat build`
   - Linux / macOS: `./gradlew build`
3. The mod is created at `build/libs/mo3zclient-0.1.0.jar`.
   (Ignore `mo3zclient-0.1.0-sources.jar`.)

The first build downloads Minecraft, the mappings and Fabric API, so it needs internet and takes a few minutes.

## Install

Fabric Loader (0.18 or newer) + Fabric API for 1.21.11, then drop `mo3zclient-0.1.0.jar` into `.minecraft/mods/`.

## Run in a dev environment

`gradlew runClient`

## Versions

Pinned in `gradle.properties`. If a version is reported as missing, take the current values from
https://fabricmc.net/develop/ and update `loader_version` and `fabric_api_version`.

## Config

`.minecraft/config/mo3zclient/` — `meta.json` (active profile) and `profiles/<name>.json`.

## Status

Stage 1 (framework): event bus, module system, settings, JSON config with profiles and auto-save.
The core was compiled and tested outside Minecraft (30 checks). The Minecraft-facing entrypoint
(`Mo3zClient.java`) has not been compiled yet. See the roadmap for the next stages.
