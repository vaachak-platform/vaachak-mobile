package org.vaachak.reader.core.data.local

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.sqlite.execSQL
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.SQLiteMode
import java.io.File
import java.nio.file.Files

@RunWith(AndroidJUnit4::class)
@SQLiteMode(SQLiteMode.Mode.NATIVE)
class BookSchemaMigrationsTest {

    private fun withConnection(block: (SQLiteConnection) -> Unit) {
        val directory = Files.createTempDirectory("book-migration-").toFile()
        val connection = AndroidSQLiteDriver().open(File(directory, "books.db").absolutePath)
        try {
            connection.execSQL(
                "CREATE TABLE books (bookHash TEXT NOT NULL, profileId TEXT NOT NULL, " +
                    "language TEXT, PRIMARY KEY(bookHash, profileId))"
            )
            connection.execSQL("INSERT INTO books VALUES ('hash1', 'profile', 'hi')")
            block(connection)
        } finally {
            connection.close()
            directory.deleteRecursively()
        }
    }

    private fun SQLiteConnection.columns(): List<String> =
        prepare("PRAGMA table_info(books)").use { statement ->
            buildList { while (statement.step()) add(statement.getText(1)) }
        }

    private fun SQLiteConnection.flagFor(hash: String): Long =
        prepare("SELECT languageSetByUser FROM books WHERE bookHash = '$hash'").use { statement ->
            statement.step()
            statement.getLong(0)
        }

    @Test
    fun addsTheFlagWithExistingBooksMarkedAsDetected() = withConnection { connection ->
        BOOK_LANGUAGE_MIGRATION_4_5.migrate(connection)

        assertEquals(1, connection.columns().count { it == "languageSetByUser" })
        assertEquals(0L, connection.flagFor("hash1"))
    }

    @Test
    fun runningTwiceKeepsOneColumn() = withConnection { connection ->
        BOOK_LANGUAGE_MIGRATION_4_5.migrate(connection)
        BOOK_LANGUAGE_MIGRATION_4_5.migrate(connection)

        assertEquals(1, connection.columns().count { it == "languageSetByUser" })
    }
}
