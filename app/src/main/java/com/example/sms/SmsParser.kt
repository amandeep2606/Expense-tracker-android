package com.example.sms

import java.util.regex.Pattern

data class ParsedSmsExpense(
    val amount: Double,
    val description: String,
    val categoryId: Int // Default category mapping
)

object SmsParser {
    // Regex for finding transaction amounts
    // Typically matches: Rs 500, Rs. 1500.25, USD 30.00, $23.45, INR 12,000, 45.00 spent
    private val amountRegexes = listOf(
        // Match standard currency markers followed by value
        Pattern.compile("(?i)(?:rs\\.?|inr|usd|\\$|eur)\\s*([0-9,]+(?:\\.[0-9]{1,2})?)"),
        // Match numbers followed by standard words
        Pattern.compile("(?i)([0-9,]+(?:\\.[0-9]{1,2})?)\\s*(?:spent|debited|paid)"),
        // General text-based debit matches
        Pattern.compile("(?i)(?:debited|spent|paid|withdrawn|charged|sent)\\s*(?:rs\\.?|inr|usd|\\$|eur)?\\s*([0-9,]+(?:\\.[0-9]{1,2})?)")
    )

    fun parseMessage(body: String): ParsedSmsExpense? {
        if (body.isBlank()) return null

        var foundAmount: Double? = null

        for (regex in amountRegexes) {
            val matcher = regex.matcher(body)
            if (matcher.find()) {
                val matchStr = matcher.group(1)?.replace(",", "")
                val amt = matchStr?.toDoubleOrNull()
                if (amt != null && amt > 0.0) {
                    foundAmount = amt
                    break
                }
            }
        }

        if (foundAmount == null) return null

        // Formulate a descriptive summary of the SMS spent text
        val lowerBody = body.lowercase()
        val description = when {
            lowerBody.contains("at ") -> {
                val index = lowerBody.indexOf("at ")
                val substring = body.substring(index + 3)
                // take first 3-4 words following "at "
                substring.split(" ").take(4).joinToString(" ").trim()
            }
            lowerBody.contains("to ") -> {
                val index = lowerBody.indexOf("to ")
                val substring = body.substring(index + 3)
                substring.split(" ").take(4).joinToString(" ").trim()
            }
            lowerBody.contains("for ") -> {
                val index = lowerBody.indexOf("for ")
                val substring = body.substring(index + 4)
                substring.split(" ").take(4).joinToString(" ").trim()
            }
            else -> {
                // Return a clean snippet
                if (body.length > 50) body.substring(0, 47) + "..." else body
            }
        }.replace(Pattern.compile("[^a-zA-Z0-9\\s&\\.\\-]").toRegex(), "").trim()

        val cleanDesc = if (description.isBlank()) "Automated Bank Transaction" else description

        // Categorization based on keywords
        val categoryId = when {
            containsAny(lowerBody, listOf("starbucks", "cafe", "mcdonald", "burger", "pizza", "restaurant", "swiggy", "zomato", "food", "dining", "eats", "coffee", "bakery", "hotel")) -> 1 // Food & Dining
            containsAny(lowerBody, listOf("electricity", "water", "bill", "power", "rent", "recharge", "airtel", "jio", "netflix", "spotify", "utilities", "broadband", "mobile", "gas bill")) -> 2 // Bills & Utilities
            containsAny(lowerBody, listOf("walmart", "amazon", "target", "ebay", "shopping", "flipkart", "myntra", "store", "groceries", "supermarket", "clothing", "fashion", "mall", "buying")) -> 3 // Shopping
            containsAny(lowerBody, listOf("movie", "netflix", "cinema", "ticket", "show", "game", "steam", "playstation", "xbox", "theatre", "fun", "entertainment", "concert")) -> 4 // Entertainment
            containsAny(lowerBody, listOf("uber", "lyft", "grab", "cab", "taxi", "metro", "train", "flight", "petrol", "gas", "fuel", "diesel", "parking", "toll", "bus")) -> 5 // Transport
            else -> 6 // Others
        }

        return ParsedSmsExpense(
            amount = foundAmount,
            description = cleanDesc,
            categoryId = categoryId
        )
    }

    private fun containsAny(text: String, keywords: List<String>): Boolean {
        for (kw in keywords) {
            if (text.contains(kw)) return true
        }
        return false
    }
}
