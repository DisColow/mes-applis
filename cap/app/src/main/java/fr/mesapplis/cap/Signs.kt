package fr.mesapplis.cap

import kotlin.math.abs

enum class Mode { OFF, SHOW, SPEAK }

/** Tous les types de signalisation. [group] sert à les ranger dans les réglages. */
enum class Kind(val label: String, val spoken: String, val group: String, val default: Mode) {
    PRIORITY_RIGHT("Priorité à droite", "Priorité à droite", "Priorités", Mode.SPEAK),
    STOP("Stop", "Stop", "Priorités", Mode.SPEAK),
    GIVE_WAY("Cédez le passage", "Cédez le passage", "Priorités", Mode.SHOW),
    SIGNALS("Feu tricolore", "Feu tricolore", "Priorités", Mode.SHOW),
    ROUNDABOUT("Giratoire", "Giratoire", "Priorités", Mode.SHOW),
    YIELD_ONCOMING("Priorité au sens inverse", "Laissez passer en face", "Priorités", Mode.SPEAK),
    HAS_PRIORITY("Route ou passage prioritaire", "Vous êtes prioritaire", "Priorités", Mode.SHOW),

    BUMP("Dos d'âne", "Dos d'âne", "Ralentisseurs", Mode.SPEAK),
    TABLE("Plateau surélevé", "Plateau surélevé", "Ralentisseurs", Mode.SPEAK),
    CUSHION("Coussin berlinois", "Coussin berlinois", "Ralentisseurs", Mode.SPEAK),
    DIP("Cassis", "Cassis", "Ralentisseurs", Mode.SPEAK),
    RUMBLE("Bandes rugueuses", "Bandes rugueuses", "Ralentisseurs", Mode.SHOW),
    CHICANE("Chicane ou écluse", "Chicane", "Ralentisseurs", Mode.SPEAK),

    SPEED("Changement de limitation", "Limitation à", "Vitesse", Mode.SHOW),
    DANGER_ZONE("Zone de danger", "Zone de danger", "Vitesse", Mode.SPEAK),

    CROSSING("Passage piéton", "Passage piéton", "Usagers", Mode.OFF),
    SCHOOL("École, enfants", "Attention, école", "Usagers", Mode.SPEAK),
    CYCLISTS("Cyclistes", "Attention aux cyclistes", "Usagers", Mode.SHOW),
    ANIMALS("Animaux", "Passage d'animaux", "Usagers", Mode.SPEAK),

    LEVEL_CROSSING("Passage à niveau", "Passage à niveau", "Dangers", Mode.SPEAK),
    TRAM("Traversée de tramway", "Traversée de tramway", "Dangers", Mode.SHOW),
    CURVE("Virage dangereux", "Virage dangereux", "Dangers", Mode.SPEAK),
    STEEP("Forte pente", "Forte pente", "Dangers", Mode.SPEAK),
    NARROW("Chaussée rétrécie", "Chaussée rétrécie", "Dangers", Mode.SPEAK),
    SLIPPERY("Chaussée glissante", "Chaussée glissante", "Dangers", Mode.SPEAK),
    ROCKS("Chutes de pierres", "Risque de chutes de pierres", "Dangers", Mode.SPEAK),
    FORD("Gué", "Passage à gué", "Dangers", Mode.SPEAK),
    DANGER("Autre danger", "Danger", "Dangers", Mode.SPEAK),

    NO_OVERTAKING("Dépassement interdit", "Dépassement interdit", "Restrictions", Mode.SHOW),
    HEIGHT("Hauteur limitée", "Hauteur limitée à", "Restrictions", Mode.SHOW),
    WEIGHT("Poids limité", "Poids limité à", "Restrictions", Mode.SHOW),
    WIDTH("Largeur limitée", "Largeur limitée à", "Restrictions", Mode.SHOW),
    TOLL("Péage", "Péage", "Restrictions", Mode.SPEAK),
    BARRIER("Barrière ou borne", "Barrière", "Restrictions", Mode.SHOW),
    OTHER("Autre panneau", "Panneau", "Restrictions", Mode.OFF);
}

/** Signalisation reconnue sur un nœud ou une voie. */
data class Sign(val kind: Kind, val value: String? = null)

