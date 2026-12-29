package com.sotaytuvung.app.domain.exercise

import com.sotaytuvung.app.data.local.ExerciseEntity
import com.sotaytuvung.app.data.local.VocabCardEntity
import java.util.Locale

data class McqItem(
    val id: String,
    val prompt: String,
    val subtitle: String?,
    val baseWord: String,
    val correctAnswer: String,
    val acceptedAnswers: List<String>,
    val options: List<String>,
    val formHint: String?,
    val linkedCard: VocabCardEntity?,
    val isFromExerciseSheet: Boolean
)

data class FillBlankItem(
    val id: String,
    val question: String,
    val baseWord: String,
    val acceptedAnswers: List<String>,
    val primaryAnswer: String,
    val formHint: String?,
    val linkedCard: VocabCardEntity?,
    val isFromExerciseSheet: Boolean
)

data class TypingItem(
    val card: VocabCardEntity,
    val acceptedAnswers: List<String>
)

object AnswerMatcher {
    private val trailingPunctuationRegex = Regex("[.,!?;:。，！？；：]+$")

    fun normalize(raw: String): String {
        return raw
            .trim()
            .lowercase(Locale.ROOT)
            .replace(Regex("\\s+"), " ")
            .replace(trailingPunctuationRegex, "")
            .trim()
    }

    fun splitAcceptedAnswers(rawAnswer: String): List<String> {
        return rawAnswer
            .split('/')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .ifEmpty { listOf(rawAnswer.trim()) }
    }

    fun isCorrect(userInput: String, acceptedAnswers: List<String>): Boolean {
        val normInput = normalize(userInput)
        if (normInput.isEmpty()) return false
        return acceptedAnswers.any { normalize(it) == normInput }
    }

    fun firstLetterHint(word: String): String {
        val clean = word.trim()
        if (clean.isEmpty()) return ""
        val first = clean.first()
        val masked = clean.drop(1).map { ch ->
            when {
                ch.isWhitespace() -> ' '
                ch == '-' || ch == '\'' -> ch
                else -> '_'
            }
        }.joinToString(" ")
        return if (masked.isEmpty()) first.toString() else "$first $masked"
    }

    /**
     * Progressive hint for 3x repetition typing:
     * - step 1: full word visible
     * - step 2: first letter + underscores
     * - step 3: empty (meaning only)
     */
    fun repeatHint(word: String, step: Int): String? = when (step) {
        1 -> word.trim()
        2 -> firstLetterHint(word)
        else -> null
    }
}

object ExerciseGenerator {

