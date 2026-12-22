package fr.mesapplis.cap

import org.json.JSONObject
import java.time.LocalDateTime

/** Catégories : [match] reconnaît les attributs OSM, [query] interroge Overpass. */
enum class Cat(val label: String, val color: Long, val quick: Boolean, val query: List<String>) {
    FUEL("Carburant", 0xFFD9480F, true, listOf("[amenity=fuel]")),
    CHARGE("Bornes électriques", 0xFF2B8A3E, true, listOf("[amenity=charging_station]")),
    PARKING("Parkings", 0xFF1C5FB8, true, listOf("[amenity=parking]")),
    FOOD("Restaurants", 0xFFC2410C, true, listOf("[amenity~\"^(restaurant|fast_food|food_court)$\"]")),
    CAFE("Cafés et bars", 0xFF8A5A2B, true, listOf("[amenity~\"^(cafe|bar|pub|ice_cream|biergarten)$\"]")),
    BAKERY("Boulangeries", 0xFFB7791F, true, listOf("[shop~\"^(bakery|pastry)$\"]")),
    SUPERMARKET("Supermarchés", 0xFF6741D9, true, listOf("[shop~\"^(supermarket|convenience)$\"]")),
    PHARMACY("Pharmacies", 0xFF087F5B, true, listOf("[amenity=pharmacy]")),
    TOILETS("Toilettes", 0xFF1971C2, true, listOf("[amenity=toilets]")),
    WATER("Eau potable", 0xFF1098AD, true, listOf("[amenity=drinking_water]", "[man_made=water_tap]")),
    CASH("Distributeurs et banques", 0xFF364FC7, true, listOf("[amenity~\"^(atm|bank)$\"]")),
    HEALTH("Santé", 0xFFC92A2A, true, listOf("[amenity~\"^(hospital|clinic|doctors|dentist|veterinary)$\"]", "[healthcare]")),
    HOTEL("Hébergements", 0xFF5F3DC4, true, listOf("[tourism~\"^(hotel|motel|guest_house|hostel|camp_site|caravan_site|chalet|apartment)$\"]")),
    SIGHT("À voir", 0xFF9C36B5, true, listOf("[tourism~\"^(attraction|museum|viewpoint|gallery|artwork|zoo|theme_park|aquarium)$\"]", "[historic]")),
    GARAGE("Garages", 0xFF495057, true, listOf("[shop~\"^(car_repair|tyres|car|motorcycle)$\"]", "[amenity=car_wash]")),
    REST("Aires de repos", 0xFF2F6F4F, true, listOf("[highway~\"^(rest_area|services)$\"]", "[amenity=picnic_table]", "[tourism=picnic_site]")),
    TRANSIT("Transports", 0xFF1864AB, false, emptyList()),
    SPORT("Sports et loisirs", 0xFF2F9E44, false, emptyList()),
    EDUCATION("Enseignement", 0xFFE67700, false, emptyList()),
    PUBLIC("Services publics", 0xFF343A40, false, emptyList()),
    WORSHIP("Lieux de culte", 0xFF5C677D, false, emptyList()),
    SHOP("Commerces", 0xFF7048E8, false, emptyList()),
    OFFICE("Bureaux et artisans", 0xFF6C757D, false, emptyList()),
    NATURE("Nature", 0xFF37803C, false, emptyList()),
    OTHER("Divers", 0xFF868E96, false, emptyList());

