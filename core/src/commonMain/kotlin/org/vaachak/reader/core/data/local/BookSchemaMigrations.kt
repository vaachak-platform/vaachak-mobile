package org.vaachak.reader.core.data.local

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

internal const val BOOK_LANGUAGE_SET_BY_USER_COLUMN = "languageSetByUser"

/**
 * Records whether a book's language was chosen by the reader, so detection never overrides it.
 * Skips the column when it already exists, so a partly upgraded database still opens.
 */
val BOOK_LANGUAGE_MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(connection: SQLiteConnection) {
        if (connection.hasColumn("books", BOOK_LANGUAGE_SET_BY_USER_COLUMN)) return
        connection.execSQL(
            "ALTER TABLE books ADD COLUMN $BOOK_LANGUAGE_SET_BY_USER_COLUMN INTEGER NOT NULL DEFAULT 0"
        )
    }
}

private fun SQLiteConnection.hasColumn(table: String, column: String): Boolean =
    prepare("PRAGMA table_info($table)").use { statement ->
        var found = false
        while (!found && statement.step()) {
            found = statement.getText(1) == column
        }
        found
    }
