package eu.schnuff.bofilo

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.ServiceLoader

// Test-only projections. Future test adapters must delegate decisions to real app code.
enum class Access { DIRECT, SAF, REQUEST_ACCESS }
enum class Route { STANDARD, BROWSER }
data class Job(val url: String, val forced: Boolean = false)
data class LegacyRow(val url: String, val finished: Boolean, val forceDownload: Boolean? = null)
data class Imported(val history: List<String>, val paused: List<Job>)

interface StoragePolicy {
    fun choose(directWritable: Boolean, sameFolderSafWritable: Boolean): Access
}
interface RoutingPolicy {
    fun resolve(url: String, exactOrigins: Map<String, Route>): Route
}
interface DownloadQueue {
    fun enqueue(job: Job)
    fun claimNext(): Job?
    fun pending(): List<Job>
}
interface LegacyImport {
    fun importSnapshot(id: String, version: Int, rows: List<LegacyRow>): Imported
}

private inline fun <reified T> subject(): T {
    val type = T::class.java
    val providers = ServiceLoader.load(type, type.classLoader).toList()
    assertEquals("Expected one test adapter for ${type.simpleName}", 1, providers.size)
    return providers.single()
}

class BehaviorTest {
    private val first = Job("http://test1.com?sid=31")
    private val second = Job("http://test1.com?sid=32")
    private val rules = mapOf("https://www.fanfiction.net" to Route.BROWSER)

    @Test fun writableLocalFolderTakesPrecedence() =
        assertEquals(Access.DIRECT, subject<StoragePolicy>().choose(true, true))

    @Test fun revokedDirectAccessFallsBackToSameTree() =
        assertEquals(Access.SAF, subject<StoragePolicy>().choose(false, true))

    @Test fun inaccessibleLibraryRequiresUserAction() =
        assertEquals(Access.REQUEST_ACCESS, subject<StoragePolicy>().choose(false, false))

    @Test fun configuredOriginUsesBrowser() =
        assertEquals(Route.BROWSER, subject<RoutingPolicy>().resolve("https://www.fanfiction.net/s/1", rules))

    @Test fun lookalikeOriginUsesStandard() =
        assertEquals(Route.STANDARD, subject<RoutingPolicy>().resolve("https://www.fanfiction.net.example.org/s/1", rules))

    @Test fun normalDuplicateCannotClearQueuedForce() {
        val queue = subject<DownloadQueue>()
        queue.enqueue(first)
        queue.enqueue(first.copy(forced = true))
        queue.enqueue(first)
        assertEquals(listOf(first.copy(forced = true)), queue.pending())
        assertEquals(first.copy(forced = true), queue.claimNext())
        assertEquals(null, queue.claimNext())
    }

    @Test fun busyDomainDoesNotBlockAnotherSite() {
        val queue = subject<DownloadQueue>()
        val other = Job("http://test2.com?sid=33")
        listOf(first, second, other).forEach(queue::enqueue)
        assertEquals(first, queue.claimNext())
        assertEquals(other, queue.claimNext())
    }

    @Test fun sameDomainCannotRunTwiceConcurrently() {
        val queue = subject<DownloadQueue>()
        queue.enqueue(first)
        queue.enqueue(second)
        assertEquals(first, queue.claimNext())
        assertEquals(null, queue.claimNext())
    }

    @Test fun versionTwoHasNoForceFlag() {
        val snapshot = listOf(LegacyRow(first.url, finished = false))
        assertEquals(listOf(first), subject<LegacyImport>().importSnapshot("v2", 2, snapshot).paused)
    }

    @Test fun repeatedImportKeepsHistoryAndOnePausedForcedJob() {
        val importer = subject<LegacyImport>()
        val snapshot = listOf(LegacyRow(first.url, true, true), LegacyRow(second.url, false, true))
        val expected = Imported(listOf(first.url), listOf(second.copy(forced = true)))
        repeat(2) { assertEquals(expected, importer.importSnapshot("v3", 3, snapshot)) }
    }
}
