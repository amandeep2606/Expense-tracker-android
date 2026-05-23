package com.example.sms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import android.util.Log
import com.example.data.Expense
import com.example.data.ExpenseDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class SmsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Telephony.Sms.Intents.SMS_RECEIVED_ACTION) {
            val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent) ?: return
            val pendingResult = goAsync()

            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val db = ExpenseDatabase.getDatabase(context)
                    val dao = db.expenseDao()

                    for (msg in messages) {
                        val body = msg.messageBody ?: continue
                        val sender = msg.originatingAddress ?: "Unknown"
                        val parsed = SmsParser.parseMessage(body)
                        if (parsed != null) {
                            val expense = Expense(
                                amount = parsed.amount,
                                date = System.currentTimeMillis(),
                                description = parsed.description,
                                categoryId = parsed.categoryId,
                                source = "SMS",
                                sender = sender
                            )
                            dao.insertExpense(expense)
                            Log.d("SmsReceiver", "Automatically logged expense of ${parsed.amount} from SMS sender: $sender")
                        }
                    }
                } catch (e: Exception) {
                    Log.e("SmsReceiver", "Error saving SMS expense", e)
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }
}
