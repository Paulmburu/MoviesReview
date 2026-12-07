package tk.paulmburu.moviesreview

import android.content.Context
import android.os.Bundle
import androidx.test.runner.AndroidJUnitRunner

class LegacyCacheInstrumentation : AndroidJUnitRunner() {
    private lateinit var mode: String

    override fun onCreate(arguments: Bundle) {
        mode = arguments.getString("mode") ?: "tests"
        super.onCreate(arguments)
    }

    override fun onStart() {
        if (mode == "tests") {
            super.onStart()
            return
        }
        val result = Bundle()
        try {
            val expectedVersion = if (mode == "seed") 2 else 3
            result.putString("dataDir", targetContext.dataDir.absolutePath)
            result.putString("databases", targetContext.databaseList().joinToString())
            targetContext.openOrCreateDatabase("movies", Context.MODE_PRIVATE, null).use { db ->
                result.putString("dbPath", db.path)
                check(db.version == expectedVersion) { "Unexpected DB version ${db.version}" }
                if (mode == "seed") {
                    db.execSQL("INSERT OR REPLACE INTO popularmovies VALUES ('Legacy Popular Marker', 'Upgrade probe', '2020-01-01', '7.0', NULL, 'en')")
                    db.execSQL("INSERT OR REPLACE INTO upcomingmovies VALUES ('Legacy Upcoming Marker', 'Upgrade probe', '2020-01-02', '8.0', NULL, 'en')")
                }
                listOf("popularmovies" to "Legacy Popular Marker", "upcomingmovies" to "Legacy Upcoming Marker").forEach { (table, title) ->
                    db.rawQuery("SELECT COUNT(*) FROM $table WHERE title = ?", arrayOf(title)).use { rows ->
                        check(rows.moveToFirst() && rows.getInt(0) == 1) { "Missing $title" }
                    }
                }
            }
            result.putString("cache", "both marker rows present; mode=$mode; schema=$expectedVersion")
            finish(0, result)
        } catch (error: Throwable) {
            result.putString("error", error.toString())
            finish(1, result)
        }
    }
}