/** Signalisation à venir sur le chemin, à l'abscisse [s] ([end] pour les zones). */
data class Alert(
    val kind: Kind, val s: Double, val id: String, val pos: LatLon,
    val value: String? = null, val end: Double = s, val certain: Boolean = true
) {
    val label: String get() = when (kind) {
        Kind.SPEED -> "Limite $value"
        Kind.HEIGHT, Kind.WEIGHT, Kind.WIDTH -> "${kind.label} ${value.orEmpty()}".trim()
        Kind.OTHER -> value ?: kind.label
        else -> kind.label
    }
    val spoken: String get() = when (kind) {
        Kind.SPEED -> "Limitation à $value"
        Kind.HEIGHT, Kind.WEIGHT, Kind.WIDTH -> if (value == null) kind.label else
            "${kind.spoken} ${value.replace(".", ",").replace(" m", " mètres").replace(" t", " tonnes")}"
        else -> kind.spoken
    }
}

object Signs {
    /** Codes des panneaux français (arrêté du 24 novembre 1967) vers nos types. */
    private val FR = listOf(
        "AB1" to Kind.PRIORITY_RIGHT, "AB2" to Kind.HAS_PRIORITY, "AB3" to Kind.GIVE_WAY, "AB4" to Kind.STOP,
        "AB5" to Kind.STOP, "AB6" to Kind.HAS_PRIORITY, "AB25" to Kind.ROUNDABOUT,
        "A1" to Kind.CURVE, "A2A" to Kind.DIP, "A2B" to Kind.BUMP, "A3" to Kind.NARROW, "A4" to Kind.SLIPPERY,
        "A7" to Kind.LEVEL_CROSSING, "A8" to Kind.LEVEL_CROSSING, "A9" to Kind.TRAM, "A13A" to Kind.SCHOOL,
        "A13B" to Kind.CROSSING, "A14" to Kind.DANGER, "A15" to Kind.ANIMALS, "A16" to Kind.STEEP,
        "A17" to Kind.SIGNALS, "A19" to Kind.ROCKS, "A21" to Kind.CYCLISTS, "A6" to Kind.DANGER,
        "A18" to Kind.DANGER, "A20" to Kind.DANGER, "A23" to Kind.DANGER, "A24" to Kind.DANGER,
        "B3" to Kind.NO_OVERTAKING, "B11" to Kind.WIDTH, "B12" to Kind.HEIGHT, "B13" to Kind.WEIGHT,
        "B14" to Kind.SPEED, "B15" to Kind.YIELD_ONCOMING, "C18" to Kind.HAS_PRIORITY, "C20A" to Kind.CROSSING,
        "C27" to Kind.TABLE
    ).sortedByDescending { it.first.length }

    fun parseTrafficSign(v: String): List<Sign> = v.split(';', ',').mapNotNull { raw ->
        val t = raw.trim()
        when (t.lowercase()) {
            "" , "city_limit", "maxspeed", "variable_message", "yes" -> return@mapNotNull null
            "stop" -> return@mapNotNull Sign(Kind.STOP)
            "give_way" -> return@mapNotNull Sign(Kind.GIVE_WAY)
            "hazard" -> return@mapNotNull Sign(Kind.DANGER)
            "overtaking" -> return@mapNotNull Sign(Kind.NO_OVERTAKING)
        }
        val code = t.uppercase().removePrefix("FR:").trim()
        val hit = FR.firstOrNull { (p, _) ->
            code.startsWith(p) && (code.length == p.length || !code[p.length].isDigit())
        } ?: return@mapNotNull if (t.uppercase().startsWith("FR:")) Sign(Kind.OTHER, "Panneau $code") else null
        val value = Regex("\\[([^]]+)]").find(code)?.groupValues?.get(1)?.lowercase()
        when (hit.second) {
            Kind.SPEED -> value?.toIntOrNull()?.let { Sign(Kind.SPEED, it.toString()) }
            Kind.HEIGHT, Kind.WIDTH -> Sign(hit.second, value?.let { unit(it, "m") })
            Kind.WEIGHT -> Sign(Kind.WEIGHT, value?.let { unit(it, "t") })
            else -> Sign(hit.second)
        }
    }

    private fun unit(v: String, u: String) = if (v.last().isDigit()) "$v $u" else v

    private fun hazard(v: String): Kind? = when (v) {
        "children", "school_zone" -> Kind.SCHOOL
        "animal_crossing", "horse_riders" -> Kind.ANIMALS
        "cyclists", "bicycle" -> Kind.CYCLISTS
        "pedestrians" -> Kind.CROSSING
        "curve", "curves", "turn", "turns", "hairpin", "bend" -> Kind.CURVE
        "falling_rocks", "rock_slide", "landslide" -> Kind.ROCKS
        "slippery", "ice", "slippery_road", "loose_gravel" -> Kind.SLIPPERY
        "road_narrows" -> Kind.NARROW
        "bump", "speed_bump" -> Kind.BUMP
        "dip" -> Kind.DIP
        "steep_incline" -> Kind.STEEP
        "no" -> null
        else -> Kind.DANGER
    }