    companion object {
        fun of(t: Tags): Cat {
            val a = t["amenity"]; val s = t["shop"]; val to = t["tourism"]
            return when {
                a == "fuel" -> FUEL
                a == "charging_station" -> CHARGE
                a == "parking" || a == "parking_entrance" || a == "motorcycle_parking" -> PARKING
                a in setOf("restaurant", "fast_food", "food_court") -> FOOD
                a in setOf("cafe", "bar", "pub", "ice_cream", "biergarten") -> CAFE
                s == "bakery" || s == "pastry" -> BAKERY
                s == "supermarket" || s == "convenience" -> SUPERMARKET
                a == "pharmacy" -> PHARMACY
                a == "toilets" -> TOILETS
                a == "drinking_water" || t["man_made"] == "water_tap" -> WATER
                a in setOf("atm", "bank", "bureau_de_change") -> CASH
                a in setOf("hospital", "clinic", "doctors", "dentist", "veterinary") || t["healthcare"] != null -> HEALTH
                to in setOf("hotel", "motel", "guest_house", "hostel", "camp_site", "caravan_site", "chalet", "apartment") -> HOTEL
                s in setOf("car_repair", "tyres", "car", "motorcycle", "car_parts") || a == "car_wash" -> GARAGE
                t["highway"] in setOf("rest_area", "services") || to == "picnic_site" || a == "picnic_table" -> REST
                a in setOf("bus_station", "ferry_terminal", "taxi", "bicycle_rental", "car_sharing", "car_rental") ||
                    t["railway"] != null || t["highway"] == "bus_stop" || t["aeroway"] != null -> TRANSIT
                a in setOf("school", "kindergarten", "college", "university", "library", "driving_school", "music_school") -> EDUCATION
                a in setOf("townhall", "police", "post_office", "fire_station", "courthouse", "community_centre",
                    "social_facility", "prison") || t["office"] == "government" -> PUBLIC
                a == "place_of_worship" || a == "grave_yard" -> WORSHIP
                s != null -> SHOP
                to != null && to != "information" || t["historic"] != null -> SIGHT
                t["leisure"] != null || a in setOf("cinema", "theatre", "nightclub", "casino", "arts_centre") -> SPORT
                t["natural"] != null -> NATURE
                t["office"] != null || t["craft"] != null -> OFFICE
                else -> OTHER
            }
        }
    }
}

class Poi(val id: String, val pos: LatLon, val tags: Tags) {
    val cat = Cat.of(tags)
    val type: String = TYPES.firstNotNullOfOrNull { (k, m) -> tags[k]?.let { m[it] } }
        ?: KEYS.firstNotNullOfOrNull { k -> tags[k]?.takeIf { it != "yes" }?.replace('_', ' ')?.replaceFirstChar { c -> c.uppercase() } }
        ?: cat.label
    val name: String = tags["name:fr"] ?: tags["name"] ?: tags["brand"] ?: tags["operator"]?.takeIf { cat != Cat.PARKING } ?: type
    val named = tags["name"] != null || tags["brand"] != null
    /** Mobilier et détails : affichés seulement de tout près, pour ne pas noyer la carte. */
    val minor = !named && cat in setOf(Cat.OTHER, Cat.PARKING, Cat.SPORT, Cat.REST, Cat.TRANSIT, Cat.NATURE, Cat.SIGHT, Cat.OFFICE) ||
        tags["amenity"] in setOf("bench", "waste_basket", "recycling", "vending_machine", "bicycle_parking", "parking_space",
            "waste_disposal", "letter_box", "post_box", "telephone", "motorcycle_parking", "shelter") || tags["emergency"] != null && tags["amenity"] == null
    val address: String? = listOfNotNull(
        listOfNotNull(tags["addr:housenumber"], tags["addr:street"]).joinToString(" ").ifEmpty { null },
        listOfNotNull(tags["addr:postcode"], tags["addr:city"]).joinToString(" ").ifEmpty { null }
    ).joinToString(", ").ifEmpty { null }
    val phone = tags["phone"] ?: tags["contact:phone"] ?: tags["contact:mobile"]
    val website = tags["website"] ?: tags["contact:website"] ?: tags["url"]
    val hours = tags["opening_hours"]

