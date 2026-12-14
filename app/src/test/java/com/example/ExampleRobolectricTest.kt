package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.ai.KlubikCatalog
import com.example.data.local.ChatRepository
import com.example.data.local.KlubikDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app name matches Klubik`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Klubík", appName)
    }

    @Test
    fun `local room chat repository saves and deletes offline conversations`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, KlubikDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = ChatRepository(db.chatDao())
            val convId = repo.createConversation("Offline Test", "default")
            repo.addMessage(convId, "user", "Hello Klubík")
            val msgId = repo.addMessage(convId, "assistant", "", "Gemini Nano")
            repo.updateMessage(msgId, "Ahoj! Ready offline.", "Gemini Nano")

            val messages = repo.observeMessages(convId).first()
            assertEquals(2, messages.size)
            assertEquals("Ahoj! Ready offline.", messages[1].content)

            repo.deleteConversation(convId)
            val conversations = repo.conversations.first()
            assertTrue(conversations.isEmpty())
        } finally {
            db.close()
        }
    }

    @Test
    fun `catalog contains open models and personas`() {
        assertTrue(KlubikCatalog.curatedModels.isNotEmpty())
        assertTrue(KlubikCatalog.personas.any { it.id == "default" })
    }
}
