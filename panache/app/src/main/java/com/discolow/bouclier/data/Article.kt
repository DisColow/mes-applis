package com.discolow.bouclier.data

/** Un morceau d'une fiche : paragraphe, intertitre, liste, phrases à dire, pièges, encadré. */
sealed class Block {
    class Para(val text: String) : Block()
    class Head(val text: String) : Block()
    class Bullets(val items: List<String>) : Block()
    /** Phrases à dire telles quelles (affichées comme des bulles). */
    class Say(val lines: List<String>) : Block()
    /** Ce qu'il vaut mieux éviter. */
    class Avoid(val items: List<String>) : Block()
    /** Encadré : [important] = danger / loi, sinon conseil. */
    class Note(val text: String, val important: Boolean = false) : Block()
    /**
     * Une action et ce qu'en pensent les gens : [level] 0 = accepté, 1 = ça dépend, 2 = mal vu.
     * [how] : la bonne manière de s'y prendre (facultatif).
     */
    class Verdict(val level: Int, val action: String, val why: String, val how: String = "") : Block()
    /** Les études sur lesquelles s'appuie la fiche (identifiants de [Sources]). */
    class Sources(val ids: List<String>) : Block()
}

/** Une fiche (Comprendre, Répliquer, Mes droits ou La loi). */
class Article(val id: String, val title: String, val summary: String, val blocks: List<Block>)

class ArticleBuilder {
    val blocks = ArrayList<Block>()
    fun p(t: String) { blocks.add(Block.Para(t)) }
    fun h(t: String) { blocks.add(Block.Head(t)) }
    fun bullets(vararg items: String) { blocks.add(Block.Bullets(items.toList())) }
    fun say(vararg lines: String) { blocks.add(Block.Say(lines.toList())) }
    fun avoid(vararg items: String) { blocks.add(Block.Avoid(items.toList())) }
    fun tip(t: String) { blocks.add(Block.Note(t, false)) }
    fun warn(t: String) { blocks.add(Block.Note(t, true)) }
    fun ok(action: String, why: String, how: String = "") { blocks.add(Block.Verdict(0, action, why, how)) }
    fun depends(action: String, why: String, how: String = "") { blocks.add(Block.Verdict(1, action, why, how)) }
    fun bad(action: String, why: String, how: String = "") { blocks.add(Block.Verdict(2, action, why, how)) }
    fun sources(vararg ids: String) { blocks.add(Block.Sources(ids.toList())) }
}

fun article(id: String, title: String, summary: String, build: ArticleBuilder.() -> Unit) =
    Article(id, title, summary, ArticleBuilder().apply(build).blocks)
