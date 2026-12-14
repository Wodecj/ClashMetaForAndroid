package com.github.kr328.clash

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class OfflineProxyPreviewTest {
    @get:Rule val folder = TemporaryFolder()

    @Test fun restoresSelectionFromAnImportedProfile() {
        val dir = folder.newFolder()
        dir.resolve("config.yaml").writeText("""
            proxies:
              - {name: Alpha, type: ss}
              - {name: Beta, type: socks5}
            proxy-groups:
              - {name: Pick, type: select, proxies: [DIRECT, Alpha, Beta, Missing]}
              - {name: Auto, type: url-test, proxies: [Alpha, Beta]}
        """.trimIndent())
        val result = OfflineProxyPreview.read(dir, mapOf("Pick" to "Beta"))
        assertEquals(listOf("DIRECT", "Alpha", "Beta"), result.getValue("Pick").proxies.map { it.name })
        assertEquals("Beta", result.getValue("Pick").now)
        assertEquals("Selector", result.getValue("Pick").type)
        assertEquals("", result.getValue("Auto").now)
        assertEquals("DIRECT", OfflineProxyPreview.read(dir, mapOf("Pick" to "old")).getValue("Pick").now)
    }

    @Test fun readsOnlyLocallyAvailableProviderNodes() {
        val dir = folder.newFolder()
        dir.resolve("providers").mkdir()
        dir.resolve("providers/cache.yaml").writeText("proxies: [{name: Cached, type: ss}]")
        dir.resolve("config.yaml").writeText("""
            proxy-providers:
              saved: {type: http, url: 'https://example.invalid/saved', path: ./cache.yaml}
              uncached: {type: http, url: 'https://example.invalid/no-file'}
              inline: {type: inline, payload: [{name: Inline, type: ss}]}
            proxy-groups:
              - {name: Pick, type: select, use: [uncached, saved, inline]}
              - {name: Missing, type: select, use: [uncached]}
        """.trimIndent())
        val result = OfflineProxyPreview.read(dir, emptyMap())
        assertEquals(listOf("Cached", "Inline"), result.getValue("Pick").proxies.map { it.name })
        assertFalse(result.containsKey("Missing"))
    }

    @Test fun suppliesGlobalWhenTheProfileOnlyContainsNodes() {
        val dir = folder.newFolder()
        dir.resolve("config.yaml").writeText("proxies: [{name: Only, type: socks5}]")
        val global = OfflineProxyPreview.read(dir, mapOf("GLOBAL" to "Only")).getValue("GLOBAL")
        assertEquals("Only", global.now)
        assertTrue(global.proxies.any { it.name == "Only" })
    }
}
