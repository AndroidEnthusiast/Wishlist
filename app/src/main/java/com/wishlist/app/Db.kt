package com.wishlist.app

import android.content.Context
import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase

/*
 * The database on the phone (ROADMAP Stage 2, Room = Android's own SQLite library). 2.165 made the tables, 2.166
 * copied the data in as a rehearsal, and since 2.167 your lists and wishes are read from here (ListStore.kt); the
 * settings store is still written as the fallback until the owner's OK (S2.5).
 *
 * One row per thing instead of one big text per list: a wish is a row of `wishes` (a wish copied into another list is
 * a second row with the same id), so saving one wish never rewrites a whole list, and a save is all or nothing.
 */

/** One of your own wishlists. `photos` (the names of pictures already online) stays a JSON list: free-form. */
@Entity(tableName = "lists")
data class ListRow(
    @PrimaryKey val id: String,
    val name: String,
    val about: String,
    val code: String?,
    val token: String?,
    val photos: String,
    val position: Int
)

/** Every field of a [Wish] except its id: shared by [WishRow] and [BinRow]. */
data class WishCols(
    val url: String,
    val title: String,
    val desc: String,
    val image: String,
    val price: Double?,
    @ColumnInfo(name = "old_price") val oldPrice: Double?,
    val currency: String,
    val category: String,
    val got: Boolean,
    val star: Boolean,
    val note: String,
    val size: String,
    @ColumnInfo(name = "by_name") val by: String,
    val bin: Long,
    @ColumnInfo(name = "bin_by") val binBy: String,
    val checked: Long,
    val priv: Boolean,
    val qty: Int,
    val exact: String,
    val recv: Long,
    /** What you paid ("Mark as bought", 1 December 2026); null when not bought. Added in database version 4. */
    val paid: Double? = null,
    /** Sold out since (ms), 0 when not (Wish.sold, 6 December 2026). Added in database version 5. */
    @ColumnInfo(defaultValue = "0") val sold: Long = 0L,
    /** Bought by the owner themselves (Wish.self, 6 December 2026). Added in database version 6. */
    @ColumnInfo(defaultValue = "0") val self: Boolean = false,
    /** What the shop says about the product (Wish.about, 6 December 2026). Added in database version 7. */
    @ColumnInfo(defaultValue = "''") val about: String = ""
)

