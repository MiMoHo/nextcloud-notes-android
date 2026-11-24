/*
 * Nextcloud Notes - Android Client
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package it.niedermann.owncloud.notes.edit

import android.os.Bundle
import android.os.Looper
import android.widget.EditText
import android.widget.ScrollView
import androidx.appcompat.app.AppCompatActivity
import it.niedermann.owncloud.notes.R
import it.niedermann.owncloud.notes.edit.BaseNoteFragment.NoteFragmentListener
import it.niedermann.owncloud.notes.persistence.NotesRepository
import it.niedermann.owncloud.notes.persistence.entity.Note
import it.niedermann.owncloud.notes.shared.model.DBStatus
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.ArgumentMatchers.any
import org.mockito.MockedStatic
import org.mockito.Mockito.mock
import org.mockito.Mockito.mockStatic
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
class NoteEditFragmentScrollRestoreTest {

    private lateinit var repositoryProvider: MockedStatic<NotesRepository>
    private lateinit var fragment: NoteEditFragment

    @Before
    fun setUp() {
        repositoryProvider = mockStatic(NotesRepository::class.java)
        repositoryProvider.`when`<NotesRepository> { NotesRepository.getInstance(any()) }
            .thenReturn(mock(NotesRepository::class.java))

        val activity = Robolectric.buildActivity(HostActivity::class.java).setup().get()
        fragment = NoteEditFragment()
        activity.supportFragmentManager.beginTransaction()
            .add(android.R.id.content, fragment)
            .commitNow()
    }

    @After
    fun tearDown() {
        repositoryProvider.close()
    }

    @Test
    fun loadingANote_restoresItsSavedScrollPosition() {
        val content = (1..LINE_COUNT).joinToString("\n") { "Line $it" }

        fragment.onNoteLoaded(note(content, SAVED_SCROLL_Y))
        waitUntilEditorShows(content)

        assertEquals(SAVED_SCROLL_Y, fragment.requireView().findViewById<ScrollView>(R.id.scrollView).scrollY)
    }

    @Test
    fun scrollRequestedBeforeTheContentIsLaidOut_isAppliedOnceTheContentIsLaidOut() {
        fragment.onNoteLoaded(note(SHORT_CONTENT, 0))
        waitUntilEditorShows(SHORT_CONTENT)

        fragment.scrollToY(SAVED_SCROLL_Y)
        settle()
        val content = (1..LINE_COUNT).joinToString("\n") { "Line $it" }
        fragment.requireView().findViewById<EditText>(R.id.editContent).setText(content)
        settle()

        assertEquals(SAVED_SCROLL_Y, fragment.requireView().findViewById<ScrollView>(R.id.scrollView).scrollY)
    }

    private fun settle() =
        repeat(SETTLE_FRAMES) { shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(FRAME_MILLIS)) }

    private fun waitUntilEditorShows(content: String) {
        val editor = fragment.requireView().findViewById<EditText>(R.id.editContent)
        val deadline = System.currentTimeMillis() + LOAD_TIMEOUT_MILLIS
        while (editor.text.toString() != content && System.currentTimeMillis() < deadline) {
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(FRAME_MILLIS))
            Thread.sleep(FRAME_MILLIS)
        }
        settle()
        assertEquals(content, editor.text.toString())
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
        const val SAVED_SCROLL_Y = 1200
        const val LOAD_TIMEOUT_MILLIS = 5_000L
        const val FRAME_MILLIS = 16L
        const val SETTLE_FRAMES = 10
    }
}
