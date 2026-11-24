/*
 * Nextcloud Notes - Android Client
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package it.niedermann.owncloud.notes.edit

import android.os.Bundle
import android.os.Looper
import android.widget.ScrollView
import androidx.appcompat.app.AppCompatActivity
import it.niedermann.android.markdown.MarkdownViewerImpl
import it.niedermann.owncloud.notes.R
import it.niedermann.owncloud.notes.edit.BaseNoteFragment.NoteFragmentListener
import it.niedermann.owncloud.notes.persistence.NotesRepository
import it.niedermann.owncloud.notes.persistence.entity.Account
import it.niedermann.owncloud.notes.persistence.entity.Note
import it.niedermann.owncloud.notes.shared.model.DBStatus
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.ArgumentMatchers.any
import org.mockito.ArgumentMatchers.anyLong
import org.mockito.MockedStatic
import org.mockito.Mockito.mock
import org.mockito.Mockito.mockStatic
import org.mockito.Mockito.`when`
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.Duration
import java.util.Calendar

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class NotePreviewFragmentScrollRestoreTest {

    private lateinit var repositoryProvider: MockedStatic<NotesRepository>
    private lateinit var fragment: NotePreviewFragment

    @Before
    fun setUp() {
        val repository = mock(NotesRepository::class.java)
        `when`(repository.getAccountById(anyLong())).thenReturn(mock(Account::class.java))
        repositoryProvider = mockStatic(NotesRepository::class.java)
        repositoryProvider.`when`<NotesRepository> { NotesRepository.getInstance(any()) }.thenReturn(repository)

        val activity = Robolectric.buildActivity(HostActivity::class.java).setup().get()
        fragment = NotePreviewFragment()
        activity.supportFragmentManager.beginTransaction()
            .add(android.R.id.content, fragment)
            .commitNow()
    }

    @After
    fun tearDown() {
        repositoryProvider.close()
    }

    @Test
    fun savedScrollPosition_isRestoredOnceTheRenderedNoteIsLaidOut() {
        fragment.onNoteLoaded(note(SHORT_CONTENT, SAVED_SCROLL_Y))
        waitUntilPreviewShows(SHORT_CONTENT)

        viewer().setMarkdownString(LONG_CONTENT)
        waitUntilPreviewShows(LAST_LINE)

        assertEquals(SAVED_SCROLL_Y, fragment.requireView().findViewById<ScrollView>(R.id.scrollView).scrollY)
    }

    private fun viewer() = fragment.requireView().findViewById<MarkdownViewerImpl>(R.id.single_note_content)

    private fun waitUntilPreviewShows(text: String) {
        val deadline = System.currentTimeMillis() + LOAD_TIMEOUT_MILLIS
        while (!viewer().text.contains(text) && System.currentTimeMillis() < deadline) {
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(FRAME_MILLIS))
            Thread.sleep(FRAME_MILLIS)
        }
        repeat(SETTLE_FRAMES) { shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(FRAME_MILLIS)) }
        assertEquals(true, viewer().text.contains(text))
    }

    private fun note(content: String, scrollY: Int) = Note(
        NOTE_ID,
        REMOTE_ID,
        Calendar.getInstance(),
        TITLE,
        content,
        "",
        false,
        null,
        DBStatus.VOID,
        ACCOUNT_ID,
        "",
        scrollY
    )

    class HostActivity :
        AppCompatActivity(),
        NoteFragmentListener {
        override fun onCreate(savedInstanceState: Bundle?) {
            setTheme(R.style.AppTheme)
            super.onCreate(savedInstanceState)
        }

        override fun close() = Unit

        override fun onNoteUpdated(note: Note?) = Unit

        override fun changeMode(mode: NoteFragmentListener.Mode, reloadNote: Boolean) = Unit
    }

    private companion object {
        const val NOTE_ID = 1L
        const val REMOTE_ID = 1001L
        const val ACCOUNT_ID = 1L
        const val TITLE = "Title"
        const val SHORT_CONTENT = "Short"
        const val LINE_COUNT = 400
        const val LAST_LINE = "Line $LINE_COUNT"
        val LONG_CONTENT = (1..LINE_COUNT).joinToString("\n\n") { "Line $it" }
        const val SAVED_SCROLL_Y = 1200
        const val LOAD_TIMEOUT_MILLIS = 10_000L
        const val FRAME_MILLIS = 16L
        const val SETTLE_FRAMES = 10
    }
}
