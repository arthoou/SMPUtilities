package com.arthou.smputilities.core.modsync;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ModPlatformsTest {
    private static ModEntry entry(String url) {
        return new ModEntry("a.jar", "ab", 1, url, "", true);
    }

    @Test
    void platformHostsCount() {
        assertTrue(ModPlatforms.fromPlatform(entry("https://cdn.modrinth.com/data/AANobbMI/versions/x/sodium.jar")));
        assertTrue(ModPlatforms.fromPlatform(entry("https://mediafilez.forgecdn.net/files/1/2/jei.jar")));
        assertTrue(ModPlatforms.fromPlatform(entry("https://EDGE.forgecdn.net/files/1/2/jei.jar")));
    }

    @Test
    void otherSourcesDoNot() {
        assertFalse(ModPlatforms.fromPlatform(entry("")));
        assertFalse(ModPlatforms.fromPlatform(entry("https://example.com/mod.jar")));
        assertFalse(ModPlatforms.fromPlatform(entry("https://cdn.modrinth.com.evil.example/mod.jar")));
        assertFalse(ModPlatforms.fromPlatform(entry("not a url")));
    }

    @Test
    void malformedHashIsNotAsked() {
        assertFalse(ModPlatforms.onModrinth("xyz"));
        assertFalse(ModPlatforms.onModrinth(null));
    }
}
