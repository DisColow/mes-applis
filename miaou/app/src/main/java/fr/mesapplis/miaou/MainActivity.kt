package fr.mesapplis.miaou

import android.Manifest
import android.app.Activity
import android.content.ClipData
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Typeface
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.text.InputType
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Toast

class MainActivity : Activity() {
    companion object {
        /** Pour les captures d'écran : l'onglet à ouvrir, la phrase déjà traduite, la position dans le son. */
        var testOnglet: Int? = null
        var testPhrase: String? = null
        var testPosition: ((Rendu) -> Int)? = null
        var testEcoute: String? = null
        /** Pour les captures d'écran : le chat ne cligne pas des yeux au hasard. */
        var testFige = false
        private const val DEMANDE_MICRO = 1
        private const val DEMANDE_DICTEE = 2
    }

    private lateinit var ui: Ui
    private lateinit var memoire: Memoire
    private val lecteur = Lecteur()
    /** Les enregistrements de chats, lus une fois pour toutes. */
    private val banque by lazy { Banque.depuisAssets(assets) }
    private lateinit var chat: ChatView
    private lateinit var micro: MicroView
    private lateinit var saisie: EditText
    private lateinit var contenu: LinearLayout
    private lateinit var defile: ScrollView
    private lateinit var onglets: LinearLayout

    private var onglet = 0
    private var traduction: Traduction? = null
    private var rendu: Rendu? = null
    private var reco: SpeechRecognizer? = null
    private var ecoute = false
    /** Ce que l'on voit sous le micro : la consigne, ce qui est en train d'être entendu, ou une erreur. */
    private var statut = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ui = Ui(this)
        memoire = Memoire(this)
        chat = ChatView(this, lecteur).apply { enTest = testFige }
        micro = MicroView(this).apply { setOnClickListener { if (ecoute) arreterEcoute() else ecouter() } }
        saisie = EditText(this).apply {
            hint = "…ou écris ta phrase ici"
            setTextColor(ui.texte)
            setHintTextColor(ui.gris)
            textSize = 16f
            background = ui.arrondi(ui.fond, 16f, ui.trait)
            setPadding(ui.px(14f), ui.px(12f), ui.px(14f), ui.px(12f))
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            imeOptions = EditorInfo.IME_ACTION_GO
            setOnEditorActionListener { _, action, ev ->
                if (action == EditorInfo.IME_ACTION_GO || ev?.keyCode == KeyEvent.KEYCODE_ENTER) { traduireSaisie(); true } else false
            }
        }
        statut = "Appuie sur le micro et parle à ton chat."