/** A wish on one of your lists, in its place on that list. Deleting a list deletes its wishes. */
@Entity(
    tableName = "wishes",
    primaryKeys = ["list_id", "id"],
    foreignKeys = [ForeignKey(entity = ListRow::class, parentColumns = ["id"], childColumns = ["list_id"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("list_id"), Index("id")]
)
data class WishRow(
    @ColumnInfo(name = "list_id") val listId: String,
    val id: Long,
    val position: Int,
    @Embedded val w: WishCols
)

/** A wish in the bin (Bin.kt), with the list it came from; that list may be gone already, so no link to it. */
@Entity(tableName = "bin", primaryKeys = ["list_id", "id"])
data class BinRow(
    @ColumnInfo(name = "list_id") val listId: String,
    val id: Long,
    val position: Int,
    @Embedded val w: WishCols
)

/** One category; the same set for all your own lists (owner, 2.95). */
@Entity(tableName = "categories")
data class CategoryRow(@PrimaryKey val name: String, val position: Int)

/** One point of a wish's price history (History.kt): when (seconds) and the price. */
@Entity(tableName = "price_points", primaryKeys = ["wish_id", "at"])
data class PricePointRow(@ColumnInfo(name = "wish_id") val wishId: Long, val at: Long, val price: Double)

/** A friend's list saved from a link or code (Repo.friends). */
@Entity(tableName = "friend_lists")
data class FriendListRow(@PrimaryKey val code: String, val name: String, val position: Int)

/** A line on the Notifications page (Notifications.kt, [PriceNote]). */
@Entity(tableName = "notifications")
data class NoteRow(
    @PrimaryKey(autoGenerate = true) val row: Long = 0,
    @ColumnInfo(name = "wish_id") val wishId: Long,
    @ColumnInfo(name = "list_key") val listKey: String,
    val title: String,
    val image: String,
    val pct: Double,
    val time: Long,
    val read: Boolean,
    val kind: String,
    val amount: Double,
    val currency: String,
    val position: Int
)

/**
 * What the price check knows about one wish of your own (PriceWatch.kt, 2.178): the price the shop's page was last
 * believed to show, so one odd reading never changes a wish. Only on this phone, never online and not in Export: when
 * a row is lost, the next check quietly starts again.
 */
@Entity(tableName = "price_watch")
data class PriceWatchRow(
    @PrimaryKey @ColumnInfo(name = "wish_id") val wishId: Long,
    /** The link the readings belong to (another link starts again). */
    val url: String,
    /** The price the shop's page was last believed to show; null until two readings agreed. */
    val read: Double?,
    /** The currency the page named with it ("" when it named none). */
    val cur: String,
    /** The wish's own price when the check last looked: a different one now was typed in by hand since. */
    val own: Double?,
    /** The price on the wish was typed in by the person (since 9 December 2026 only a note: the shop's price always wins). */
    val typed: Boolean,
    /** A different reading that waits for a second reading to agree. */
    val cand: Double?,
    /** When the shop's page was last read (milliseconds; 0 = never). */
    @ColumnInfo(name = "ok_at") val okAt: Long,
    /** Since when reading the page keeps failing (milliseconds; 0 = it works). */
    @ColumnInfo(name = "fail_since") val failSince: Long,
    /**
     * Where on the page [read] was found (Meta.src: "data", "tags", "shown", …; "" = not known yet, notes from before
     * 2.282). Owner, 23 November 2026: a reading from another place never counts as a price change.
     */
    @ColumnInfo(name = "src", defaultValue = "") val src: String = "",
    /**
     * Sold out (owner, 30 November 2026; [StockWatch]): a stock reading that differs from the wish and waits for a
     * second one to agree: 1 = sold out, 0 = can be bought, null = none waiting. Added in database version 5.
     */
    @ColumnInfo(name = "stock_cand") val stockCand: Int? = null,
    /** When "Back in stock" was last told for this wish (ms; at most once a week, owner 6 December 2026). Version 5. */
    @ColumnInfo(name = "back_at", defaultValue = "0") val backAt: Long = 0L
)

/** Small facts about the database itself, such as when the data was moved in and how much (S2.3). */
@Entity(tableName = "meta")
data class MetaRow(@PrimaryKey val key: String, val value: String)

fun Wish.cols() = WishCols(
    url, title, desc, image, price, oldPrice, currency, category, got, star, note, size, by, bin, binBy, checked, priv,
    qty, exact, recv, paid, sold, self, about
)

// Old notes are let go (owner, 6 December 2026): never read back; the columns stay (Rule 9).
fun WishCols.toWish(id: Long) = Wish(
    id, url, title, "", image, price, oldPrice, currency, category, got, star, "", size, by, bin, binBy, checked,
    priv, qty, exact, recv, paid, sold, self, about
)

fun PriceNote.toRow(position: Int) = NoteRow(
    wishId = wishId, listKey = listKey, title = title, image = image, pct = pct, time = time, read = read, kind = kind,
    amount = amount, currency = currency, position = position
)

fun NoteRow.toNote() = PriceNote(wishId, listKey, title, image, pct, time, read, kind, amount, currency)

@Dao
interface WishlistDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE) fun putLists(rows: List<ListRow>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) fun putWishes(rows: List<WishRow>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) fun putBin(rows: List<BinRow>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) fun putCategories(rows: List<CategoryRow>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) fun putPricePoints(rows: List<PricePointRow>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) fun putFriendLists(rows: List<FriendListRow>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) fun putNotes(rows: List<NoteRow>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) fun putMeta(row: MetaRow)
    @Insert(onConflict = OnConflictStrategy.REPLACE) fun putWatch(row: PriceWatchRow)

    @Query("SELECT * FROM lists ORDER BY position") fun lists(): List<ListRow>
    @Query("SELECT * FROM wishes WHERE list_id = :listId ORDER BY position") fun wishes(listId: String): List<WishRow>
    @Query("SELECT * FROM bin ORDER BY position") fun bin(): List<BinRow>
    @Query("SELECT * FROM categories ORDER BY position") fun categories(): List<CategoryRow>
    @Query("SELECT * FROM price_points WHERE wish_id = :wishId ORDER BY at") fun pricePoints(wishId: Long): List<PricePointRow>
    @Query("SELECT * FROM price_points ORDER BY wish_id, at") fun allPricePoints(): List<PricePointRow>
    @Query("SELECT * FROM friend_lists ORDER BY position") fun friendLists(): List<FriendListRow>
    @Query("SELECT * FROM notifications ORDER BY position") fun notes(): List<NoteRow>
    @Query("SELECT value FROM meta WHERE `key` = :key") fun meta(key: String): String?
    @Query("DELETE FROM meta WHERE `key` = :key") fun deleteMeta(key: String)
    @Query("SELECT * FROM price_watch WHERE wish_id = :wishId") fun watch(wishId: Long): PriceWatchRow?
    @Query("SELECT wish_id FROM price_watch") fun watchIds(): List<Long>
    @Query("DELETE FROM price_watch WHERE wish_id = :wishId") fun deleteWatch(wishId: Long)

    @Query("SELECT COUNT(*) FROM lists") fun countLists(): Int
    @Query("SELECT COUNT(*) FROM wishes") fun countWishes(): Int
    @Query("SELECT COUNT(*) FROM bin") fun countBin(): Int
    @Query("SELECT COUNT(*) FROM price_points") fun countPricePoints(): Int

    @Query("DELETE FROM lists WHERE id = :id") fun deleteList(id: String)
    @Query("DELETE FROM wishes WHERE list_id = :listId AND id = :id") fun deleteWish(listId: String, id: Long)
    @Query("DELETE FROM bin WHERE list_id = :listId AND id = :id") fun deleteBinRow(listId: String, id: Long)
    @Query("DELETE FROM price_points WHERE wish_id = :wishId AND at = :at") fun deletePricePoint(wishId: Long, at: Long)

    @Query("DELETE FROM wishes") fun clearWishes()
    @Query("DELETE FROM lists") fun clearLists()
    @Query("DELETE FROM bin") fun clearBin()
    @Query("DELETE FROM categories") fun clearCategories()
    @Query("DELETE FROM price_points") fun clearPricePoints()
    @Query("DELETE FROM friend_lists") fun clearFriendLists()
    @Query("DELETE FROM notifications") fun clearNotes()
    @Query("DELETE FROM meta") fun clearMeta()

    /** Empties every table except `meta` (inside the caller's transaction). */
    fun clearData() {
        clearWishes(); clearLists(); clearBin(); clearCategories(); clearPricePoints(); clearFriendLists(); clearNotes()
    }
}