    fun buildMcqItems(
        deckCards: List<VocabCardEntity>,
        projectCards: List<VocabCardEntity>,
        exercises: List<ExerciseEntity>
    ): List<McqItem> {
        val cardByWord = deckCards.associateBy { AnswerMatcher.normalize(it.word) }
        val mcqExercises = exercises.filter {
            it.type.equals("both", ignoreCase = true) || it.type.equals("mcq", ignoreCase = true)
        }

        if (mcqExercises.isNotEmpty()) {
            val wordPool = (deckCards.map { it.word } + projectCards.map { it.word })
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .distinctBy { AnswerMatcher.normalize(it) }

            return mcqExercises.mapIndexed { idx, ex ->
                val accepted = AnswerMatcher.splitAcceptedAnswers(ex.answer)
                val primary = accepted.first()
                val rawDistractors = ex.distractors
                    ?.split('|')
                    ?.map { it.trim() }
                    ?.filter { it.isNotEmpty() }
                    .orEmpty()

                val chosenDistractors = if (rawDistractors.size >= 3) {
                    rawDistractors.take(3)
                } else {
                    val autoPool = wordPool.filter { candidate ->
                        val norm = AnswerMatcher.normalize(candidate)
                        norm != AnswerMatcher.normalize(primary) &&
                            norm != AnswerMatcher.normalize(ex.baseWord) &&
                            rawDistractors.none { AnswerMatcher.normalize(it) == norm }
                    }.shuffled()
                    (rawDistractors + autoPool).take(3)
                }

                val options = (listOf(primary) + chosenDistractors).distinctBy {
                    AnswerMatcher.normalize(it)
                }.shuffled()

                val linked = cardByWord[AnswerMatcher.normalize(ex.baseWord)]
                    ?: cardByWord[AnswerMatcher.normalize(primary)]

                McqItem(
                    id = "ex_mcq_${ex.id}_$idx",
                    prompt = ex.question,
                    subtitle = linked?.meaning,
                    baseWord = ex.baseWord,
                    correctAnswer = primary,
                    acceptedAnswers = accepted,
                    options = options,
                    formHint = ex.formHint,
                    linkedCard = linked,
                    isFromExerciseSheet = true
                )
            }
        }

        // Fallback: auto-generate word -> Vietnamese meaning MCQs from vocab_cards
        val meaningPool = (projectCards + deckCards)
            .map { it.meaning.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { AnswerMatcher.normalize(it) }

        return deckCards.mapIndexed { idx, card ->
            val distractors = meaningPool.filter {
                AnswerMatcher.normalize(it) != AnswerMatcher.normalize(card.meaning)
            }.shuffled().take(3)
            val options = (listOf(card.meaning) + distractors).shuffled()

            McqItem(
                id = "auto_mcq_${card.id}_$idx",
                prompt = card.word,
                subtitle = card.phonetic ?: card.pos,
                baseWord = card.word,
                correctAnswer = card.meaning,
                acceptedAnswers = listOf(card.meaning),
                options = options,
                formHint = card.pos,
                linkedCard = card,
                isFromExerciseSheet = false
            )
        }
    }

    fun buildFillBlankItems(
        deckCards: List<VocabCardEntity>,
        exercises: List<ExerciseEntity>
    ): Pair<List<FillBlankItem>, List<String>> {
        val cardByWord = deckCards.associateBy { AnswerMatcher.normalize(it.word) }
        val fillExercises = exercises.filter {
            it.type.equals("both", ignoreCase = true) || it.type.equals("fill_blank", ignoreCase = true)
        }

        val items = if (fillExercises.isNotEmpty()) {
            fillExercises.mapIndexed { idx, ex ->
                val accepted = AnswerMatcher.splitAcceptedAnswers(ex.answer)
                val linked = cardByWord[AnswerMatcher.normalize(ex.baseWord)]
                    ?: cardByWord[AnswerMatcher.normalize(accepted.first())]
                FillBlankItem(
                    id = "ex_fill_${ex.id}_$idx",
                    question = ex.question,
                    baseWord = ex.baseWord,
                    acceptedAnswers = accepted,
                    primaryAnswer = accepted.first(),
                    formHint = ex.formHint,
                    linkedCard = linked,
                    isFromExerciseSheet = true
                )
            }
        } else {
            // Auto-generate from cards that have example sentences containing the word
            deckCards.mapNotNull { card ->
                val example = card.example?.trim().orEmpty()
                if (example.isEmpty()) return@mapNotNull null
                val regex = Regex(Regex.escape(card.word.trim()), RegexOption.IGNORE_CASE)
                val masked = if (regex.containsMatchIn(example)) {
                    regex.replaceFirst(example, "___")
                } else {
                    return@mapNotNull null
                }
                FillBlankItem(
                    id = "auto_fill_${card.id}",
                    question = masked,
                    baseWord = card.word,
                    acceptedAnswers = AnswerMatcher.splitAcceptedAnswers(card.word),
                    primaryAnswer = card.word,
                    formHint = card.pos,
                    linkedCard = card,
                    isFromExerciseSheet = false
                )
            }
        }

        val wordBank = items
            .map { it.baseWord.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { AnswerMatcher.normalize(it) }
            .shuffled()

        return items to wordBank
    }

    fun buildTypingItems(deckCards: List<VocabCardEntity>): List<TypingItem> {
        return deckCards.map { card ->
            TypingItem(
                card = card,
                acceptedAnswers = AnswerMatcher.splitAcceptedAnswers(card.word)
            )
        }
    }
}
