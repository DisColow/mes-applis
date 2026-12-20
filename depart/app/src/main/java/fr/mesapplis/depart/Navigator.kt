package fr.mesapplis.depart

import kotlin.math.max
import kotlin.math.min

data class NavState(
    val pos: LatLng,
    val snapped: LatLng,
    val heading: Double,
    val along: Double,
    val next: Instruction?,
    val toNext: Double,
    val remainingM: Double,
    val remainingS: Double,
    val offRoute: Boolean,
    val arrived: Boolean,
    val nextHazard: Hazard?,
    val toHazard: Double,
    val speak: List<String>,
)

/**
 * Suivi de la position sur l'itinéraire et annonces vocales (sans Android, testable) :
 * instructions à l'avance puis au moment de tourner, et alertes aux carrefours.
 */
class Navigator(val route: Route, hazards: List<Hazard> = emptyList()) {
    val pts = route.points
    val cum = Geo.cumulative(pts)
    val total = cum.lastOrNull() ?: 0.0
    private val instructions = route.instructions.filter { it.kind != "depart" }
    private val hazards = hazards.toMutableList()
    private val spoken = HashSet<String>()
    private var index = 0
    private var offCount = 0
    private var arrived = false
    var lastAlong = 0.0
        private set

    fun hazards(): List<Hazard> = hazards

    /** Ajoute des carrefours (au fur et à mesure qu'ils sont téléchargés), sans doublons. */
    fun addHazards(list: List<Hazard>) {
        for (h in list) if (hazards.none { it.nodeId == h.nodeId || kotlin.math.abs(it.along - h.along) < 20 }) hazards += h
        hazards.sortBy { it.along }
    }

    fun update(pos: LatLng, speedMps: Double, accuracyM: Double = 10.0): NavState {
        var p = Geo.project(pos, pts, cum, max(0, index - 5), 250)
        if (p.offset > 40) {
            val g = Geo.project(pos, pts, cum)
            // On ne revient pas loin en arrière (route qui repasse au même endroit).
            if (g.offset < p.offset && g.along > lastAlong - 300) p = g
        }
        val tolerance = 45.0 + min(accuracyM, 50.0)
        offCount = if (p.offset > tolerance) offCount + 1 else 0
        val off = offCount >= 3
        if (!off) { index = p.index; lastAlong = max(lastAlong - 50, p.along) }
        val along = p.along
        val remaining = (total - along).coerceAtLeast(0.0)
        if (remaining < 30 || (remaining < 60 && p.offset < 30)) arrived = true

        val speak = ArrayList<String>()
        val nextIdx = instructions.indexOfFirst { it.along > along + 8 }
        val next = instructions.getOrNull(nextIdx)
        val toNext = next?.let { it.along - along } ?: remaining
        val v = max(speedMps, 8.0)

        if (arrived && spoken.add("arrive")) speak += "Tu es arrivé à destination."
        else if (!off && next != null) {
            val far = if (v > 22) 2000.0 else if (v > 14) 1000.0 else 0.0
            val mid = (v * 14).coerceIn(150.0, 800.0)
            val near = (v * 5).coerceIn(30.0, 150.0)
            when {
                toNext <= near && spoken.add("i$nextIdx-near") -> {
                    spoken.add("i$nextIdx-mid"); spoken.add("i$nextIdx-far")
                    speak += phrase(next, null, then = instructions.getOrNull(nextIdx + 1)?.takeIf { it.along - next.along < 120 })
                }
                toNext <= mid && toNext > near + 40 && spoken.add("i$nextIdx-mid") -> {
                    spoken.add("i$nextIdx-far")
                    speak += phrase(next, toNext)
                }
                far > 0 && toNext in (far * 0.8)..(far * 1.1) && spoken.add("i$nextIdx-far") ->
                    speak += phrase(next, toNext)
            }
        }

        // Carrefours : une alerte quand on approche (assez tôt pour ralentir).
        val ahead = hazards.firstOrNull { it.along > along + 5 }
        val toHazard = ahead?.let { it.along - along } ?: Double.MAX_VALUE
        if (!off && ahead != null) {
            val warn = (v * 9).coerceIn(70.0, 200.0)
            if (toHazard <= warn && spoken.add("h${ahead.nodeId}")) {
                speak += when (ahead.kind) {
                    HazardKind.PRIORITE_DROITE -> "Attention, priorité à droite dans ${Planner.spokenDistance(toHazard)}."
                    HazardKind.STOP -> "Stop dans ${Planner.spokenDistance(toHazard)}."
                    HazardKind.CEDEZ -> "Cédez le passage dans ${Planner.spokenDistance(toHazard)}."
                }
            }
        }

        val remS = if (total > 0) route.durationS * remaining / total else 0.0
        return NavState(pos, p.point, Geo.bearingAt(pts, cum, along), along, next, toNext, remaining, remS,
            off, arrived, ahead, toHazard, speak)
    }

    companion object {
        fun action(i: Instruction): String = when (i.kind) {
            "left" -> "tourne à gauche"
            "right" -> "tourne à droite"
            "slight-left" -> "prends légèrement à gauche"
            "slight-right" -> "prends légèrement à droite"
            "sharp-left" -> "tourne franchement à gauche"
            "sharp-right" -> "tourne franchement à droite"
            "keep-left" -> "reste sur la gauche"
            "keep-right" -> "reste sur la droite"
            "uturn" -> "fais demi-tour"
            "roundabout" -> if (i.exit > 0) "au rond-point, prends la ${ordinal(i.exit)} sortie" else "prends le rond-point"
            "exit-left" -> "prends la sortie à gauche"
            "exit-right" -> "prends la sortie"
            "merge" -> "insère-toi sur la voie rapide"
            "ferry" -> "prends le bac"
            "arrive" -> "tu arrives à destination"
            else -> "continue tout droit"
        }

        fun ordinal(n: Int) = if (n == 1) "1re" else "${n}e"

        /** Texte affiché (sans la distance). */
        fun label(i: Instruction): String {
            val a = action(i).replaceFirstChar { it.uppercase() }
            return if (i.street.isNotBlank() && i.kind != "arrive") "$a\n${i.street}" else a
        }

        fun phrase(i: Instruction, distance: Double?, then: Instruction? = null): String {
            val street = if (i.street.isNotBlank() && i.kind !in setOf("arrive", "roundabout")) " sur ${i.street}" else ""
            val base = action(i) + street
            val s = if (distance == null) base.replaceFirstChar { it.uppercase() }
            else "Dans ${Planner.spokenDistance(distance)}, $base"
            return if (then != null) "$s, puis ${action(then)}." else "$s."
        }
    }
}