    private fun calming(v: String): Kind? = when (v) {
        "bump", "hump", "mini_bumps", "yes" -> Kind.BUMP
        "table" -> Kind.TABLE
        "cushion" -> Kind.CUSHION
        "dip" -> Kind.DIP
        "rumble_strip" -> Kind.RUMBLE
        "chicane", "choker", "island", "choked_table", "choked_island" -> if (v == "island") null else Kind.CHICANE
        else -> null
    }

    /** Ce qu'indique un nœud OSM. Un radar n'est jamais renvoyé ici (voir [cameraZone]). */
    fun of(t: Tags): List<Sign> {
        if (t.isEmpty()) return emptyList()
        val out = LinkedHashSet<Sign>()
        when (t["highway"]) {
            "stop" -> out += Sign(Kind.STOP)
            "give_way" -> out += Sign(Kind.GIVE_WAY)
            "traffic_signals" -> out += Sign(Kind.SIGNALS)
            "crossing" -> {
                if (t["crossing"] == "traffic_signals" || t["crossing:signals"] == "yes") out += Sign(Kind.SIGNALS)
                else if (t["crossing"] != "no") out += Sign(Kind.CROSSING)
            }
            "mini_roundabout" -> out += Sign(Kind.ROUNDABOUT)
        }
        t["traffic_calming"]?.split(';')?.forEach { v -> calming(v.trim())?.let { out += Sign(it) } }
        t["hazard"]?.split(';')?.forEach { v -> hazard(v.trim())?.let { out += Sign(it) } }
        when (t["railway"]) {
            "level_crossing" -> out += Sign(Kind.LEVEL_CROSSING)
            "tram_level_crossing" -> out += Sign(Kind.TRAM)
        }
        if (t["ford"] in setOf("yes", "stepping_stones")) out += Sign(Kind.FORD)
        when (t["barrier"]) {
            "toll_booth" -> out += Sign(Kind.TOLL)
            "height_restrictor" -> out += Sign(Kind.HEIGHT, t["maxheight"]?.let { unit(it, "m") })
            "gate", "lift_gate", "swing_gate", "bollard", "block", "rising_bollard", "sliding_gate" ->
                out += Sign(Kind.BARRIER)
        }
        t["traffic_sign"]?.let { out += parseTrafficSign(it) }
        return out.toList()
    }

    /** Signalisation valable pour toute une voie, annoncée quand on y entre. */
    fun ofWay(w: Way, forward: Boolean): List<Sign> {
        val t = w.tags; val out = ArrayList<Sign>()
        t["hazard"]?.split(';')?.forEach { v -> hazard(v.trim())?.let { out += Sign(it) } }
        t["maxheight"]?.takeIf { it.first().isDigit() }?.let { out += Sign(Kind.HEIGHT, unit(it, "m")) }
        t["maxwidth"]?.takeIf { it.first().isDigit() }?.let { out += Sign(Kind.WIDTH, unit(it, "m")) }
        t["maxweight"]?.takeIf { it.first().isDigit() }?.let { out += Sign(Kind.WEIGHT, unit(it, "t")) }
        val side = if (forward) "forward" else "backward"
        if (t["overtaking"] == "no" || t["overtaking:$side"] == "no" ||
            t["overtaking"] == (if (forward) "backward" else "forward")) out += Sign(Kind.NO_OVERTAKING)
        when (t["priority"]) {
            "forward", "backward" -> out += Sign(if (t["priority"] == side) Kind.HAS_PRIORITY else Kind.YIELD_ONCOMING)
        }
        if (t["priority_road"] == "designated") out += Sign(Kind.HAS_PRIORITY)
        if (t["narrow"] == "yes") out += Sign(Kind.NARROW)
        if (t["ford"] == "yes") out += Sign(Kind.FORD)
        t["incline"]?.removeSuffix("%")?.toDoubleOrNull()?.let { if (abs(it) >= 10) out += Sign(Kind.STEEP) }
        w.tags["traffic_calming"]?.let { v -> calming(v)?.let { out += Sign(it) } }
        return out
    }

    fun isCamera(t: Tags) = t["highway"] == "speed_camera" || t["enforcement"] == "maxspeed"

    private val CONTROL = setOf(Kind.STOP, Kind.GIVE_WAY, Kind.SIGNALS)

