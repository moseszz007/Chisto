package io.github.samolego.canta.data.tv

import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Desktop test that reads tv-profiles.json from disk (commonTest may not have
 * Compose resources on the classpath in all runners).
 */
class TvProfileRepositoryTest {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private fun loadCatalogFromDisk(): TvProfileCatalog {
        val candidates = listOf(
            File("composeApp/src/commonMain/composeResources/files/tv-profiles.json"),
            File("src/commonMain/composeResources/files/tv-profiles.json"),
            File("../composeApp/src/commonMain/composeResources/files/tv-profiles.json"),
        )
        val file = candidates.firstOrNull { it.isFile }
            ?: error("tv-profiles.json not found. cwd=${File(".").absolutePath}; tried=${candidates.map { it.absolutePath }}")
        return json.decodeFromString(TvProfileCatalog.serializer(), file.readText())
    }

    private fun repository(): TvProfileRepository {
        return TvProfileRepository().apply {
            setCatalogForTests(loadCatalogFromDisk())
        }
    }

    @Test
    fun catalogLoadsAndContainsKnownProfiles() = runTest {
        val catalog = repository().catalog()
        assertNotNull(catalog, "Bundled TV catalog should be readable")
        println("TV profiles in catalog: ${catalog.profiles.size}")
        assertTrue(catalog.profiles.size > 50, "Expected > 50 profiles, got ${catalog.profiles.size}")
        assertTrue(catalog.profiles.containsKey("amazon-fire-tv-aftdec012e"))
    }

    @Test
    fun exactMatchFindsAmazonFireTvProfile() = runTest {
        val match = repository().match(
            mapOf(
                "brand" to "Amazon",
                "model" to "AFTDEC012E",
                "device" to "ginza",
                "name" to "AFTDEC012E",
                "sdk" to "30",
                "fingerprint" to "",
            )
        )

        assertNotNull(match, "Exact Amazon Fire TV profile should match")
        assertEquals("amazon-fire-tv-aftdec012e", match.id)
    }

    @Test
    fun regionalModelSuffixStillMatches() = runTest {
        val match = repository().match(
            mapOf(
                "brand" to "Amazon",
                "model" to "AFTDEC012E-XX",
                "device" to "ginza",
                "name" to "AFTDEC012E-XX",
                "sdk" to "30",
                "fingerprint" to "",
            )
        )

        assertNotNull(match, "Regional model suffix should still match")
        assertEquals("amazon-fire-tv-aftdec012e", match.id)
    }

    @Test
    fun matchesWhenOnlyOneOfModelOrDeviceMatches() = runTest {
        val repo = repository()

        val modelOnly = repo.match(
            mapOf(
                "brand" to "Amazon",
                "model" to "AFTDEC012E",
                "device" to "unknown-device",
                "name" to "AFTDEC012E",
                "sdk" to "30",
                "fingerprint" to "",
            )
        )
        assertNotNull(modelOnly, "Model match should be enough when devices do not match")
        assertEquals("amazon-fire-tv-aftdec012e", modelOnly.id)

        val deviceOnly = repo.match(
            mapOf(
                "brand" to "Amazon",
                "model" to "UNKNOWN-MODEL",
                "device" to "ginza",
                "name" to "UNKNOWN-MODEL",
                "sdk" to "30",
                "fingerprint" to "",
            )
        )
        assertNotNull(deviceOnly, "Device match should be enough when models do not match")
        assertEquals("amazon-fire-tv-aftdec012e", deviceOnly.id)
    }

    @Test
    fun unknownDeviceReturnsNull() = runTest {
        val match = repository().match(
            mapOf(
                "brand" to "NoSuchBrand",
                "model" to "NoSuchModel",
                "device" to "nosuchdevice",
                "name" to "NoSuchName",
                "sdk" to "99",
                "fingerprint" to "",
            )
        )

        assertNull(match, "Unknown device should not match any profile")
    }

    @Test
    fun allProfilesReturnsSortedCatalog() = runTest {
        val profiles = repository().allProfiles()
        assertTrue(profiles.size > 50)
        val brands = profiles.map { it.profile.match.brand.lowercase() }
        assertEquals(brands.sorted(), brands, "Profiles should be sorted by brand")
    }
}