@Database(
    entities = [
        ListRow::class, WishRow::class, BinRow::class, CategoryRow::class, PricePointRow::class,
        FriendListRow::class, NoteRow::class, MetaRow::class, PriceWatchRow::class
    ],
    version = 7,
    exportSchema = true
)
abstract class WishlistDb : RoomDatabase() {
    abstract fun dao(): WishlistDao

    companion object {
        @Volatile private var db: WishlistDb? = null

        /** For the checks: a new pretend phone gets its own database file. */
        internal fun reset() { db?.close(); db = null }

        /** The app's one database, "wishlist.db" in the app's own folder. */
        fun get(c: Context): WishlistDb = db ?: synchronized(this) {
            db ?: Room.databaseBuilder(c.applicationContext, WishlistDb::class.java, "wishlist.db")
                .addMigrations(*MIGRATIONS).build().also { db = it }
        }

        /**
         * How a phone with an older database gets the newest one, a step per version. Rules (ROADMAP "Data is
         * sacred"): a step only adds (a table, a column with a default), never drops or rewrites what is there; every
         * step is run by DbMigrationTest on a database made from the saved layout in app/schemas, with data in it.
         * Never add fallbackToDestructiveMigration: it would empty the database.
         */
        internal val MIGRATIONS = arrayOf<androidx.room.migration.Migration>(
            // 2 (2.178): the price check's own notes per wish (PriceWatchRow).
            object : androidx.room.migration.Migration(1, 2) {
                override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                    db.execSQL(
                        "CREATE TABLE IF NOT EXISTS `price_watch` (`wish_id` INTEGER NOT NULL, `url` TEXT NOT NULL, " +
                            "`read` REAL, `cur` TEXT NOT NULL, `own` REAL, `typed` INTEGER NOT NULL, `cand` REAL, " +
                            "`ok_at` INTEGER NOT NULL, `fail_since` INTEGER NOT NULL, PRIMARY KEY(`wish_id`))"
                    )
                }
            },
            // 3 (2.282, owner 23 November 2026): where on the page the believed price was read ("same place on the page").
            object : androidx.room.migration.Migration(2, 3) {
                override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                    db.execSQL("ALTER TABLE `price_watch` ADD COLUMN `src` TEXT NOT NULL DEFAULT ''")
                }
            },
            // 4 (owner, 1 December 2026, "Mark as bought"): what you paid, on wishes and in the bin (empty for all).
            object : androidx.room.migration.Migration(3, 4) {
                override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                    db.execSQL("ALTER TABLE `wishes` ADD COLUMN `paid` REAL")
                    db.execSQL("ALTER TABLE `bin` ADD COLUMN `paid` REAL")
                }
            },
            // 5 (owner, 6 December 2026, "Sold out / back in stock"): sold out since, on wishes and in the bin (0 for
            // all), and the price check's notes on stock (a reading waiting for a second, when "Back in stock" was told).
            object : androidx.room.migration.Migration(4, 5) {
                override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                    db.execSQL("ALTER TABLE `wishes` ADD COLUMN `sold` INTEGER NOT NULL DEFAULT 0")
                    db.execSQL("ALTER TABLE `bin` ADD COLUMN `sold` INTEGER NOT NULL DEFAULT 0")
                    db.execSQL("ALTER TABLE `price_watch` ADD COLUMN `stock_cand` INTEGER")
                    db.execSQL("ALTER TABLE `price_watch` ADD COLUMN `back_at` INTEGER NOT NULL DEFAULT 0")
                }
            },
            // 6 (owner, 6 December 2026, "Shopping list"): bought by the owner themselves, on wishes and in the bin. The
            // wishes bought before (with what was paid) are marked too.
            object : androidx.room.migration.Migration(5, 6) {
                override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                    db.execSQL("ALTER TABLE `wishes` ADD COLUMN `self` INTEGER NOT NULL DEFAULT 0")
                    db.execSQL("ALTER TABLE `bin` ADD COLUMN `self` INTEGER NOT NULL DEFAULT 0")
                    db.execSQL("UPDATE `bin` SET `self` = 1 WHERE `paid` IS NOT NULL AND `recv` > 0")
                }
            },
            // 7 (owner, 6 December 2026, the deep dive): what the shop says about the product, on wishes and in the bin.
            object : androidx.room.migration.Migration(6, 7) {
                override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                    db.execSQL("ALTER TABLE `wishes` ADD COLUMN `about` TEXT NOT NULL DEFAULT ''")
                    db.execSQL("ALTER TABLE `bin` ADD COLUMN `about` TEXT NOT NULL DEFAULT ''")
                }
            }
        )
    }
}
