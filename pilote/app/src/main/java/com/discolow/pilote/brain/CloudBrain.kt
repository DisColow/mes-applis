package com.discolow.pilote.brain

import com.anthropic.client.AnthropicClient
import com.anthropic.client.okhttp.AnthropicOkHttpClient
import com.anthropic.core.JsonValue
import com.anthropic.errors.AnthropicServiceException
import com.anthropic.errors.AnthropicIoException
import com.anthropic.errors.UnauthorizedException
import com.anthropic.errors.RateLimitException
import com.anthropic.models.beta.messages.BetaBase64ImageSource
import com.anthropic.models.beta.messages.BetaCacheControlEphemeral
import com.anthropic.models.beta.messages.BetaContentBlockParam
import com.anthropic.models.beta.messages.BetaFallbacksParam
import com.anthropic.models.beta.messages.BetaImageBlockParam
import com.anthropic.models.beta.messages.BetaMessage
import com.anthropic.models.beta.messages.BetaOutputConfig
import com.anthropic.models.beta.messages.BetaTextBlockParam
import com.anthropic.models.beta.messages.BetaTool
import com.anthropic.models.beta.messages.MessageCreateParams
import com.discolow.pilote.agent.Action
import com.discolow.pilote.agent.ActionParser
import com.discolow.pilote.agent.Prompts
import com.discolow.pilote.agent.ScreenState
import com.discolow.pilote.agent.ModelCall
import com.discolow.pilote.agent.Tracer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.time.Duration

/**
 * Cerveau en ligne : Claude (API Anthropic), avec la clé API de l'utilisateur.
 * Chaque action possible est un outil ; Claude en appelle un par étape.
 */
class CloudBrain(apiKey: String, private val model: String, private val vision: Boolean, private val tracer: Tracer = Tracer.NONE) : Brain {

    override val name = "Claude (${model.removePrefix("claude-")})"
    override val wantsImage get() = vision

    private val client: AnthropicClient = AnthropicOkHttpClient.builder()
        .apiKey(apiKey)
        .timeout(Duration.ofSeconds(90))
        .build()

    override suspend fun decide(input: StepInput): Decision = withContext(Dispatchers.IO) {
        val prompt = stepText(input)
        val response = traced("étape", prompt, input.image != null) { client.beta().messages().create(buildParams(model, input)) }
        toDecision(response, name)
    }

    override suspend fun complete(purpose: String, prompt: String, maxTokens: Int): String? = withContext(Dispatchers.IO) {
        val r = traced(purpose, prompt, false) {
            client.beta().messages().create(MessageCreateParams.builder().model(model).maxTokens(maxTokens.toLong() + 2048L)
                .systemOfBetaTextBlockParams(listOf(BetaTextBlockParam.builder().text(Prompts.SYSTEM).build()))
                .outputConfig(BetaOutputConfig.builder().effort(BetaOutputConfig.Effort.LOW).build())
                .addUserMessage(prompt).build())
        }
        r.content().mapNotNull { b -> b.text().map { it.text() }.orElse(null) }.joinToString("\n")
    }

    override suspend fun plan(goal: String, screen: ScreenState, lessons: List<String>): String? = withContext(Dispatchers.IO) {
        val prompt = Prompts.plan(goal, screen, lessons)
        val r = traced("plan", prompt, false) {
            client.beta().messages().create(MessageCreateParams.builder().model(model).maxTokens(2048L)
                .systemOfBetaTextBlockParams(listOf(BetaTextBlockParam.builder().text(Prompts.SYSTEM).build()))
                .outputConfig(BetaOutputConfig.builder().effort(BetaOutputConfig.Effort.LOW).build())
                .addUserMessage(prompt).build())
        }
        Prompts.cleanPlan(r.content().mapNotNull { b -> b.text().map { it.text() }.orElse(null) }.joinToString("\n"))
    }

    /** Fait l'appel, le chronomètre et le signale au [tracer] (réponse brute, tokens, coût), erreurs comprises. */
    private fun traced(purpose: String, prompt: String, image: Boolean, call: () -> BetaMessage): BetaMessage {
        val t0 = System.currentTimeMillis()
        val response = try {
            call()
        } catch (e: Exception) {
            val be = when (e) {
                is UnauthorizedException -> BrainException("clé API refusée : vérifie-la dans l'appli Pilote", e)
                is RateLimitException -> BrainException("trop de demandes à Claude, réessaie dans un moment", e)
                is AnthropicServiceException -> BrainException("erreur de Claude (${e.statusCode()}) : ${e.message}", e)
                is AnthropicIoException -> BrainException("pas de connexion à Claude : ${e.message}", e)
                else -> e
            }
            tracer.call(ModelCall(name, purpose, prompt, image, "", System.currentTimeMillis() - t0, Usage.ZERO, be.message ?: be.toString()))
            throw be
        }
        tracer.call(ModelCall(name + modelNote(response), purpose, prompt, image, rawText(response), System.currentTimeMillis() - t0, usageOf(response, model)))
        return response
    }

