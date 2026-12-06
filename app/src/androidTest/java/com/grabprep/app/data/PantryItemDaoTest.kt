package com.grabprep.app.data

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PantryItemDaoTest {
    private lateinit var db: GrabPrepDatabase
    private lateinit var repository: PantryRepository

    @Before
    fun setUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        db = Room.inMemoryDatabaseBuilder(context, GrabPrepDatabase::class.java).build()
        repository = PantryRepository(db.pantryItemDao())
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun addedItemsComeBackSortedAndDeduplicated() = runTest {
        repository.add("rice")
        repository.add("Eggs")
        repository.add("EGGS") // same food, different case: ignored

        assertEquals(listOf("Eggs", "rice"), repository.items.first().map { it.name })
    }

    @Test
    fun ranOutFoodsComeBackWhenAddedAgain() = runTest {
        repository.add("milk")
        val milk = repository.items.first().single()
        repository.setRanOut(milk, true)
        assertEquals(true, repository.items.first().single().ranOut)
        repository.add("Milk")
        assertEquals(false, repository.items.first().single().ranOut)
    }
}
