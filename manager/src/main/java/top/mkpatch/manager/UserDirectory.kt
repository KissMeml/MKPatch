package top.mkpatch.manager

import android.os.Process
import mkpatch.util.ShizukuApi

/**
 * A single Android user (owner, secondary user, work profile or dual-app space).
 *
 * [flags] is the raw hexadecimal flag value reported by `cmd user list`.
 */
data class UserInfo(
    val id: Int,
    val name: String = "",
    val flags: Int = 0,
) {
    val isCurrent: Boolean
        get() = id == UserDirectory.currentUserId()

    val label: String
        get() = name.ifBlank { "User $id" }
}

/**
 * Enumerates Android users through the Shizuku shell channel.
 *
 * Only users that can actually run patched apps are exposed: the current user, the primary
 * user (0), profiles (0x1000) and dual-app spaces (0x20000000). XSpace-style users are
 * filtered out by their [Int.MIN_VALUE] flag value. Without Shizuku only the current user
 * is available.
 */
object UserDirectory {

    private const val PER_USER_RANGE = 100000
    private const val FLAG_PROFILE = 0x1000
    private const val FLAG_DOUBLE_APP = 0x20000000
    private const val FLAG_XSPACE = Int.MIN_VALUE

    private val lock = Any()
    private var cache: List<UserInfo>? = null

    fun currentUserId(): Int = Process.myUid() / PER_USER_RANGE

    fun userIdForUid(uid: Int): Int = uid / PER_USER_RANGE

    fun currentUser(): UserInfo = UserInfo(currentUserId(), "", 0)

    fun cachedUsers(): List<UserInfo> = synchronized(lock) { cache } ?: listOf(currentUser())

    fun labelOf(userId: Int): String =
        cachedUsers().firstOrNull { it.id == userId }?.label ?: UserInfo(userId).label

    /**
     * Returns the users this manager can manage. Falls back to the current user when Shizuku
     * is unavailable or `cmd user list` cannot be read.
     */
    suspend fun users(forceRefresh: Boolean = false): List<UserInfo> {
        if (!forceRefresh) {
            synchronized(lock) { cache }?.let { return it }
        }
        val raw = if (ShizukuApi.isReady) {
            runCatching { ShizukuApi.runCommand("cmd user list") }.getOrNull()
        } else {
            null
        }
        val resolved = raw
            ?.let(::parse)
            ?.ifEmpty { null }
            ?: listOf(currentUser())
        synchronized(lock) { cache = resolved }
        return resolved
    }

    /**
     * Parses `cmd user list` output. Each entry looks like:
     * `UserInfo{0:Owner:c13}`
     * where the fields are id, name and hexadecimal flags.
     */
    fun parse(raw: String, viewerUserId: Int = currentUserId()): List<UserInfo> {
        val found = LinkedHashMap<Int, UserInfo>()
        raw.lineSequence().forEach { line ->
            val open = line.indexOf('{')
            if (open < 0) return@forEach
            val close = line.indexOf('}', open + 1)
            if (close <= open) return@forEach
            val parts = line.substring(open + 1, close).split(':')
            if (parts.size < 2) return@forEach
            val id = parts[0].trim().toIntOrNull() ?: return@forEach
            val name = parts[1].trim()
            val flags = parts.getOrNull(2)?.trim()?.toLongOrNull(16)?.toInt() ?: 0
            found[id] = UserInfo(id, name, flags)
        }
        return found.values
            .filter { isAllowed(it, viewerUserId) }
            .sortedBy { it.id }
            .ifEmpty { listOf(UserInfo(viewerUserId, "", 0)) }
    }

    private fun isAllowed(user: UserInfo, currentUserId: Int): Boolean {
        if (user.flags == FLAG_XSPACE) return false
        if (user.id == currentUserId || user.id == 0) return true
        return user.flags and FLAG_PROFILE != 0 || user.flags and FLAG_DOUBLE_APP != 0
    }
}
