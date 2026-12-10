package com.shoppingassistant.app

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.math.BigDecimal
import java.math.RoundingMode

data class ShoppingList(val id: Long, val name: String, val category: String, val inbox: Boolean = false)

data class ShoppingItem(
    val id: Long,
    val listId: Long,
    val name: String,
    val quantity: String = "",
    val unit: String = "",
    val category: String = "Other",
    val purchased: Boolean = false,
    val purchasedQuantity: String = "",
) {
    val targetAmount: BigDecimal? get() = parseDecimalAmount(quantity)
    val pickedAmount: BigDecimal? get() = parseDecimalAmount(purchasedQuantity)

    val isPartial: Boolean
        get() {
            if (purchased) return false
            val picked = pickedAmount ?: return false
            return picked > BigDecimal.ZERO
        }

    val remainingAmount: BigDecimal?
        get() {
            if (purchased) return BigDecimal.ZERO
            val target = targetAmount ?: return null
            val picked = pickedAmount ?: BigDecimal.ZERO
            val diff = target.subtract(picked)
            return if (diff > BigDecimal.ZERO) diff else BigDecimal.ZERO
        }

    val progressFraction: Float
        get() {
            if (purchased) return 1f
            val target = targetAmount ?: return 0f
            if (target <= BigDecimal.ZERO) return 0f
            val picked = pickedAmount ?: return 0f
            return (picked.toFloat() / target.toFloat()).coerceIn(0f, 1f)
        }
}

data class SavedShop(val id: Long, val name: String, val address: String, val capabilities: String)
data class ShoppingSnapshot(val lists: List<ShoppingList>, val items: List<ShoppingItem>, val shops: List<SavedShop>)

internal fun parseDecimalAmount(raw: String): BigDecimal? {
    val normalized = raw.trim().replace(',', '.')
    if (normalized.isEmpty()) return null
    return runCatching { BigDecimal(normalized) }.getOrNull()
}

internal fun formatDecimalAmount(value: BigDecimal): String {
    val scaled = value.setScale(3, RoundingMode.HALF_UP).stripTrailingZeros()
    return if (scaled.compareTo(BigDecimal.ZERO) == 0) "0" else scaled.toPlainString()
}

internal fun splitQuantityAndUnit(rawQuantity: String, selectedUnit: String): Pair<String, String> {
    val trimmed = rawQuantity.trim()
    if (selectedUnit.isNotBlank() || trimmed.isEmpty()) return trimmed to selectedUnit.trim()
    val match = Regex("^([0-9]+(?:[.,][0-9]+)?)\\s*([a-zA-Z]+)$").matchEntire(trimmed)
    return if (match != null) {
        match.groupValues[1].replace(',', '.') to match.groupValues[2]
    } else {
        trimmed to ""
    }
}