    companion object {
        private val KEYS = listOf("amenity", "shop", "tourism", "leisure", "healthcare", "historic", "craft", "office",
            "railway", "aeroway", "natural", "man_made", "emergency", "highway")
        private val TYPES = listOf(
            "amenity" to mapOf("fuel" to "Station-service", "charging_station" to "Borne de recharge", "parking" to "Parking",
                "parking_entrance" to "Entrée de parking", "restaurant" to "Restaurant", "fast_food" to "Restauration rapide",
                "cafe" to "Café", "bar" to "Bar", "pub" to "Pub", "ice_cream" to "Glacier", "pharmacy" to "Pharmacie",
                "toilets" to "Toilettes", "drinking_water" to "Eau potable", "atm" to "Distributeur de billets", "bank" to "Banque",
                "hospital" to "Hôpital", "clinic" to "Clinique", "doctors" to "Médecin", "dentist" to "Dentiste",
                "veterinary" to "Vétérinaire", "school" to "École", "kindergarten" to "Crèche ou maternelle",
                "college" to "Établissement supérieur", "university" to "Université", "library" to "Bibliothèque",
                "driving_school" to "Auto-école", "townhall" to "Mairie", "police" to "Police ou gendarmerie",
                "post_office" to "Bureau de poste", "fire_station" to "Pompiers", "courthouse" to "Tribunal",
                "community_centre" to "Salle associative", "social_facility" to "Établissement social",
                "place_of_worship" to "Lieu de culte", "grave_yard" to "Cimetière", "cinema" to "Cinéma", "theatre" to "Théâtre",
                "nightclub" to "Discothèque", "arts_centre" to "Centre culturel", "bus_station" to "Gare routière",
                "taxi" to "Station de taxis", "bicycle_rental" to "Vélos en libre-service", "car_sharing" to "Autopartage",
                "car_rental" to "Location de voitures", "car_wash" to "Lavage auto", "bench" to "Banc",
                "waste_basket" to "Poubelle", "recycling" to "Point de tri", "vending_machine" to "Distributeur automatique",
                "bicycle_parking" to "Parking à vélos", "post_box" to "Boîte aux lettres", "fountain" to "Fontaine",
                "marketplace" to "Marché", "childcare" to "Garde d'enfants", "shelter" to "Abri",
                "motorcycle_parking" to "Parking à motos", "parking_space" to "Place de parking"),
            "shop" to mapOf("bakery" to "Boulangerie", "pastry" to "Pâtisserie", "supermarket" to "Supermarché",
                "convenience" to "Supérette", "butcher" to "Boucherie", "hairdresser" to "Coiffeur", "clothes" to "Vêtements",
                "shoes" to "Chaussures", "optician" to "Opticien", "florist" to "Fleuriste", "beauty" to "Institut de beauté",
                "car_repair" to "Garage", "car" to "Concession automobile", "tyres" to "Pneus", "motorcycle" to "Motos",
                "bicycle" to "Vélos", "books" to "Librairie", "tobacco" to "Tabac", "newsagent" to "Presse",
                "hardware" to "Quincaillerie", "doityourself" to "Bricolage", "furniture" to "Meubles", "electronics" to "Électronique",
                "mobile_phone" to "Téléphonie", "laundry" to "Laverie", "dry_cleaning" to "Pressing", "greengrocer" to "Primeur",
                "wine" to "Caviste", "alcohol" to "Caviste", "cheese" to "Fromagerie", "seafood" to "Poissonnerie",
                "jewelry" to "Bijouterie", "sports" to "Sport", "toys" to "Jouets", "gift" to "Cadeaux", "mall" to "Centre commercial",
                "vacant" to "Local vide", "estate_agent" to "Agence immobilière", "travel_agency" to "Agence de voyages",
                "cosmetics" to "Cosmétiques", "garden_centre" to "Jardinerie", "pet" to "Animalerie", "chocolate" to "Chocolatier"),
            "tourism" to mapOf("hotel" to "Hôtel", "motel" to "Motel", "guest_house" to "Chambre d'hôtes", "hostel" to "Auberge",
                "camp_site" to "Camping", "caravan_site" to "Aire de camping-cars", "apartment" to "Location de vacances",
                "attraction" to "Site touristique", "museum" to "Musée", "viewpoint" to "Point de vue", "gallery" to "Galerie",
                "artwork" to "Œuvre d'art", "zoo" to "Zoo", "theme_park" to "Parc d'attractions", "picnic_site" to "Aire de pique-nique",
                "information" to "Information"),
            "leisure" to mapOf("park" to "Parc", "playground" to "Aire de jeux", "pitch" to "Terrain de sport", "garden" to "Jardin",
                "sports_centre" to "Centre sportif", "fitness_centre" to "Salle de sport", "swimming_pool" to "Piscine",
                "stadium" to "Stade", "golf_course" to "Golf", "marina" to "Port de plaisance", "nature_reserve" to "Réserve naturelle",
                "picnic_table" to "Table de pique-nique", "fitness_station" to "Agrès", "outdoor_seating" to "Terrasse", "track" to "Piste"),
            "historic" to mapOf("memorial" to "Mémorial", "monument" to "Monument", "castle" to "Château", "ruins" to "Ruines",
                "church" to "Église", "wayside_cross" to "Calvaire", "archaeological_site" to "Site archéologique", "building" to "Bâtiment historique"),
            "railway" to mapOf("station" to "Gare", "halt" to "Halte ferroviaire", "tram_stop" to "Arrêt de tram", "subway_entrance" to "Bouche de métro"),
            "highway" to mapOf("bus_stop" to "Arrêt de bus", "rest_area" to "Aire de repos", "services" to "Aire de services"),
            "natural" to mapOf("peak" to "Sommet", "spring" to "Source", "beach" to "Plage", "waterfall" to "Cascade", "cave_entrance" to "Grotte"),
            "emergency" to mapOf("defibrillator" to "Défibrillateur", "fire_hydrant" to "Borne incendie", "phone" to "Borne d'appel d'urgence"),
            "healthcare" to mapOf("laboratory" to "Laboratoire", "physiotherapist" to "Kinésithérapeute", "psychotherapist" to "Psychothérapeute",
                "podiatrist" to "Podologue", "nurse" to "Infirmier", "midwife" to "Sage-femme", "optometrist" to "Optométriste"),
            "aeroway" to mapOf("aerodrome" to "Aérodrome", "terminal" to "Terminal", "gate" to "Porte", "helipad" to "Héliport"),
            "office" to mapOf("insurance" to "Assurance", "estate_agent" to "Agence immobilière", "lawyer" to "Avocat",
                "government" to "Administration", "company" to "Entreprise", "association" to "Association", "notary" to "Notaire",
                "accountant" to "Comptable", "employment_agency" to "Agence d'emploi"),
        )

        fun parse(json: String): List<Poi> {
            val els = JSONObject(json).getJSONArray("elements")
            val out = ArrayList<Poi>()
            for (i in 0 until els.length()) {
                val e = els.getJSONObject(i); val c = e.optJSONObject("center") ?: e
                if (!c.has("lat")) continue
                val t = e.tags(); if (t.isEmpty()) continue
                out += Poi(e.getString("type") + "/" + e.getLong("id"), LatLon(c.getDouble("lat"), c.getDouble("lon")), t)
            }
            return out
        }

        /** Recherche par catégorie autour d'un point. */
        fun aroundQuery(c: Cat, p: LatLon, radius: Int) = "[out:json][timeout:25];(" +
            c.query.joinToString("") { "nwr$it(around:$radius,%.5f,%.5f);".format(java.util.Locale.US, p.lat, p.lon) } + ");out center tags 150;"

        /** Recherche par catégorie le long d'un trajet. */
        fun alongQuery(c: Cat, line: List<LatLon>, radius: Int): String {
            val l = line.joinToString(",") { "%.4f,%.4f".format(java.util.Locale.US, it.lat, it.lon) }
            return "[out:json][timeout:25];(" + c.query.joinToString("") { "nwr$it(around:$radius,$l);" } + ");out center tags 150;"
        }
    }
}