    /** Si l'API est passée à un autre modèle (refus), on le dit. */
    private fun modelNote(r: BetaMessage): String {
        val used = runCatching { r.model().asString() }.getOrNull() ?: return ""
        return if (used.isNotBlank() && !used.contains(model.removePrefix("claude-"))) " → $used" else ""
    }

    /** Vérifie la clé avec une toute petite demande. Renvoie null si tout va bien, sinon le problème. */
    suspend fun check(): String? = withContext(Dispatchers.IO) {
        try {
            client.beta().messages().create(MessageCreateParams.builder().model(model).maxTokens(64L)
                .outputConfig(BetaOutputConfig.builder().effort(BetaOutputConfig.Effort.LOW).build())
                .addUserMessage("Réponds juste OK.").build())
            null
        } catch (e: UnauthorizedException) { "clé refusée"
        } catch (e: AnthropicServiceException) { "erreur ${e.statusCode()} : ${e.message}"
        } catch (e: Exception) { e.message ?: e.toString() }
    }

    override fun close() { runCatching { client.close() } }

    companion object {
        /** Le texte de la demande d'une étape (sans la capture). */
        fun stepText(input: StepInput): String {
            val scale = if (input.image != null && input.imageWidth > 0) input.imageWidth.toFloat() / input.screen.width else 1f
            return Prompts.step(input.goal, input.history, input.screen, input.image != null, scale, input.plan, input.lessons) + "\n\nAppelle exactement un outil."
        }

        /** Tokens et coût d'une réponse de Claude. */
        fun usageOf(r: BetaMessage, model: String): Usage {
            val u = r.usage()
            val input = u.inputTokens()
            val output = u.outputTokens()
            val read = u.cacheReadInputTokens().orElse(0L)
            val write = u.cacheCreationInputTokens().orElse(0L)
            val used = runCatching { r.model().asString() }.getOrNull()?.takeIf { it.isNotBlank() } ?: model
            return Usage(input, output, read, write, Pricing.cost(used, input, output, read, write))
        }

        /** La réponse brute, lisible : texte, outil appelé avec ses paramètres, raison de fin. */
        fun rawText(r: BetaMessage): String = buildString {
            for (b in r.content()) {
                b.text().ifPresent { appendLine(it.text()) }
                b.toolUse().ifPresent { appendLine("outil ${it.name()} ${jsonOf(it._input())}") }
            }
            append("[fin : ").append(r.stopReason().map { it.toString() }.orElse("?")).append("]")
        }.trim()

        /** La demande envoyée à Claude pour une étape. */
        fun buildParams(model: String, input: StepInput): MessageCreateParams {
            val content = buildList<BetaContentBlockParam> {
                if (input.image != null) add(BetaContentBlockParam.ofImage(BetaImageBlockParam.builder()
                    .source(BetaBase64ImageSource.builder()
                        .mediaType(BetaBase64ImageSource.MediaType.IMAGE_JPEG)
                        .data(java.util.Base64.getEncoder().encodeToString(input.image))
                        .build())
                    .build()))
                add(BetaContentBlockParam.ofText(BetaTextBlockParam.builder().text(stepText(input)).build()))
            }
            val builder = MessageCreateParams.builder()
                .model(model)
                .maxTokens(4096L)
                // Consignes et outils identiques à chaque étape : mis en cache pour aller plus vite et coûter moins.
                .systemOfBetaTextBlockParams(listOf(BetaTextBlockParam.builder()
                    .text(Prompts.SYSTEM)
                    .cacheControl(BetaCacheControlEphemeral.builder().build())
                    .build()))
                // Effort bas : une action à la fois, il faut surtout répondre vite.
                .outputConfig(BetaOutputConfig.builder().effort(BetaOutputConfig.Effort.LOW).build())
                .addUserMessageOfContentBlockParams(content)
            for (t in TOOLS) builder.addTool(t)
            // Si Claude refuse une demande (filtre de sécurité), l'API passe d'elle-même à un autre modèle.
            if (!model.contains("haiku")) {
                builder.addBeta("server-side-fallback-2026-07-01")
                builder.fallbacks(BetaFallbacksParam.ofDefault())
            }
            return builder.build()
        }

        /** Lit la réponse de Claude : l'outil appelé devient l'action. */
        fun toDecision(response: BetaMessage, brainName: String): Decision {
            if (response.stopReason().map { it.toString() }.orElse("") == "refusal") {
                throw BrainException("Claude a refusé cette demande")
            }
            val note = response.content().mapNotNull { b -> b.text().map { it.text() }.orElse(null) }.joinToString(" ").trim()
            val toolUse = response.content().firstNotNullOfOrNull { b -> b.toolUse().orElse(null) }
                ?: return Decision(runCatching { ActionParser.parse(note) }.getOrElse {
                    // Pas d'outil appelé : on considère que Claude a terminé et dit pourquoi.
                    Action.Done(note.ifBlank { "Je ne sais pas quoi faire." }, success = note.isNotBlank())
                }, brain = brainName)
            val json = JSONObject(jsonOf(toolUse._input()))
            json.put("action", toolUse.name())
            return Decision(ActionParser.fromJson(json), note = note, brain = brainName, seen = ActionParser.seen(json))
        }

        private val MAPPER = com.fasterxml.jackson.databind.ObjectMapper()

        private fun jsonOf(v: JsonValue): String = MAPPER.writeValueAsString(v.convert(Any::class.java) ?: emptyMap<String, Any>())

        private fun tool(name: String, description: String, props: Map<String, Map<String, Any>>, required: List<String>): BetaTool {
            // Chaque outil demande d'abord ce que Claude voit et ce qu'il compte faire : l'utilisateur les lit.
            val all = linkedMapOf<String, Map<String, Any>>(
                "vu" to mapOf("type" to "string", "description" to "Ce que montre l'écran, où on en est, en une phrase."),
                "intention" to mapOf("type" to "string", "description" to "« Je vais … pour … », en une phrase."),
            ) + props
            return BetaTool.builder()
                .name(name)
                .description(description)
                .inputSchema(BetaTool.InputSchema.builder()
                    .properties(BetaTool.InputSchema.Properties.builder().apply {
                        all.forEach { (k, v) -> putAdditionalProperty(k, JsonValue.from(v)) }
                    }.build())
                    .required(listOf("vu") + (if (name == "termine" || name == "abandon") emptyList() else listOf("intention")) + required)
                    .build())
                .build()
        }

        private val INT = mapOf("type" to "integer")
        private val ELEMENT = mapOf("type" to "integer", "description" to "Numéro de l'élément à l'écran, entre crochets.")

        val TOOLS = listOf(
            tool("toucher", "Toucher un élément de l'écran (par son numéro), ou un point x,y en pixels de l'écran.",
                mapOf("element" to ELEMENT, "x" to INT, "y" to INT), emptyList()),
            tool("appui_long", "Appui long sur un élément (par son numéro) ou un point x,y.",
                mapOf("element" to ELEMENT, "x" to INT, "y" to INT), emptyList()),
            tool("ecrire", "Écrire du texte dans un champ (remplace son contenu). valider=true appuie ensuite sur Entrée (rechercher, envoyer).",
                mapOf("element" to ELEMENT, "texte" to mapOf("type" to "string"), "valider" to mapOf("type" to "boolean")), listOf("texte")),
            tool("defiler", "Faire défiler l'écran ou une liste pour voir la suite.",
                mapOf("direction" to mapOf("type" to "string", "enum" to listOf("bas", "haut", "gauche", "droite")), "element" to ELEMENT), listOf("direction")),
            tool("glisser", "Glisser le doigt d'un point à un autre (pixels de l'écran).",
                mapOf("x1" to INT, "y1" to INT, "x2" to INT, "y2" to INT), listOf("x1", "y1", "x2", "y2")),
            tool("retour", "Bouton Retour d'Android.", emptyMap(), emptyList()),
            tool("accueil", "Revenir à l'écran d'accueil.", emptyMap(), emptyList()),
            tool("notifications", "Ouvrir le volet des notifications.", emptyMap(), emptyList()),
            tool("ouvrir_appli", "Ouvrir une appli installée par son nom.", mapOf("appli" to mapOf("type" to "string")), listOf("appli")),
            tool("attendre", "Attendre que l'écran finisse de charger.", mapOf("secondes" to INT), emptyList()),
            tool("question", "Poser une question à l'utilisateur quand une information ou un choix manque.",
                mapOf("question" to mapOf("type" to "string")), listOf("question")),
            tool("termine", "L'objectif est atteint : résumer en une phrase ce qui a été fait.",
                mapOf("message" to mapOf("type" to "string")), listOf("message")),
            tool("abandon", "L'objectif est impossible : expliquer pourquoi en une phrase.",
                mapOf("message" to mapOf("type" to "string")), listOf("message")),
        )
    }
}