/** Small offline-first SQLite store. UI observes snapshots after each local transaction. */
class ShoppingStore(context: Context) : SQLiteOpenHelper(context, "shopping_assistant.db", null, 3) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE lists(id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL, category TEXT NOT NULL, inbox INTEGER NOT NULL DEFAULT 0)")
        db.execSQL("CREATE TABLE items(id INTEGER PRIMARY KEY AUTOINCREMENT, list_id INTEGER NOT NULL, name TEXT NOT NULL, quantity TEXT NOT NULL DEFAULT '', unit TEXT NOT NULL DEFAULT '', category TEXT NOT NULL DEFAULT 'Other', purchased INTEGER NOT NULL DEFAULT 0, purchased_qty TEXT NOT NULL DEFAULT '')")
        db.execSQL("CREATE TABLE shops(id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL, address TEXT NOT NULL DEFAULT '', capabilities TEXT NOT NULL DEFAULT '')")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE items ADD COLUMN purchased_qty TEXT NOT NULL DEFAULT ''")
        }
        if (oldVersion < 3) {
            val itemCount = db.rawQuery("SELECT COUNT(*) FROM items", null).use { it.moveToFirst(); it.getInt(0) }
            val shopCount = db.rawQuery("SELECT COUNT(*) FROM shops", null).use { it.moveToFirst(); it.getInt(0) }
            if (itemCount <= 5 && shopCount == 0) {
                db.execSQL("DELETE FROM items")
                db.execSQL("DELETE FROM lists")
                insertHeavyMockData(db)
            }
        }
    }

    fun seed() {
        writableDatabase.use { db ->
            val listCount = db.rawQuery("SELECT COUNT(*) FROM lists", null).use { it.moveToFirst(); it.getInt(0) }
            if (listCount > 0) return
            insertHeavyMockData(db)
        }
    }

    private fun insertHeavyMockData(db: SQLiteDatabase) {
        db.beginTransaction()
        try {
            fun insertList(name: String, category: String, inbox: Int = 0): Long {
                db.execSQL("INSERT INTO lists(name,category,inbox) VALUES(?,?,?)", arrayOf<Any>(name, category, inbox))
                return db.rawQuery("SELECT last_insert_rowid()", null).use { it.moveToFirst(); it.getLong(0) }
            }

            fun insertItem(
                listId: Long,
                name: String,
                qty: String = "",
                unit: String = "",
                category: String = "Other",
                purchased: Int = 0,
                pickedQty: String = "",
            ) {
                db.execSQL(
                    "INSERT INTO items(list_id,name,quantity,unit,category,purchased,purchased_qty) VALUES(?,?,?,?,?,?,?)",
                    arrayOf<Any>(listId, name, qty, unit, category, purchased, pickedQty),
                )
            }

            fun insertShop(name: String, address: String, capabilities: String) {
                db.execSQL(
                    "INSERT INTO shops(name,address,capabilities) VALUES(?,?,?)",
                    arrayOf<Any>(name, address, capabilities),
                )
            }

            val inboxId = insertList("Quick Inbox", "Inbox", inbox = 1)
            val marketId = insertList("Weekend market", "Produce")
            val pantryId = insertList("Weekly pantry & dairy", "Pantry")
            val homeId = insertList("Home & cleaning", "Household")
            val pharmacyId = insertList("Pharmacy & care", "Health")
            val dinnerId = insertList("Sunday dinner prep", "Hosting")

            // Quick Inbox
            insertItem(inboxId, "Roasted coffee beans", "500", "g", "Pantry")
            insertItem(inboxId, "AA batteries", "8", "pcs", "Household")
            insertItem(inboxId, "Dish soap", "750", "ml", "Household")
            insertItem(inboxId, "Paper towels", "4", "pack", "Household", purchased = 1, pickedQty = "4")
            insertItem(inboxId, "USB-C braided cable", "1", "pcs", "Tech")
            insertItem(inboxId, "Fresh mint leaves", "2", "bunch", "Produce")

            // Weekend market (includes partial quantities)
            insertItem(marketId, "Basmati rice", "2", "kg", "Pantry", purchased = 0, pickedQty = "1.7")
            insertItem(marketId, "Roma tomatoes", "1", "kg", "Produce")
            insertItem(marketId, "Red onions", "2.5", "kg", "Produce", purchased = 0, pickedQty = "1.5")
            insertItem(marketId, "Baby potatoes", "3", "kg", "Produce")
            insertItem(marketId, "Honeycrisp apples", "2", "kg", "Produce", purchased = 0, pickedQty = "0.8")
            insertItem(marketId, "Ripe bananas", "1", "dozen", "Produce", purchased = 1, pickedQty = "1")
            insertItem(marketId, "Baby spinach", "500", "g", "Produce")
            insertItem(marketId, "Hass avocados", "4", "pcs", "Produce")
            insertItem(marketId, "Lemons", "6", "pcs", "Produce", purchased = 1, pickedQty = "6")
            insertItem(marketId, "Garlic bulbs", "250", "g", "Produce")
            insertItem(marketId, "Fresh coriander", "2", "bunch", "Produce")
            insertItem(marketId, "Extra virgin olive oil", "1", "L", "Pantry", purchased = 1, pickedQty = "1")

            // Weekly pantry & dairy
            insertItem(pantryId, "Whole milk", "2", "L", "Dairy", purchased = 0, pickedQty = "1")
            insertItem(pantryId, "Greek yogurt", "500", "g", "Dairy")
            insertItem(pantryId, "Rolled oats", "1", "kg", "Pantry")
            insertItem(pantryId, "Free-range eggs", "12", "pcs", "Dairy", purchased = 1, pickedQty = "12")
            insertItem(pantryId, "Sourdough loaf", "2", "pcs", "Bakery")
            insertItem(pantryId, "Aged cheddar", "400", "g", "Dairy")
            insertItem(pantryId, "Wildflower honey", "500", "g", "Pantry")
            insertItem(pantryId, "Bronze-die pasta", "1.5", "kg", "Pantry", purchased = 0, pickedQty = "0.5")
            insertItem(pantryId, "Raw almonds", "500", "g", "Snacks")
            insertItem(pantryId, "Crunchy peanut butter", "1", "jar", "Pantry")

            // Home & cleaning
            insertItem(homeId, "Laundry detergent", "3", "L", "Household", purchased = 0, pickedQty = "1.5")
            insertItem(homeId, "Compostable trash bags", "2", "pack", "Household")
            insertItem(homeId, "Cellulose sponges", "4", "pcs", "Household", purchased = 1, pickedQty = "4")
            insertItem(homeId, "Glass cleaner", "750", "ml", "Household")
            insertItem(homeId, "Microfiber cloths", "1", "pack", "Household")
            insertItem(homeId, "Foaming hand soap", "500", "ml", "Household")
            insertItem(homeId, "Dishwasher tablets", "1", "box", "Household")

            // Pharmacy & care
            insertItem(pharmacyId, "Vitamin D3 drops", "1", "bottle", "Health")
            insertItem(pharmacyId, "Fabric bandages", "1", "box", "Health")
            insertItem(pharmacyId, "Mineral sunscreen SPF 50", "200", "ml", "Care")
            insertItem(pharmacyId, "Fluoride toothpaste", "2", "pcs", "Care", purchased = 1, pickedQty = "2")
            insertItem(pharmacyId, "Ibuprofen 200mg", "1", "pack", "Health")
            insertItem(pharmacyId, "Beeswax lip balm", "2", "pcs", "Care")

            // Sunday dinner prep
            insertItem(dinnerId, "Wild salmon fillets", "1.2", "kg", "Seafood", purchased = 0, pickedQty = "0.6")
            insertItem(dinnerId, "Green asparagus", "500", "g", "Produce")
            insertItem(dinnerId, "Parmigiano Reggiano", "250", "g", "Dairy")
            insertItem(dinnerId, "Heavy cream", "500", "ml", "Dairy")
            insertItem(dinnerId, "Sparkling water", "6", "pcs", "Beverages", purchased = 1, pickedQty = "6")
            insertItem(dinnerId, "Crusty baguette", "2", "pcs", "Bakery")
            insertItem(dinnerId, "70% dark chocolate", "200", "g", "Snacks")
            insertItem(dinnerId, "Vanilla bean gelato", "1", "L", "Frozen")

            // Saved shops
            insertShop("Green Valley Farmers Market", "14 Oak Street", "Produce, Bakery, Organic")
            insertShop("Metro Superstore", "220 Market Ave", "Groceries, Pantry, Household")
            insertShop("City Pharmacy & Care", "88 Main Blvd", "Health, Personal Care")
            insertShop("Artisan Bakehouse", "5 Elm Lane", "Sourdough, Pastries, Coffee")
            insertShop("Harbor Fresh Seafood", "Pier 3", "Fish, Shellfish, Poultry")
            insertShop("Corner Express", "12 Maple Rd", "Dairy, Beverages, Essentials")

            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun snapshot(): ShoppingSnapshot {
        val db = readableDatabase
        val lists = buildList {
            db.rawQuery("SELECT id,name,category,inbox FROM lists ORDER BY id", null).use { c ->
                while (c.moveToNext()) add(ShoppingList(c.getLong(0), c.getString(1), c.getString(2), c.getInt(3) == 1))
            }
        }
        val items = buildList {
            db.rawQuery("SELECT id,list_id,name,quantity,unit,category,purchased,purchased_qty FROM items ORDER BY id DESC", null).use { c ->
                while (c.moveToNext()) {
                    add(
                        ShoppingItem(
                            id = c.getLong(0),
                            listId = c.getLong(1),
                            name = c.getString(2),
                            quantity = c.getString(3),
                            unit = c.getString(4),
                            category = c.getString(5),
                            purchased = c.getInt(6) == 1,
                            purchasedQuantity = c.getString(7),
                        ),
                    )
                }
            }
        }
        val shops = buildList {
            db.rawQuery("SELECT id,name,address,capabilities FROM shops ORDER BY id DESC", null).use { c ->
                while (c.moveToNext()) add(SavedShop(c.getLong(0), c.getString(1), c.getString(2), c.getString(3)))
            }
        }
        return ShoppingSnapshot(lists, items, shops)
    }

    fun addList(name: String, category: String = "General") {
        writableDatabase.execSQL("INSERT INTO lists(name,category,inbox) VALUES(?,?,0)", arrayOf(name, category))
    }

    fun addItem(name: String, listId: Long, quantity: String = "", unit: String = "") {
        writableDatabase.execSQL(
            "INSERT INTO items(list_id,name,quantity,unit,purchased_qty) VALUES(?,?,?,?,'')",
            arrayOf<Any>(listId, name, quantity, unit),
        )
    }

    fun toggleItem(id: Long, purchased: Boolean) {
        if (purchased) {
            writableDatabase.execSQL(
                "UPDATE items SET purchased=1, purchased_qty=quantity WHERE id=?",
                arrayOf<Any>(id),
            )
        } else {
            writableDatabase.execSQL(
                "UPDATE items SET purchased=0, purchased_qty='' WHERE id=?",
                arrayOf<Any>(id),
            )
        }
    }

    fun updatePurchaseProgress(id: Long, pickedQuantity: String, purchased: Boolean) {
        writableDatabase.execSQL(
            "UPDATE items SET purchased=?, purchased_qty=? WHERE id=?",
            arrayOf<Any>(if (purchased) 1 else 0, pickedQuantity, id),
        )
    }

    fun deleteItem(id: Long) { writableDatabase.execSQL("DELETE FROM items WHERE id=?", arrayOf(id)) }

    fun deleteList(id: Long) {
        writableDatabase.use { db ->
            db.beginTransaction()
            try {
                db.execSQL("DELETE FROM items WHERE list_id=?", arrayOf(id))
                db.execSQL("DELETE FROM lists WHERE id=? AND inbox=0", arrayOf(id))
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        }
    }

    fun addShop(name: String, address: String, capabilities: String) {
        writableDatabase.execSQL("INSERT INTO shops(name,address,capabilities) VALUES(?,?,?)", arrayOf(name, address, capabilities))
    }

    fun deleteShop(id: Long) {
        writableDatabase.execSQL("DELETE FROM shops WHERE id=?", arrayOf(id))
    }
}
