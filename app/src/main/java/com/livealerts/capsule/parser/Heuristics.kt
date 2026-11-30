package com.livealerts.capsule.parser

object Eta {
    private val hours = Regex("""(\d{1,2})\s*(?:h|hr|hrs|hours?)\b(?:\s*(\d{1,2})\s*(?:min|mins|minutes?)\b)?""", RegexOption.IGNORE_CASE)
    private val mins = Regex("""(\d{1,3})\s*(?:min|mins|minutes?)\b""", RegexOption.IGNORE_CASE)

    fun find(text: String): String? {
        hours.find(text)?.let { m ->
            val h = m.groupValues[1]
            val mm = m.groupValues[2]
            return if (mm.isNotEmpty()) "$h h $mm min" else "$h h"
        }
        mins.find(text)?.let { return "${it.groupValues[1]} min" }
        return null
    }
}

object ClockText {
    private val rx = Regex("""\b(?:\d{1,2}:)?\d{1,2}:\d{2}\b""")
    fun find(text: String): String? = rx.find(text)?.value
}

object OrderStages {
    private val deliveryRules: List<Pair<List<String>, Float>> = listOf(
        listOf("delivered", "has arrived", "reached your", "at your door", "at your doorstep") to 1.0f,
        listOf("out for delivery", "on the way", "on its way", "picked up", "heading to you", "nearby", "arriving") to 0.72f,
        listOf("preparing", "being prepared", "packing", "packed", "cooking", "getting ready", "ready for pickup") to 0.40f,
        listOf("placed", "confirmed", "accepted", "received your order", "finding a delivery", "assigning") to 0.15f
    )
    private val rideRules: List<Pair<List<String>, Float>> = listOf(
        listOf("trip completed", "ride completed", "you have arrived", "reached your destination") to 1.0f,
        listOf("trip started", "on trip", "heading to destination", "dropping you", "ride in progress") to 0.70f,
        listOf("has arrived", "reached pickup", "is waiting", "arrived at pickup", "arrived at your") to 0.45f,
        listOf("on the way", "arriving", "is coming", "en route", "driver assigned", "captain assigned", "accepted") to 0.25f,
        listOf("looking for", "finding", "searching") to 0.08f
    )

    fun delivery(text: String): Float? = match(deliveryRules, text)
    fun ride(text: String): Float? = match(rideRules, text)

    private fun match(rules: List<Pair<List<String>, Float>>, t: String): Float? =
        rules.firstOrNull { (keys, _) -> keys.any { t.contains(it) } }?.second
}
