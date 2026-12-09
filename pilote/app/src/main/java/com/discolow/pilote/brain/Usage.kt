package com.discolow.pilote.brain

/** Tokens consommés par un appel (ou plusieurs, additionnés). [estimated] : compté approximativement. */
data class Usage(
    val input: Long = 0,
    val output: Long = 0,
    val cacheRead: Long = 0,
    val cacheWrite: Long = 0,
    val costUsd: Double = 0.0,
    val estimated: Boolean = false,
) {
    val totalInput get() = input + cacheRead + cacheWrite
    val total get() = totalInput + output

    operator fun plus(o: Usage) = Usage(input + o.input, output + o.output, cacheRead + o.cacheRead, cacheWrite + o.cacheWrite,
        costUsd + o.costUsd, estimated || o.estimated)

    /** « 3 120 → 85 tokens (2 900 en cache) · 0,7 ¢ » */
    fun short(): String = buildString {
        append(if (estimated) "≈ " else "")
        append(fmt(totalInput)).append(" → ").append(fmt(output)).append(" tokens")
        if (cacheRead > 0) append(" (").append(fmt(cacheRead)).append(" en cache)")
        append(" · ").append(Pricing.money(costUsd))
    }

    companion object {
        val ZERO = Usage()
        fun fmt(n: Long): String = "%,d".format(java.util.Locale.FRANCE, n).replace(' ', ' ').replace(' ', ' ')
    }
}

/** Prix publics de l'API Claude, en dollars par million de tokens (cache : écriture ×1,25, lecture à part). */
object Pricing {
    class Price(val input: Double, val output: Double, val cacheRead: Double) { val cacheWrite get() = input * 1.25 }

    private val PRICES = listOf(
        "opus-5-5" to Price(4.0, 20.0, 0.20),
        "sonnet-5-5" to Price(2.0, 10.0, 0.10),
        "haiku-5-5" to Price(0.10, 0.50, 0.01),
        "opus" to Price(5.0, 25.0, 0.50),
        "sonnet" to Price(3.0, 15.0, 0.30),
        "haiku" to Price(1.0, 5.0, 0.10),
    )

    fun price(model: String): Price? = PRICES.firstOrNull { model.contains(it.first) }?.second

    fun cost(model: String, input: Long, output: Long, cacheRead: Long, cacheWrite: Long): Double {
        val p = price(model) ?: return 0.0
        return (input * p.input + output * p.output + cacheRead * p.cacheRead + cacheWrite * p.cacheWrite) / 1_000_000.0
    }

    /** 0,0042 $ → « 0,42 ¢ » ; 1,5 $ → « 1,50 $ ». */
    fun money(usd: Double): String = when {
        usd == 0.0 -> "gratuit"
        usd < 1.0 -> "%.2f ¢".format(java.util.Locale.FRANCE, usd * 100)
        else -> "%.2f $".format(java.util.Locale.FRANCE, usd)
    }
}
