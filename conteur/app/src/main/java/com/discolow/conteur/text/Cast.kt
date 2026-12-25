package com.discolow.conteur.text

import com.discolow.conteur.data.Age
import com.discolow.conteur.data.Character
import com.discolow.conteur.data.Gender
import java.text.Normalizer

/** Les personnages du livre, reconnus même quand le texte les nomme autrement (« Morvan », « le capitaine Morvan »). */
class Cast(initial: List<Character>) {
    val list = initial.toMutableList()

    fun byId(id: String?) = list.firstOrNull { it.id == id }

    /** [apart] : d'autres noms du livre, à ne pas confondre avec celui-ci (« JEAN » et « JEAN-PAUL » dans une pièce). */
    fun find(name: String, apart: Set<Set<String>> = emptySet()): Character? {
        val n = key(name)
        if (n.isEmpty()) return null
        list.firstOrNull { c -> (listOf(c.name) + c.aliases).any { key(it) == n && !clash(name, it) } }?.let { return it }
        // « Morvan » et « capitaine Morvan », « Élise » et « Élise Le Goff » : un des noms contient l'autre.
        val hits = list.filter { c -> key(c.name) !in apart && (listOf(c.name) + c.aliases).any { a -> val k = key(a); k.isNotEmpty() && (n.containsAll(k) || k.containsAll(n)) && !clash(name, a) } }
        return hits.singleOrNull()
    }

    fun getOrAdd(name: String, gender: Gender = Gender.UNKNOWN, apart: Set<Set<String>> = emptySet()): Character {
        val clean = name.trim().trim('.', ',', '«', '»', '"').replaceFirstChar { it.uppercase() }
        val c = find(clean, apart)
        if (c == null) {
            val g = if (gender != Gender.UNKNOWN) gender else guess(clean)
            return Character(id = freeId(clean), name = clean, gender = g).also { list += it }
        }
        var u = c
        if (!c.manual) {
            if (key(clean).size > key(c.name).size || clean.length > c.name.length && key(clean) == key(c.name)) u = u.copy(name = clean, aliases = (u.aliases + c.name).distinct())
            else if (clean != c.name && clean !in c.aliases) u = u.copy(aliases = u.aliases + clean)
        }
        if (u.gender == Gender.UNKNOWN && gender != Gender.UNKNOWN) u = u.copy(gender = gender)
        if (u !== c) set(u)
        return u
    }

    fun set(c: Character) { val i = list.indexOfFirst { it.id == c.id }; if (i >= 0) list[i] = c }

    private fun freeId(name: String): String {
        val base = plain(name).replace(Regex("[^a-z0-9]+"), "-").trim('-').ifEmpty { "x" }
        var id = base; var i = 2
        while (list.any { it.id == id }) id = "$base-${i++}"
        return id
    }

    companion object {
        private val EMPTY = setOf("le", "la", "les", "l", "un", "une", "de", "du", "des", "d", "the", "a", "of", "mon", "ma", "mes", "m", "mr", "mrs", "ms", "mme", "mlle", "miss", "monsieur", "madame", "mademoiselle", "dr", "docteur", "vieux", "vieil", "vieille", "jeune", "petit", "petite", "homme", "femme", "fille", "garcon", "old", "young", "man", "woman")
        fun plain(s: String) = Normalizer.normalize(s.lowercase(), Normalizer.Form.NFD).replace(Regex("\\p{Mn}"), "")
        fun key(s: String): Set<String> {
            val all = plain(s).split(Regex("[^a-z0-9]+")).filter { it.isNotEmpty() }.toSet()
            return (all - EMPTY).ifEmpty { all }
        }
        /** « M. Kerbrat » et « Mme Kerbrat » ne sont pas la même personne. */
        private fun clash(a: String, b: String): Boolean {
            val ga = Dialogue.genderOf(a); val gb = Dialogue.genderOf(b)
            return ga != Gender.UNKNOWN && gb != Gender.UNKNOWN && ga != gb
        }

        private val MEN = "jonas marcel bastien sebastien fabien julien lucien adrien damien gilles yannick remi thierry patrick laurent vincent florent clement thomas nicolas lucas louis charles jacques georges jules jean pierre paul andre rene philippe antoine guillaume etienne baptiste maxime alexandre auguste eugene emile achille hippolyte theodore gustave luc marc eric alain hugo leo theo mathieu matthieu aurelien felix victor henri arthur david daniel michel gabriel raphael simon martin gaston edouard edmond albert robert richard bernard gerard maurice claude dominique yves erwan loic yann malo george james john henry peter harry jack tom sam luke mike mickael joshua noah ezra".split(" ").toSet()
        private val WOMEN = "alice odile cecile nathalie valerie sylvie chantal isabelle brigitte solange helene irene marlene charlene agnes ines carmen margot manon marion lison suzon ninon louison fanchon elisabeth judith edith ruth sarah deborah esther iris doris lucy mary emily betty nancy daisy molly sally kelly ashley gwen kathleen karen helen ellen susan jennifer maud astrid ingrid solveig nour myriam miriam enid cecile".split(" ").toSet()
        /** Devine le genre d'un prénom français ou anglais courant ; sinon, un « e » ou un « a » final penche vers le féminin. */
        fun guess(name: String): Gender {
            Dialogue.genderOf(name).let { if (it != Gender.UNKNOWN) return it }
            val words = plain(name).split(Regex("[^a-z]+")).filter { it.isNotEmpty() && it !in EMPTY }
            if (words.any { it in TITLES_M }) return Gender.M
            val f = words.firstOrNull() ?: return Gender.UNKNOWN
            return when {
                f in MEN -> Gender.M
                f in WOMEN -> Gender.F
                words.size == 1 && (f.endsWith("a") || f.endsWith("ine") || f.endsWith("ette") || f.endsWith("elle") || f.endsWith("ise") || f.endsWith("ie") || f.endsWith("anne")) -> Gender.F
                else -> Gender.UNKNOWN
            }
        }
        private val TITLES_M = setOf("capitaine", "commissaire", "inspecteur", "roi", "prince", "comte", "duc", "baron", "abbe", "sergent", "general", "colonel", "captain", "king", "lord")

        fun age(s: String): Age? = plain(s).let {
            when {
                it.startsWith("enf") || it.startsWith("child") -> Age.CHILD
                it.startsWith("jeu") || it.startsWith("ado") || it.startsWith("you") -> Age.YOUNG
                it.startsWith("ag") || it.startsWith("vie") || it.startsWith("old") -> Age.OLD
                it.startsWith("adu") -> Age.ADULT
                else -> null
            }
        }
    }
}
