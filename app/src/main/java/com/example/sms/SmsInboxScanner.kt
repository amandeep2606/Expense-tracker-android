package com.example.sms

import android.content.Context
import android.net.Uri
import android.util.Log
import com.example.data.Expense

object SmsInboxScanner {
    fun scanInbox(context: Context): List<Expense> {
        val expenses = mutableListOf<Expense>()
        val uri = Uri.parse("content://sms/inbox")
        val projection = arrayOf("body", "address", "date")

        try {
            val cursor = context.contentResolver.query(
                uri,
                projection,
                null,
                null,
                "date DESC"
            )

            cursor?.use { c ->
                val bodyCol = c.getColumnIndex("body")
                val addressCol = c.getColumnIndex("address")
                val dateCol = c.getColumnIndex("date")

                if (bodyCol != -1 && addressCol != -1 && dateCol != -1) {
                    var count = 0
                    while (c.moveToNext() && count < 200) { // Limit to 200 most recent items to avoid sluggish threads
                        val body = c.getString(bodyCol) ?: continue
                        val sender = c.getString(addressCol) ?: "Unknown"
                        val date = c.getLong(dateCol)

                        val parsed = SmsParser.parseMessage(body)
                        if (parsed != null) {
                            expenses.add(
                                Expense(
                                    amount = parsed.amount,
                                    date = date,
                                    description = parsed.description,
                                    categoryId = parsed.categoryId,
                                    source = "SMS",
                                    sender = sender
                                )
                            )
                            count++
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Log.e("SmsInboxScanner", "Failed to scan SMS inbox", e)
        }
        return expenses
    }
}