    /** Le nœud règle-t-il la priorité pour quelqu'un qui passe dessus dans ce sens ? */
    fun appliesTo(g: RoadGraph, n: Node, kind: Kind, way: Way, forward: Boolean): Boolean {
        val dir = n.tags["traffic_signals:direction"]?.takeIf { kind == Kind.SIGNALS }
            ?: n.tags["traffic_sign:direction"] ?: n.tags["direction"]
        when (dir) {
            "forward" -> return forward
            "backward" -> return !forward
            "both" -> return true
        }
        if (way.oneway != 0) return true
        if (kind != Kind.STOP && kind != Kind.GIVE_WAY) return true
        if (n.tags["stop"] == "all") return true
        if (g.isJunction(n.id)) {
            // Posé sur le carrefour même : il vise la voie la moins importante.
            val max = g.streetsAt(n.id).maxOf { it.way.rank }
            return way.rank < max
        }
        // Sans direction : il s'adresse à ceux qui vont vers le carrefour le plus proche.
        val i = way.nodes.indexOf(n.id)
        val ahead = g.armsAt(n.id).firstOrNull { it.way.id == way.id && it.index == i && it.forward == forward }
        val behind = g.armsAt(n.id).firstOrNull { it.way.id == way.id && it.index == i && it.forward != forward }
        fun d(a: Arm?): Double {
            if (a == null) return 0.0
            val w = g.walk(n.id, a, 300.0).last()
            return if (g.isJunction(w.first.neighbor)) w.second else 1e9
        }
        return d(ahead) <= d(behind)
    }

    /** Quelqu'un qui arrive au carrefour [at] par le bras [arm] a-t-il un stop, un cédez ou un feu ? */
    private fun controlled(g: RoadGraph, at: Long, arm: Arm): Boolean {
        for ((a, _) in listOf(null to 0.0) + g.walk(at, arm, 45.0)) {
            val id = a?.neighbor ?: at
            val n = g.nodes.getValue(id)
            val walked = a ?: arm
            if (a != null && g.isJunction(id)) break
            val inwards = !walked.forward
            if (of(n.tags).any { it.kind in CONTROL && appliesTo(g, n, it.kind, walked.way, inwards) }) return true
            // Trottoir traversant : celui qui sort de la rue doit céder le passage.
            if (n.tags["crossing:continuous"] == "yes") return true
        }
        return false
    }

    /** Direction d'un bras, mesurée un peu plus loin que le premier nœud (carrefours évasés). */
    private fun armBearing(g: RoadGraph, at: Long, arm: Arm): Double {
        val w = g.walk(at, arm, 12.0)
        return bearing(g.pos(at), g.pos(w.last().first.neighbor))
    }

    enum class Right { NONE, POSSIBLE, PROBABLE }

    /**
     * Faut-il laisser la priorité à droite en arrivant au carrefour [at] depuis [from] (et en repartant vers [to]) ?
     *
     * OSM ne note presque jamais cette priorité, puisqu'elle s'applique justement quand il n'y a rien :
     * on la déduit donc. Une rue arrive de la droite, ouverte dans ce sens, et ni elle ni nous
     * n'avons de stop, de cédez-le-passage ou de feu.
     */
    fun priorityRight(g: RoadGraph, from: Long, at: Long, to: Long? = null): Right {
        val streets = g.streetsAt(at)
        if (streets.size < 3) return Right.NONE
        val me = streets.firstOrNull { it.neighbor == from } ?: return Right.NONE
        val w = me.way
        if (streets.any { it.way.roundabout }) return Right.NONE
        if (w.rank >= 5 || w.highway.endsWith("_link")) return Right.NONE
        if (w.tags["priority_road"].let { it == "designated" || it == "yes_unposted" }) return Right.NONE
        val heading = (armBearing(g, at, me) + 180) % 360
        var best = Right.NONE
        for (a in streets) {
            if (a === me || a.neighbor == to || a.neighbor == from) continue
            if (!a.way.allows(!a.forward)) continue                        // personne ne peut en venir
            if (a.way.highway.endsWith("_link")) continue
            if (turn(heading, armBearing(g, at, a)) !in 35.0..150.0) continue
            val level = when {
                w.rank == 4 && a.way.rank < 4 -> Right.POSSIBLE           // axe plus important : souvent prioritaire
                w.rank == 3 && a.way.rank == 2 -> Right.POSSIBLE
                else -> Right.PROBABLE
            }
            if (level > best && !controlled(g, at, a)) best = level
        }
        if (best != Right.NONE && controlled(g, at, me)) return Right.NONE
        return best
    }

    /** Carrefours où au moins une rue doit laisser la priorité à droite (pour l'affichage sur la carte). */
    fun priorityRightJunctions(g: RoadGraph, possible: Boolean): List<Node> = g.nodes.values.filter { n ->
        g.isJunction(n.id) && g.streetsAt(n.id).any {
            it.way.allows(!it.forward) && priorityRight(g, it.neighbor, n.id).let { r ->
                r == Right.PROBABLE || (possible && r == Right.POSSIBLE) }
        }
    }
}
