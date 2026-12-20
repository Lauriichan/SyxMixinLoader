# SyxMixinLoader

A rework of Songs of Syx's mod loading system.

It separates mods and game jars cleary from each other and allows you to load libraries for your mod on the fly.
You can also patch the games (and mods) classes using spongepowered's mixin library and mixin extras.
And you can change the visibility of classes using fabric's accesswideners.

Use in conjunction with [SyxModSetup](https://github.com/Lauriichan/SyxModSetup) for better use of the accesswideners and automatic modmixin.json creation.

If you are having mod compatibility issues it can help to install [MixinLoader Compat](https://github.com/Lauriichan/SyxMixinLoaderCompat) and [GameAccessWidener](https://github.com/Lauriichan/SyxGameAccessWidener)

```xml
<repositories>
  <repository>
    <id>lauriichan-release</id>
    <name>Lauriichan Maven Repository</name>
    <url>https://maven.lauriichan.me/release</url>
  </repository>
</repositories>
```

```xml
<dependencies>
  <dependency>
    <groupId>me.lauriichan.songsofsyx.mixinloader</groupId>
    <artifactId>mixinloader-api</artifactId>
    <version>1.0.0</version>
  </dependency>
</dependencies>
```
