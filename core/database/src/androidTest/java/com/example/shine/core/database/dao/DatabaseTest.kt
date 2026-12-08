package com.example.shine.core.database.dao

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.shine.core.database.ShineDatabase
import org.junit.After
import org.junit.Before

internal abstract class DatabaseTest {

    protected lateinit var db: ShineDatabase
        private set

    @Before
    fun createDb() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(
            context,
            ShineDatabase::class.java,
        )
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun closeDb() {
        db.close()
    }
}
