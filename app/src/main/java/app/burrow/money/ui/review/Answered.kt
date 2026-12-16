package app.burrow.money.ui.review

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Review's cards that were just answered (Save, Ignore; both tabs). A card leaves the list on the tap; the work
 * behind it runs off the main thread, one card at a time, and finishes even if Review is closed. So quick taps
 * never wait for each other (user, 2026-12-25), and a second tap on a leaving card does nothing.
 */
internal class Answered {
    private val ids = MutableStateFlow<Set<Long>>(emptySet())
    private val queue = Mutex()

    /** [list] without the answered cards. */
    fun <T> hide(list: Flow<List<T>>, id: (T) -> Long): Flow<List<T>> =
        combine(list, ids) { all, gone -> if (gone.isEmpty()) all else all.filter { id(it) !in gone } }

    /** The card leaves now. False if it already has. Main thread only. */
    fun take(id: Long): Boolean = (id !in ids.value).also { new -> if (new) ids.update { it + id } }

    fun takeAll(more: Collection<Long>) = ids.update { it + more }

    /** Undo, or it couldn't be saved: the cards may show again. */
    fun giveBack(back: Collection<Long>) = ids.update { it - back.toSet() }

    suspend fun <T> run(work: suspend () -> T): T = withContext(NonCancellable + Dispatchers.Default) { queue.withLock { work() } }
}