/** Lecture des horaires OSM les plus courants. Renvoie null si la règle n'est pas comprise (on ne devine pas). */
object Hours {
    private val DAYS = listOf("Mo", "Tu", "We", "Th", "Fr", "Sa", "Su")
    private val FR = listOf("lundi", "mardi", "mercredi", "jeudi", "vendredi", "samedi", "dimanche")

    private fun days(sel: String): Set<Int>? {
        val out = HashSet<Int>()
        for (p in sel.split(',')) {
            val q = p.trim()
            if (q == "PH" || q == "SH") continue
            val r = q.split('-').map { DAYS.indexOf(it) }
            if (r.any { it < 0 } || r.size > 2) return null
            if (r.size == 1) out += r[0] else { var i = r[0]; while (true) { out += i; if (i == r[1]) break; i = (i + 1) % 7 } }
        }
        return out
    }

    fun week(spec: String): List<List<IntRange>>? {
        if (spec.trim() == "24/7") return List(7) { listOf(0..1440) }
        val w = MutableList(7) { emptyList<IntRange>() }
        for (rule in spec.split(';').map { it.trim() }.filter { it.isNotEmpty() }) {
            val m = Regex("^((?:(?:Mo|Tu|We|Th|Fr|Sa|Su|PH|SH)[-, ]*)+)?\\s*(.*)$").find(rule) ?: return null
            val sel = m.groupValues[1].trim().trimEnd(',')
            val time = m.groupValues[2].trim()
            val ds = if (sel.isEmpty()) (0..6).toSet() else days(sel.replace(" ", "")) ?: return null
            val spans = if (time == "off" || time == "closed") emptyList() else time.split(',').map { x ->
                val t = Regex("^(\\d{1,2}):(\\d\\d)-(\\d{1,2}):(\\d\\d)$").find(x.trim()) ?: return null
                val (a, b, c, d) = t.destructured
                val s = a.toInt() * 60 + b.toInt(); var e = c.toInt() * 60 + d.toInt()
                if (e <= s) e += 1440
                s..e
            }
            for (d in ds) w[d] = spans
        }
        return w
    }

