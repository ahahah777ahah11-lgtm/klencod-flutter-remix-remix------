package com.example.data.importer

import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import com.example.data.db.AppDatabase
import com.example.data.model.Customer
import com.example.data.model.Transaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ImportResult(
    val isSuccess: Boolean,
    val customersImported: Int = 0,
    val transactionsImported: Int = 0,
    val totalDebtAmount: Double = 0.0,
    val totalPaidAmount: Double = 0.0,
    val sourceTables: List<String> = emptyList(),
    val message: String
)

class AccountingDbImporter(
    private val context: Context,
    private val database: AppDatabase
) {
    private val customerDao = database.customerDao()
    private val transactionDao = database.transactionDao()

    /**
     * Imports SQLite database file (.db, .sqlite) from "دفتر الحسابات" or any ledger backup.
     * Supports both our own schema and third-party accounting applications.
     */
    suspend fun importFromUri(uri: Uri, mergeMode: Boolean = true): ImportResult = withContext(Dispatchers.IO) {
        val tempFile = File(context.cacheDir, "temp_import_daftar_${System.currentTimeMillis()}.db")
        try {
            // 1. Copy incoming stream to temporary file
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(tempFile).use { output ->
                    input.copyTo(output)
                }
            } ?: return@withContext ImportResult(
                isSuccess = false,
                message = "تعذر فتح ملف قاعدة البيانات المحدد. يرجى التأكد من صلاحيات الملف."
            )

            if (!tempFile.exists() || tempFile.length() < 100) {
                return@withContext ImportResult(
                    isSuccess = false,
                    message = "الملف المحدد فارغ أو ليس ملف قاعدة بيانات صالح."
                )
            }

            // 2. Open SQLite Database in read-only mode
            val sqliteDb: SQLiteDatabase = try {
                SQLiteDatabase.openDatabase(tempFile.absolutePath, null, SQLiteDatabase.OPEN_READONLY)
            } catch (e: Exception) {
                return@withContext ImportResult(
                    isSuccess = false,
                    message = "فشل في قراءة ملف SQLite: ${e.localizedMessage ?: "تنسيق غير مدعوم"}"
                )
            }

            try {
                // 3. Inspect existing tables in the imported DB
                val tableNames = mutableListOf<String>()
                sqliteDb.rawQuery(
                    "SELECT name FROM sqlite_master WHERE type='table' AND name NOT LIKE 'sqlite_%' AND name NOT LIKE 'android_%' AND name NOT LIKE 'room_%'",
                    null
                ).use { cursor ->
                    while (cursor.moveToNext()) {
                        tableNames.add(cursor.getString(0))
                    }
                }

                if (tableNames.isEmpty()) {
                    return@withContext ImportResult(
                        isSuccess = false,
                        message = "لم يتم العثور على جداول بيانات داخل ملف قاعدة البيانات."
                    )
                }

                // 4. If mergeMode is false, clear local database first
                if (!mergeMode) {
                    transactionDao.clearAll()
                    customerDao.clearAll()
                }

                // 5. Check if it's our direct schema: "customers" and "transactions"
                val hasOurCustomers = tableNames.any { it.equals("customers", ignoreCase = true) }
                val hasOurTxns = tableNames.any { it.equals("transactions", ignoreCase = true) }

                if (hasOurCustomers) {
                    return@withContext importDirectSchema(sqliteDb, hasOurTxns, tableNames)
                } else {
                    // Try to detect and import from third-party "دفتر الحسابات" schema
                    return@withContext importGenericAccountingSchema(sqliteDb, tableNames)
                }

            } finally {
                sqliteDb.close()
            }

        } catch (e: Exception) {
            return@withContext ImportResult(
                isSuccess = false,
                message = "حدث خطأ غير متوقع أثناء استيراد البيانات: ${e.message}"
            )
        } finally {
            if (tempFile.exists()) {
                tempFile.delete()
            }
        }
    }

    /**
     * Imports from a database matching our internal entity schema.
     */
    private suspend fun importDirectSchema(
        db: SQLiteDatabase,
        hasTxns: Boolean,
        allTables: List<String>
    ): ImportResult {
        var importedCustCount = 0
        var importedTxnCount = 0
        var totalDebt = 0.0
        var totalPaid = 0.0

        // Map old imported customer ID -> new Room customer ID
        val idMapping = mutableMapOf<Long, Long>()

        // Import customers
        db.rawQuery("SELECT * FROM customers", null).use { cursor ->
            val idCol = cursor.getColumnIndex("id")
            val nameCol = cursor.getColumnIndex("name")
            val phoneCol = cursor.getColumnIndex("phone")
            val addressCol = cursor.getColumnIndex("address")
            val notesCol = cursor.getColumnIndex("notes")
            val limitCol = cursor.getColumnIndex("creditLimit")
            val createdCol = cursor.getColumnIndex("createdAt")

            while (cursor.moveToNext()) {
                val oldId = if (idCol >= 0) cursor.getLong(idCol) else 0L
                val name = if (nameCol >= 0) cursor.getString(nameCol) ?: "عميل" else "عميل"
                val phone = if (phoneCol >= 0) cursor.getString(phoneCol) ?: "" else ""
                val address = if (addressCol >= 0) cursor.getString(addressCol) ?: "" else ""
                val notes = if (notesCol >= 0) cursor.getString(notesCol) ?: "" else ""
                val creditLimit = if (limitCol >= 0 && !cursor.isNull(limitCol)) cursor.getDouble(limitCol) else 0.0
                val createdAt = if (createdCol >= 0 && !cursor.isNull(createdCol)) cursor.getLong(createdCol) else System.currentTimeMillis()

                val newId = customerDao.insertCustomer(
                    Customer(
                        name = name.ifBlank { "عميل غير مسمى" },
                        phone = phone,
                        address = address,
                        notes = notes,
                        creditLimit = creditLimit,
                        createdAt = createdAt
                    )
                )
                if (oldId != 0L) {
                    idMapping[oldId] = newId
                }
                importedCustCount++
            }
        }

        // Import transactions if table exists
        if (hasTxns) {
            db.rawQuery("SELECT * FROM transactions", null).use { cursor ->
                val custIdCol = cursor.getColumnIndex("customerId")
                val typeCol = cursor.getColumnIndex("type")
                val amtCol = cursor.getColumnIndex("amount")
                val dateCol = cursor.getColumnIndex("date")
                val catCol = cursor.getColumnIndex("category")
                val invCol = cursor.getColumnIndex("invoiceNumber")
                val methodCol = cursor.getColumnIndex("paymentMethod")
                val noteCol = cursor.getColumnIndex("note")
                val dueCol = cursor.getColumnIndex("dueDate")

                while (cursor.moveToNext()) {
                    val oldCustId = if (custIdCol >= 0) cursor.getLong(custIdCol) else 0L
                    val targetCustId = idMapping[oldCustId] ?: oldCustId

                    if (targetCustId > 0) {
                        val type = if (typeCol >= 0) cursor.getString(typeCol) ?: "DEBT" else "DEBT"
                        val amount = if (amtCol >= 0) cursor.getDouble(amtCol) else 0.0
                        val date = if (dateCol >= 0) cursor.getLong(dateCol) else System.currentTimeMillis()
                        val category = if (catCol >= 0) cursor.getString(catCol) ?: "" else ""
                        val invNo = if (invCol >= 0) cursor.getString(invCol) ?: "" else ""
                        val method = if (methodCol >= 0) cursor.getString(methodCol) ?: "" else ""
                        val note = if (noteCol >= 0) cursor.getString(noteCol) ?: "" else ""
                        val dueDate = if (dueCol >= 0 && !cursor.isNull(dueCol)) cursor.getLong(dueCol) else null

                        transactionDao.insertTransaction(
                            Transaction(
                                customerId = targetCustId,
                                type = if (type.contains("PAY", true) || type.contains("سداد")) "PAYMENT" else "DEBT",
                                amount = amount,
                                category = category.ifBlank { if (type == "PAYMENT") "سداد دفعة" else "دين مسجل" },
                                invoiceNumber = invNo,
                                paymentMethod = method.ifBlank { "نقداً" },
                                date = date,
                                note = note,
                                dueDate = dueDate
                            )
                        )
                        if (type.contains("PAY", true) || type.contains("سداد")) {
                            totalPaid += amount
                        } else {
                            totalDebt += amount
                        }
                        importedTxnCount++
                    }
                }
            }
        }

        return ImportResult(
            isSuccess = true,
            customersImported = importedCustCount,
            transactionsImported = importedTxnCount,
            totalDebtAmount = totalDebt,
            totalPaidAmount = totalPaid,
            sourceTables = allTables,
            message = "تم استيراد $importedCustCount عميل و $importedTxnCount عملية بنجاح من قاعدة البيانات."
        )
    }

    /**
     * Imports from various Arabic "دفتر الحسابات" / "Daftari" / "كشكول" applications
     * by dynamically mapping customer and transaction tables and columns.
     */
    private suspend fun importGenericAccountingSchema(
        db: SQLiteDatabase,
        allTables: List<String>
    ): ImportResult {
        // Find best matching customer/account table
        val customerTable = allTables.firstOrNull { tableName ->
            tableName.contains(Regex("(customer|client|account|debtor|party|person|عميل|عملاء|حساب|طرف|دفتر)", RegexOption.IGNORE_CASE))
        } ?: allTables.firstOrNull { tableName ->
            hasColumns(db, tableName, listOf("name", "phone")) || hasColumns(db, tableName, listOf("الاسم", "الهاتف"))
        }

        if (customerTable == null) {
            return ImportResult(
                isSuccess = false,
                sourceTables = allTables,
                message = "تعذر تحديد جدول العملاء أو الحسابات في ملف قاعدة البيانات. الجداول المتاحة: ${allTables.joinToString()}"
            )
        }

        // Map columns for customer table
        val customerColumns = getColumnNames(db, customerTable)
        val nameColName = customerColumns.firstOrNull { it.matches(Regex(".*(name|title|اسم|عميل|طرف|حساب).*", RegexOption.IGNORE_CASE)) } ?: customerColumns.firstOrNull() ?: "name"
        val phoneColName = customerColumns.firstOrNull { it.matches(Regex(".*(phone|mobile|tel|هاتف|جوال|تلفون).*", RegexOption.IGNORE_CASE)) }
        val addressColName = customerColumns.firstOrNull { it.matches(Regex(".*(address|city|loc|عنوان|سكن|منطقة).*", RegexOption.IGNORE_CASE)) }
        val notesColName = customerColumns.firstOrNull { it.matches(Regex(".*(note|desc|detail|بيان|ملاحظ).*", RegexOption.IGNORE_CASE)) }
        val limitColName = customerColumns.firstOrNull { it.matches(Regex(".*(limit|سقف|حد).*", RegexOption.IGNORE_CASE)) }
        val balanceColName = customerColumns.firstOrNull { it.matches(Regex(".*(balance|total|amount|رصيد|مبلغ|دين).*", RegexOption.IGNORE_CASE)) }
        val idColName = customerColumns.firstOrNull { it.matches(Regex(".*(id|_id|acc_id|cust_id|رقم).*", RegexOption.IGNORE_CASE)) }

        val idMapping = mutableMapOf<Long, Long>()
        var importedCustCount = 0
        var generatedOpeningTxns = 0
        var totalDebt = 0.0

        db.rawQuery("SELECT * FROM \"$customerTable\"", null).use { cursor ->
            val nameIdx = cursor.getColumnIndex(nameColName)
            val phoneIdx = phoneColName?.let { cursor.getColumnIndex(it) } ?: -1
            val addressIdx = addressColName?.let { cursor.getColumnIndex(it) } ?: -1
            val notesIdx = notesColName?.let { cursor.getColumnIndex(it) } ?: -1
            val limitIdx = limitColName?.let { cursor.getColumnIndex(it) } ?: -1
            val balanceIdx = balanceColName?.let { cursor.getColumnIndex(it) } ?: -1
            val idIdx = idColName?.let { cursor.getColumnIndex(it) } ?: -1

            while (cursor.moveToNext()) {
                val name = if (nameIdx >= 0) cursor.getString(nameIdx) ?: "عميل دفتر" else "عميل دفتر"
                if (name.isBlank()) continue

                val phone = if (phoneIdx >= 0) cursor.getString(phoneIdx) ?: "" else ""
                val address = if (addressIdx >= 0) cursor.getString(addressIdx) ?: "" else ""
                val notes = if (notesIdx >= 0) cursor.getString(notesIdx) ?: "" else ""
                val limit = if (limitIdx >= 0 && !cursor.isNull(limitIdx)) cursor.getDouble(limitIdx) else 0.0
                val balance = if (balanceIdx >= 0 && !cursor.isNull(balanceIdx)) cursor.getDouble(balanceIdx) else 0.0
                val oldId = if (idIdx >= 0) cursor.getLong(idIdx) else (importedCustCount + 1).toLong()

                val newId = customerDao.insertCustomer(
                    Customer(
                        name = name.trim(),
                        phone = phone.trim(),
                        address = address.trim(),
                        notes = notes.trim(),
                        creditLimit = limit,
                        createdAt = System.currentTimeMillis()
                    )
                )
                idMapping[oldId] = newId
                importedCustCount++

                // If customer table carries a starting balance and no external transactions exist
                if (balance > 0.0) {
                    transactionDao.insertTransaction(
                        Transaction(
                            customerId = newId,
                            type = "DEBT",
                            amount = balance,
                            category = "رصيد افتتاحي مستورد",
                            invoiceNumber = "OP-$oldId",
                            date = System.currentTimeMillis() - 86400000L,
                            paymentMethod = "قيد سابق",
                            note = "رصيد مرحل من ملف دفتر الحسابات المستورد"
                        )
                    )
                    generatedOpeningTxns++
                    totalDebt += balance
                }
            }
        }

        // Look for transaction / journal table
        val txnTable = allTables.firstOrNull { tableName ->
            tableName != customerTable &&
            tableName.contains(Regex("(transaction|operation|debt|entry|journal|movement|record|حركة|عملي|دين|قيد|سجل)", RegexOption.IGNORE_CASE))
        }

        var importedTxnCount = generatedOpeningTxns
        var totalPaid = 0.0

        if (txnTable != null) {
            val txnCols = getColumnNames(db, txnTable)
            val custIdCol = txnCols.firstOrNull { it.matches(Regex(".*(cust|acc|client|party|user|عميل|حساب).*id.*", RegexOption.IGNORE_CASE)) }
                ?: txnCols.firstOrNull { it.matches(Regex(".*(customer|client|account|عميل|حساب).*", RegexOption.IGNORE_CASE)) }
            val amtCol = txnCols.firstOrNull { it.matches(Regex(".*(amount|money|val|total|price|مبلغ|قيمة).*", RegexOption.IGNORE_CASE)) }
            val debitCol = txnCols.firstOrNull { it.matches(Regex(".*(debit|debt|مدين|له|دين).*", RegexOption.IGNORE_CASE)) }
            val creditCol = txnCols.firstOrNull { it.matches(Regex(".*(credit|pay|دائن|عليه|سداد).*", RegexOption.IGNORE_CASE)) }
            val typeCol = txnCols.firstOrNull { it.matches(Regex(".*(type|kind|نوع).*", RegexOption.IGNORE_CASE)) }
            val dateCol = txnCols.firstOrNull { it.matches(Regex(".*(date|time|created|تاريخ).*", RegexOption.IGNORE_CASE)) }
            val noteCol = txnCols.firstOrNull { it.matches(Regex(".*(note|desc|statement|detail|بيان|تفاصيل).*", RegexOption.IGNORE_CASE)) }
            val invCol = txnCols.firstOrNull { it.matches(Regex(".*(invoice|bill|فاتورة|سند).*", RegexOption.IGNORE_CASE)) }

            db.rawQuery("SELECT * FROM \"$txnTable\"", null).use { cursor ->
                val custIdx = custIdCol?.let { cursor.getColumnIndex(it) } ?: -1
                val amtIdx = amtCol?.let { cursor.getColumnIndex(it) } ?: -1
                val debitIdx = debitCol?.let { cursor.getColumnIndex(it) } ?: -1
                val creditIdx = creditCol?.let { cursor.getColumnIndex(it) } ?: -1
                val typeIdx = typeCol?.let { cursor.getColumnIndex(it) } ?: -1
                val dateIdx = dateCol?.let { cursor.getColumnIndex(it) } ?: -1
                val noteIdx = noteCol?.let { cursor.getColumnIndex(it) } ?: -1
                val invIdx = invCol?.let { cursor.getColumnIndex(it) } ?: -1

                while (cursor.moveToNext()) {
                    val rawCustId = if (custIdx >= 0) cursor.getLong(custIdx) else 1L
                    val targetCustId = idMapping[rawCustId] ?: idMapping.values.firstOrNull() ?: 1L

                    var isPayment = false
                    var amount = 0.0

                    if (debitIdx >= 0 && creditIdx >= 0) {
                        val debit = if (!cursor.isNull(debitIdx)) cursor.getDouble(debitIdx) else 0.0
                        val credit = if (!cursor.isNull(creditIdx)) cursor.getDouble(creditIdx) else 0.0
                        if (debit > 0) {
                            amount = debit
                            isPayment = false
                        } else if (credit > 0) {
                            amount = credit
                            isPayment = true
                        }
                    } else if (amtIdx >= 0) {
                        amount = cursor.getDouble(amtIdx)
                        val typeStr = if (typeIdx >= 0) cursor.getString(typeIdx) ?: "" else ""
                        isPayment = typeStr.contains("pay", true) || typeStr.contains("سداد") || typeStr.contains("دائن") || typeStr.contains("قبض")
                    }

                    if (amount > 0.0) {
                        val date = if (dateIdx >= 0 && !cursor.isNull(dateIdx)) {
                            val rawDate = cursor.getLong(dateIdx)
                            if (rawDate > 1000000000L) rawDate else System.currentTimeMillis()
                        } else System.currentTimeMillis()

                        val note = if (noteIdx >= 0) cursor.getString(noteIdx) ?: "" else ""
                        val invNo = if (invIdx >= 0) cursor.getString(invIdx) ?: "" else ""

                        transactionDao.insertTransaction(
                            Transaction(
                                customerId = targetCustId,
                                type = if (isPayment) "PAYMENT" else "DEBT",
                                amount = amount,
                                category = if (isPayment) "سداد من دفتر الحسابات" else "دين من دفتر الحسابات",
                                invoiceNumber = invNo,
                                paymentMethod = "دفتر الحسابات",
                                date = date,
                                note = note
                            )
                        )
                        if (isPayment) totalPaid += amount else totalDebt += amount
                        importedTxnCount++
                    }
                }
            }
        }

        return ImportResult(
            isSuccess = true,
            customersImported = importedCustCount,
            transactionsImported = importedTxnCount,
            totalDebtAmount = totalDebt,
            totalPaidAmount = totalPaid,
            sourceTables = listOf(customerTable) + (if (txnTable != null) listOf(txnTable) else emptyList()),
            message = "تم التعرف بنجاح على هيكل دفتر الحسابات واستيراد $importedCustCount عميل و $importedTxnCount عملية مالية."
        )
    }

    /**
     * Exports the current SQLite database to a shareable .db file in cache directory.
     */
    suspend fun exportCurrentDatabaseFile(): File = withContext(Dispatchers.IO) {
        // Run full checkpoint so all WAL changes are written to main database file
        try {
            database.openHelper.writableDatabase.query("PRAGMA wal_checkpoint(FULL)").close()
        } catch (_: Exception) {}

        val dbFile = context.getDatabasePath("smart_debt_manager.db")
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
        val exportFile = File(context.cacheDir, "Daftar_Jeeb_Backup_$timestamp.db")

        if (dbFile.exists()) {
            dbFile.copyTo(exportFile, overwrite = true)
        } else {
            // Write basic fallback if not yet created
            FileOutputStream(exportFile).use { it.write("SmartDebtManager".toByteArray()) }
        }
        exportFile
    }

    private fun getColumnNames(db: SQLiteDatabase, tableName: String): List<String> {
        val columns = mutableListOf<String>()
        db.rawQuery("PRAGMA table_info(\"$tableName\")", null).use { cursor ->
            val nameIndex = cursor.getColumnIndex("name")
            while (cursor.moveToNext()) {
                if (nameIndex >= 0) {
                    columns.add(cursor.getString(nameIndex))
                }
            }
        }
        return columns
    }

    private fun hasColumns(db: SQLiteDatabase, tableName: String, expectedCols: List<String>): Boolean {
        val existing = getColumnNames(db, tableName).map { it.lowercase() }
        return expectedCols.any { col -> existing.any { it.contains(col.lowercase()) } }
    }
}
