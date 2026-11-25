package com.drgenz;

import static org.junit.Assert.*;

import org.junit.Test;

public class AppUpdateHelperTest {

    @Test
    public void parseValidVersionConfig() {
        String json = "{\n" +
                "  \"latestVersionCode\": 50,\n" +
                "  \"minRequiredVersionCode\": 45,\n" +
                "  \"versionName\": \"1.8.29\",\n" +
                "  \"updateMessage\": \"New drug listings added.\",\n" +
                "  \"playStoreUrl\": \"https://play.google.com/store/apps/details?id=com.drgenz.meddb\",\n" +
                "  \"websiteUrl\": \"https://drgenz.info\"\n" +
                "}";

        AppUpdateHelper.VersionConfig cfg = AppUpdateHelper.parseVersionConfig(json);
        assertNotNull(cfg);
        assertEquals(50, cfg.latestVersionCode);
        assertEquals(45, cfg.minRequiredVersionCode);
        assertEquals("1.8.29", cfg.versionName);
        assertEquals("New drug listings added.", cfg.updateMessage);
        assertEquals("https://play.google.com/store/apps/details?id=com.drgenz.meddb", cfg.playStoreUrl);
        assertEquals("https://drgenz.info", cfg.websiteUrl);
    }

    @Test
    public void parseEmptyOrCorruptReturnsNull() {
        assertNull(AppUpdateHelper.parseVersionConfig(null));
        assertNull(AppUpdateHelper.parseVersionConfig(""));
        assertNull(AppUpdateHelper.parseVersionConfig("{invalid-json"));
    }

    @Test
    public void forceUpdateConditions() {
        AppUpdateHelper.VersionConfig cfg = new AppUpdateHelper.VersionConfig(
                50, 45, "1.8.29", "Update now", null, null
        );

        // Version 44 < min 45 -> Force update
        assertTrue(AppUpdateHelper.shouldForceUpdate(44, cfg));

        // Version 45 == min 45 -> Do not force
        assertFalse(AppUpdateHelper.shouldForceUpdate(45, cfg));

        // Version 48 > min 45 -> Do not force
        assertFalse(AppUpdateHelper.shouldForceUpdate(48, cfg));
    }

    @Test
    public void suggestUpdateConditions() {
        AppUpdateHelper.VersionConfig cfg = new AppUpdateHelper.VersionConfig(
                50, 45, "1.8.29", "Update available", null, null
        );

        // Version 46 < latest 50 and >= min 45 -> Suggest update
        assertTrue(AppUpdateHelper.shouldSuggestUpdate(46, cfg));
        assertTrue(AppUpdateHelper.shouldSuggestUpdate(49, cfg));

        // Version 50 == latest 50 -> No suggestion needed
        assertFalse(AppUpdateHelper.shouldSuggestUpdate(50, cfg));

        // Version 44 < min 45 -> Should force, not merely suggest
        assertFalse(AppUpdateHelper.shouldSuggestUpdate(44, cfg));
    }

    @Test
    public void defaultFallbackUrls() {
        AppUpdateHelper.VersionConfig cfg = new AppUpdateHelper.VersionConfig(
                50, 45, "1.8.29", null, null, null
        );
        assertTrue(cfg.playStoreUrl.contains("play.google.com"));
        assertTrue(cfg.websiteUrl.contains("drgenz.info"));
        assertNotNull(cfg.updateMessage);
    }
}