    /** « Ouvert, ferme à 19:00 », « Fermé, ouvre lundi à 9:00 »… */
    fun status(spec: String, now: LocalDateTime): Pair<Boolean, String>? {
        val w = week(spec) ?: return null
        if (w.all { it == listOf(0..1440) }) return true to "Ouvert 24 h/24"
        val d = now.dayOfWeek.value - 1; val m = now.hour * 60 + now.minute
        fun hm(x: Int) = "%d:%02d".format(x / 60 % 24, x % 60)
        w[d].firstOrNull { m >= it.first && m < it.last }?.let { return true to "Ouvert, ferme à ${hm(it.last)}" }
        w[(d + 6) % 7].firstOrNull { m + 1440 < it.last }?.let { return true to "Ouvert, ferme à ${hm(it.last)}" }
        for (k in 0..7) {
            val day = (d + k) % 7
            val n = w[day].filter { k > 0 || it.first > m }.minByOrNull { it.first } ?: continue
            return false to "Fermé, ouvre ${when (k) { 0 -> ""; 1 -> "demain "; else -> FR[day] + " " }}à ${hm(n.first)}"
        }
        return false to "Fermé"
    }

    fun french(spec: String): String {
        var s = spec.replace("PH", "jours fériés").replace("SH", "vacances scolaires").replace("off", "fermé").replace("closed", "fermé")
        DAYS.forEachIndexed { i, d -> s = s.replace(Regex("\\b$d\\b"), FR[i].take(3) + ".") }
        return s.split(';').joinToString("\n") { it.trim() }
    }
}

/** Résultat de recherche d'adresse ou de lieu. */
data class Place(val name: String, val detail: String, val pos: LatLon)

object Photon {
    private const val URL = "https://photon.komoot.io"
    fun searchUrl(q: String, near: LatLon?) = "$URL/api?q=${Net.enc(q)}&lang=fr&limit=12" +
        (near?.let { "&lat=%.3f&lon=%.3f".format(java.util.Locale.US, it.lat, it.lon) } ?: "")
    fun reverseUrl(p: LatLon) = "$URL/reverse?lang=fr&lat=${p.lat}&lon=${p.lon}"

    fun parse(json: String): List<Place> {
        val f = JSONObject(json).getJSONArray("features")
        return (0 until f.length()).map { i ->
            val o = f.getJSONObject(i); val p = o.getJSONObject("properties")
            val c = o.getJSONObject("geometry").getJSONArray("coordinates")
            fun s(k: String) = p.optString(k).ifEmpty { null }
            val street = listOfNotNull(s("housenumber"), s("street")).joinToString(" ").ifEmpty { null }
            val city = listOfNotNull(s("postcode"), s("city") ?: s("county")).joinToString(" ").ifEmpty { null }
            val name = s("name") ?: street ?: city ?: "Lieu sans nom"
            Place(name, listOfNotNull(street, city, s("state")?.takeIf { city == null }, s("country")?.takeIf { it != "France" })
                .filter { it != name }.joinToString(", "), LatLon(c.getDouble(1), c.getDouble(0)))
        }.distinctBy { it.name + it.detail }
    }
}