        // La racine prend le focus : le clavier ne s'ouvre pas tout seul au démarrage.
        val racine = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; isFocusableInTouchMode = true }
        ui.loinDesBarres(racine)
        val entete = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(ui.px(20f), ui.px(14f), ui.px(20f), ui.px(6f))
        }
        val titre = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        titre.addView(ui.text("Miaou", 28f, ui.texte, bold = true))
        titre.addView(ui.text("  traducteur humain → chat", 14f, ui.gris))
        entete.addView(titre)
        onglets = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        entete.addView(HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false; addView(onglets) }, ui.lp(top = 10f))
        racine.addView(entete)

        contenu = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(ui.px(16f), ui.px(8f), ui.px(16f), ui.px(28f))
        }
        defile = ScrollView(this).apply { isFillViewport = true; addView(contenu) }
        racine.addView(defile, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        setContentView(racine)

        testOnglet?.let { onglet = it }
        testPhrase?.let { p ->
            chat.enTest = true
            traduire(p, jouer = false)
            testPosition?.let { f -> rendu?.let { r -> lecteur.positionTestPour(r, f(r)) } }
        }
        testEcoute?.let { chat.enTest = true; ecoute = true; micro.ecoute = true; micro.niveau = 0.6f; statut = "« $it »" }
        afficher()
    }

    override fun onStop() {
        super.onStop()
        arreterEcoute()
        lecteur.arreter()
    }

    override fun onDestroy() {
        super.onDestroy()
        reco?.destroy()
        reco = null
    }

    // ------------------------------------------------------------ Écoute

    private fun ecouter() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), DEMANDE_MICRO)
            return
        }
        lecteur.arreter()
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "fr-FR")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Parle à ton chat")
        }
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            // Pas de service de reconnaissance utilisable directement : on passe par la fenêtre de dictée du téléphone.
            try {
                @Suppress("DEPRECATION")
                startActivityForResult(intent, DEMANDE_DICTEE)
            } catch (e: Exception) {
                statut = "Ce téléphone n'a pas de reconnaissance vocale. Écris ta phrase à la place."
                afficher()
            }
            return
        }
        val r = reco ?: SpeechRecognizer.createSpeechRecognizer(this).also { reco = it }
        r.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) { statut = "J'écoute…"; majStatut() }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) { micro.niveau = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f) }
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() { statut = "Je réfléchis…"; majStatut() }
            override fun onError(error: Int) {
                finEcoute()
                statut = when (error) {
                    SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Je n'ai rien entendu. Appuie sur le micro et réessaie."
                    SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT, SpeechRecognizer.ERROR_SERVER ->
                        "La reconnaissance vocale a besoin d'Internet sur ce téléphone. Vérifie la connexion, ou écris ta phrase."
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Miaou n'a pas le droit d'utiliser le micro."
                    SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Le micro est occupé. Réessaie dans un instant."
                    else -> "La reconnaissance vocale n'a pas marché (erreur $error). Réessaie, ou écris ta phrase."
                }
                afficher()
            }
            override fun onResults(results: Bundle?) {
                finEcoute()
                val texte = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (texte.isNullOrBlank()) {
                    statut = "Je n'ai rien compris. Réessaie."
                    afficher()
                } else traduire(texte)
            }
            override fun onPartialResults(partialResults: Bundle?) {
                val texte = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (!texte.isNullOrBlank()) { statut = "« $texte »"; majStatut() }
            }
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        ecoute = true
        micro.ecoute = true
        statut = "J'écoute…"
        afficher()
        r.startListening(intent)
    }

    private fun arreterEcoute() {
        if (!ecoute) return
        reco?.cancel()
        finEcoute()
        statut = "Appuie sur le micro et parle à ton chat."
        if (::contenu.isInitialized) afficher()
    }

    private fun finEcoute() {
        ecoute = false
        micro.ecoute = false
        micro.niveau = 0f
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        @Suppress("DEPRECATION")
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == DEMANDE_DICTEE && resultCode == RESULT_OK) {
            data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.let { traduire(it) }
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode != DEMANDE_MICRO) return
        if (grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) ecouter()
        else {
            statut = "Sans le micro, Miaou ne peut pas t'entendre. Tu peux écrire ta phrase en dessous, ou autoriser le micro dans les réglages."
            afficher()
        }
    }

    // ------------------------------------------------------------ Traduction

    private fun traduireSaisie() {
        val t = saisie.text.toString().trim()
        if (t.isEmpty()) return
        (getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager).hideSoftInputFromWindow(saisie.windowToken, 0)
        saisie.setText("")
        traduire(t)
    }

    private fun traduire(phrase: String, jouer: Boolean = true) {
        val t = Traducteur.traduire(phrase)
        traduction = t
        val r = Montage.rendre(t.notes, memoire.voix, banque)
        rendu = r
        chat.humeurNotes = t.notes
        chat.humeur = t.humeur
        memoire.retenir(phrase)
        statut = "Appuie sur le micro pour une autre phrase."
        onglet = 0
        afficher()
        defile.post { defile.smoothScrollTo(0, 0) }
        if (jouer) jouer(r, t.notes)
    }

    private fun jouer(r: Rendu, notes: List<Note>) {
        chat.humeurNotes = notes
        try {
            lecteur.jouer(r)
        } catch (e: Exception) {
            Toast.makeText(this, "Impossible de jouer le son.", Toast.LENGTH_SHORT).show()
        }
        chat.invalidate()
    }

    /** Joue un seul son du chat (depuis la liste des sons ou le dictionnaire). */
    private fun jouerSon(son: Son) {
        val n = when (son) {
            Son.MIAOU -> Note(son, 600, 1f, 1.25f)
            Son.MIAULEMENT_PLAINTIF -> Note(son, 1300, 1.15f, 0.72f)
            Son.TRILLE -> Note(son, 340, 0.85f, 1.15f)
            Son.RONRON, Son.RONRON_DEMANDE -> Note(son, 3800)
            Son.CLAQUETTEMENT -> Note(son, 1200)
            Son.PEPIEMENT -> Note(son, 110)
            Son.GROGNEMENT -> Note(son, 1600)
            Son.FEULEMENT -> Note(son, 1000)
            Son.CLIGNEMENT -> Note(son, 1100)
        }
        val notes = if (son == Son.PEPIEMENT) listOf(n, n.copy(debut = 1.08f, fin = 1.08f)) else listOf(n)
        jouer(Montage.rendre(notes, memoire.voix, banque), notes)
    }

    private fun partager() {
        val t = traduction ?: return
        val r = rendu ?: return
        try {
            Fichiers.fichier(this).writeBytes(r.wav())
        } catch (e: Exception) {
            Toast.makeText(this, "Impossible de préparer le son.", Toast.LENGTH_SHORT).show()
            return
        }
        val uri = Fichiers.uri()
        val envoi = Intent(Intent.ACTION_SEND).apply {
            type = "audio/wav"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, "« ${t.phrase} » en langage chat : ${t.ecrit}")
            clipData = ClipData.newRawUri("miaou.wav", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startActivity(Intent.createChooser(envoi, "Envoyer le miaou"))
    }

    // ------------------------------------------------------------ Écrans

    private fun majStatut() {
        statutVue?.text = Ui.fr(statut)
    }

    private var statutVue: android.widget.TextView? = null

    private fun afficher() {
        onglets.removeAllViews()
        listOf("Traduire", "Les sons", "Comment ça marche").forEachIndexed { i, nom ->
            onglets.addView(ui.pastille(nom, onglet == i) { onglet = i; afficher(); defile.scrollTo(0, 0) },
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { rightMargin = ui.px(6f) })
        }
        contenu.removeAllViews()
        (chat.parent as? ViewGroup)?.removeView(chat)
        (micro.parent as? ViewGroup)?.removeView(micro)
        (saisie.parent as? ViewGroup)?.removeView(saisie)
        statutVue = null
        when (onglet) {
            0 -> ecranTraduire()
            1 -> ecranSons()
            else -> ecranExplications()
        }
    }

    private fun ecranTraduire() {
        val t = traduction
        // La scène : le chat et ce qu'il dit.
        val scene = ui.carte(14f).apply { gravity = Gravity.CENTER_HORIZONTAL }
        if (t != null) scene.background = ui.arrondi(ui.pale(couleurHumeur(t.humeur)), 22f)
        scene.addView(chat, ui.lp(h = ui.px(210f)))
        if (t != null) {
            scene.addView(ui.text(t.ecrit, 24f, ui.texte, bold = true).apply {
                gravity = Gravity.CENTER
                typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD_ITALIC)
            }, ui.lp(top = 4f))
            scene.addView(ui.text("« ${t.phrase} »", 14f, ui.gris).apply { gravity = Gravity.CENTER }, ui.lp(top = 6f))
            val boutons = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
            boutons.addView(ui.bouton("▶  Rejouer", ui.accent) { rendu?.let { jouer(it, t.notes) } },
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { rightMargin = ui.px(8f) })
            boutons.addView(ui.bouton("Envoyer", ui.accent, plein = false) { partager() },
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            scene.addView(boutons, ui.lp(top = 12f))
        } else {
            scene.addView(ui.text("Dis-lui quelque chose : je le traduis en miaous, trilles et ronrons.", 16f, ui.gris).apply {
                gravity = Gravity.CENTER
            }, ui.lp(top = 4f))
        }
        contenu.addView(scene, ui.lp(bottom = 14f))

        // Le micro et la saisie.
        val parler = ui.carte(14f).apply { gravity = Gravity.CENTER_HORIZONTAL }
        parler.addView(micro, LinearLayout.LayoutParams(ui.px(104f), ui.px(104f)))
        val st = ui.text(statut, 15f, if (ecoute) ui.texte else ui.gris).apply { gravity = Gravity.CENTER }
        statutVue = st
        parler.addView(st, ui.lp(top = 4f, bottom = 12f))
        val ligne = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        ligne.addView(saisie, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        ligne.addView(ui.bouton("Miaou !", ui.accent, sp = 15f) { traduireSaisie() },
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { leftMargin = ui.px(8f) })
        parler.addView(ligne)
        // La voix du chat.
        val voix = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        voix.addView(ui.text("Voix :", 14f, ui.gris).apply { setPadding(0, 0, ui.px(8f), 0) })
        for (v in Voix.values()) {
            voix.addView(ui.pastille(v.nom, memoire.voix == v) {
                memoire.voix = v
                traduction?.let { tr -> rendu = Montage.rendre(tr.notes, v, banque); jouer(rendu!!, tr.notes) }
                afficher()
            }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { rightMargin = ui.px(6f) })
        }
        parler.addView(HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false; addView(voix) }, ui.lp(top = 12f))
        contenu.addView(parler, ui.lp(bottom = 14f))

        if (t != null) contenu.addView(carteSens(t), ui.lp(bottom = 14f))

        // Les phrases déjà dites.
        val deja = memoire.historique.filter { it != t?.phrase }
        if (deja.isNotEmpty()) {
            val c = ui.carte(14f)
            c.addView(ui.text("Déjà dit", 17f, ui.texte, bold = true))
            for (p in deja) {
                c.addView(ui.text("↻  $p", 15f).apply {
                    setPadding(0, ui.px(10f), 0, ui.px(10f))
                    background = ui.ripple(android.graphics.Color.TRANSPARENT, 8f)
                    setOnClickListener { traduire(p) }
                })
            }
            contenu.addView(c)
        }
    }

    /** Ce que la traduction veut dire, et les sons qu'elle utilise. */
    private fun carteSens(t: Traduction): View {
        val c = ui.carte()
        val coul = ui.teinte(couleurHumeur(t.humeur))
        c.addView(ui.etiquette("Ce que ton chat comprend", coul))
        c.addView(ui.text(t.humeur.nom, 20f, ui.texte, bold = true), ui.lp(top = 6f))
        c.addView(ui.text(t.humeur.glose, 15f, ui.gris), ui.lp(top = 4f))
        if (t.question && t.humeur != Humeur.COLERE) {
            c.addView(ui.text("C'est une question : la mélodie monte à la fin, comme chez le chat qui demande quelque chose.", 14f, ui.gris).apply {
                setTypeface(typeface, Typeface.ITALIC)
            }, ui.lp(top = 6f))
        }
        c.addView(ui.etiquette("Les sons utilisés", ui.accent), ui.lp(top = 18f))
        for (s in t.sons) c.addView(ligneSon(s), ui.lp(top = 8f))
        return c
    }

    private fun ligneSon(s: Son): View {
        val l = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = ui.ripple(ui.pale(s.couleur), 14f)
            setPadding(ui.px(12f), ui.px(10f), ui.px(12f), ui.px(10f))
            setOnClickListener { jouerSon(s) }
        }
        val txt = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        txt.addView(ui.text("${s.nom}  ·  ${s.onomatopee}", 15f, ui.teinte(s.couleur), bold = true))
        txt.addView(ui.text(s.quand, 13.5f, ui.gris), ui.lp(top = 2f))
        l.addView(txt, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        l.addView(ui.text("▶", 18f, ui.teinte(s.couleur)).apply { setPadding(ui.px(10f), 0, 0, 0) })
        return l
    }

    private fun ecranSons() {
        val intro = ui.carte()
        intro.addView(ui.text("Un chat n'a pas de mots", 19f, ui.texte, bold = true))
        intro.addView(ui.text("Il a une dizaine de sons, et surtout une mélodie : un miaou qui monte ne dit pas la même chose " +
            "qu'un miaou qui descend. Voici les sons que Miaou utilise, ce qu'ils veulent dire et ce qu'en disent les chercheurs. " +
            "Touche « Écouter » pour entendre chacun.", 15f, ui.gris), ui.lp(top = 6f))
        contenu.addView(intro, ui.lp(bottom = 14f))
        for (s in Son.values()) {
            val c = ui.carte()
            val coul = ui.teinte(s.couleur)
            val haut = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
            val noms = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            noms.addView(ui.text(s.nom, 19f, coul, bold = true))
            noms.addView(ui.text(s.onomatopee, 15f, ui.gris).apply { setTypeface(Typeface.SERIF, Typeface.ITALIC) })
            haut.addView(noms, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            haut.addView(ui.bouton(if (s == Son.CLIGNEMENT) "Voir" else "▶ Écouter", coul, plein = false, sp = 14f) {
                onglet = 0; afficher(); jouerSon(s)
            })
            c.addView(haut)
            c.addView(ui.etiquette("Quand ?", coul), ui.lp(top = 12f))
            c.addView(ui.text(s.quand, 15f), ui.lp(top = 3f))
            c.addView(ui.etiquette("Ce que disent les études", coul), ui.lp(top = 10f))
            c.addView(ui.text(s.science, 14.5f, ui.gris), ui.lp(top = 3f))
            contenu.addView(c, ui.lp(bottom = 12f))
        }
    }

    private fun ecranExplications() {
        val c = ui.carte()
        c.addView(ui.text("Comment Miaou traduit", 19f, ui.texte, bold = true))
        val etapes = listOf(
            "1. Il écoute" to "Le téléphone transforme ta voix en texte (la reconnaissance vocale d'Android, en français).",
            "2. Il cherche l'intention" to "Un chat ne comprend pas les mots, mais il sent l'intention : est-ce un bonjour, une demande, un câlin, " +
                "une colère ? Miaou repère les mots qui la trahissent (« faim », « coucou », « arrête », « je t'aime »…).",
            "3. Il choisit les sons" to "Pour chaque intention, il prend les sons qu'un chat utilise dans cette situation d'après les études : " +
                "miaous qui montent pour demander, trille pour saluer, ronron et clignement lent pour l'affection, grognement et feulement " +
                "pour la colère, longs miaous qui descendent pour la peur.",
            "4. Il suit ta phrase" to "Une longue phrase donne plus de miaous, une question finit en montant, les points d'exclamation " +
                "font parler plus fort. La même phrase donne toujours la même traduction.",
            "5. Il fait parler de vrais chats" to "Tous les sons sont des enregistrements de vrais chats (une cinquantaine d'extraits, " +
                "rangés par famille). Miaou mesure la mélodie de chaque miaou : pour une demande, il prend un miaou qui monte (dont ceux " +
                "d'un chat qui réclame sa pâtée), pour une fin de phrase un miaou qui descend, pour la peur un long miaulement plaintif. " +
                "La voix « chaton » joue les enregistrements plus vite et plus aigus, « gros matou » plus lents et plus graves.",
        )
        for ((titre, texte) in etapes) {
            c.addView(ui.text(titre, 16f, ui.accent, bold = true), ui.lp(top = 12f))
            c.addView(ui.text(texte, 15f, ui.gris), ui.lp(top = 2f))
        }
        contenu.addView(c, ui.lp(bottom = 14f))

        val h = ui.carte()
        h.addView(ui.text("Soyons honnêtes", 19f, ui.texte, bold = true))
        h.addView(ui.text("Il n'existe pas de dictionnaire mot à mot du langage chat, et aucune appli ne peut faire dire une phrase précise " +
            "à un chat. Miaou traduit l'intention et l'émotion de ta phrase avec les sons qu'un chat utiliserait, d'après ce que la " +
            "science sait aujourd'hui. Ton chat réagira peut-être (surtout à la trille et aux miaous qui montent)… ou pas du tout. " +
            "Chaque chat a aussi son propre « dialecte » avec ses humains.", 15f, ui.gris), ui.lp(top = 6f))
        contenu.addView(h, ui.lp(bottom = 14f))

        val s = ui.carte()
        s.addView(ui.text("Les études", 19f, ui.texte, bold = true))
        for (src in Sources.liste) s.addView(ui.text("•  $src", 13.5f, ui.gris), ui.lp(top = 8f))
        contenu.addView(s, ui.lp(bottom = 14f))

        val e = ui.carte()
        e.addView(ui.text("Les enregistrements", 19f, ui.texte, bold = true))
        e.addView(ui.text("Les chats de Miaou viennent de Freesound (freesound.org), où leurs auteurs les ont offerts au domaine public " +
            "(licence Creative Commons 0). Merci à eux :", 15f, ui.gris), ui.lp(top = 6f))
        val auteurs = credits().groupBy({ it.first }, { it.second }).entries.sortedBy { it.key.lowercase() }
        for ((auteur, sons) in auteurs) {
            e.addView(ui.text("•  $auteur — ${sons.distinct().joinToString(", ") { "« $it »" }}", 13.5f, ui.gris), ui.lp(top = 6f))
        }
        contenu.addView(e)
    }

    /** Les auteurs et titres des enregistrements utilisés (assets/sons/CREDITS.tsv). */
    private fun credits(): List<Pair<String, String>> = try {
        assets.open("${Banque.DOSSIER}/CREDITS.tsv").bufferedReader().readLines().mapNotNull { l ->
            val c = l.split('\t')
            if (c.size >= 4) c[2] to c[3].removeSuffix(".wav").removeSuffix(".aif").removeSuffix(".mp3").removeSuffix(".m4a").removeSuffix(".ogg") else null
        }
    } catch (e: Exception) { emptyList() }

    private fun couleurHumeur(h: Humeur) = when (h) {
        Humeur.SALUT -> Son.TRILLE.couleur
        Humeur.FAIM -> Son.RONRON_DEMANDE.couleur
        Humeur.DEMANDE -> Son.MIAOU.couleur
        Humeur.AFFECTION -> Son.RONRON.couleur
        Humeur.JEU -> Son.CLAQUETTEMENT.couleur
        Humeur.COLERE -> Son.FEULEMENT.couleur
        Humeur.DETRESSE -> Son.MIAULEMENT_PLAINTIF.couleur
        Humeur.SOMMEIL -> Son.CLIGNEMENT.couleur
        Humeur.NEUTRE -> Son.MIAOU.couleur
    }
}
