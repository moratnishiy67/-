package com.example.domain

import kotlin.math.floor

data class BaseEntry(
    val ru: String,
    val dr: String,
    val kind: String = "",
    val inv: String? = null,
)

data class DictionaryDisplayItem(
    val id: String,
    val ru: String,
    val drFormatted: String,
    val searchKey: String,
    val isCustom: Boolean,
    val customId: Long? = null,
)

data class WordChip(
    val source: String,
    val result: String,
) {
    val changed: Boolean get() = source != result
}

data class TranslationResult(
    val text: String,
    val words: List<WordChip>,
)

data class ExamplePhrase(
    val text: String,
    val toDrun: Boolean,
)

class DrunskyTranslatorEngine(
    customWords: List<Pair<String, String>> = emptyList(),
) {
    private data class ForwardEntry(
        val values: List<String>,
        val inv: List<String>?,
    )

    private data class NounParsed(
        val type: String,
        val stem: String,
    )

    private val forwardMap = HashMap<String, ForwardEntry>()
    private val reverseMap = HashMap<String, String>()
    private val deferredReverse = ArrayList<Pair<String, String>>()
    private var maxPhraseLen = 1

    init {
        buildBaseDictionary()
        for ((dk, ru) in deferredReverse) {
            if (!reverseMap.containsKey(dk)) {
                reverseMap[dk] = ru
            }
        }
        deferredReverse.clear()
        // Replicate JS order: saved.forEach(row => { addWord(ru, dr); mine.push(row); })
        // Older entries applied first, newer entries override if identical.
        customWords.asReversed().forEach { (ru, dr) ->
            put(ru = ru, values = listOf(dr), inv = null, force = true)
        }
    }

    private fun put(
        ru: String,
        values: List<String>,
        inv: List<String>? = null,
        force: Boolean = false,
    ) {
        val k = norm(ru)
        if (k.isEmpty()) return
        if (force || !forwardMap.containsKey(k)) {
            forwardMap[k] = ForwardEntry(values = values, inv = inv)
        }
        val wordsCount = k.split(' ').size
        if (wordsCount > maxPhraseLen) {
            maxPhraseLen = wordsCount
        }
        for (d in values) {
            val dk = norm(d)
            if (force || !reverseMap.containsKey(dk)) {
                reverseMap[dk] = ru
            }
        }
        inv?.forEach { d ->
            val dk = norm(d)
            if (force) {
                reverseMap[dk] = ru
            } else {
                deferredReverse.add(dk to ru)
            }
        }
    }

    private fun parseNoun(w: String): NounParsed {
        val last = if (w.isNotEmpty()) w.last().toString() else ""
        val type = when (last) {
            "а" -> "f"
            "я" -> "y"
            "ь" -> "s"
            else -> "m"
        }
        val stem = if (type == "m") w else w.dropLast(1)
        return NounParsed(type = type, stem = stem)
    }

    private fun declineForm(parsed: NounParsed, index: Int, overrideType: String? = null): String {
        val type = overrideType ?: parsed.type
        var ending = ENDINGS[type]?.get(index) ?: ""
        val tail = if (parsed.stem.isNotEmpty()) parsed.stem.last().toString() else ""
        if (ending.startsWith("ы") && GUTTERAL_OR_HUSHING.containsMatchIn(tail)) {
            ending = "и" + ending.substring(1)
        }
        if (ending == "ом" && HUSHING_OR_TS.containsMatchIn(tail)) {
            ending = "ем"
        }
        return parsed.stem + ending
    }

    private fun buildBaseDictionary() {
        for (row in BASE_ENTRIES) {
            val drs = row.dr.split("|")
            val ruVariants = row.ru.split("/")
            for (ru in ruVariants) {
                when (row.kind) {
                    "n" -> {
                        val a = parseNoun(ru)
                        val b = parseNoun(drs[0])
                        val other = when (b.type) {
                            "m" -> "f"
                            "f" -> "m"
                            else -> null
                        }
                        val count = ENDINGS["m"]?.size ?: 0
                        for (i in 0 until count) {
                            put(
                                ru = declineForm(a, i),
                                values = listOf(declineForm(b, i)),
                                inv = other?.let { listOf(declineForm(b, i, it)) },
                            )
                        }
                    }

                    "a" -> {
                        val s = ru.dropLast(2)
                        val d = drs[0].dropLast(2)
                        for (ending in ADJECTIVE_ENDINGS) {
                            val invEnding = when (ending) {
                                "ый" -> "ая"
                                "ая" -> "ый"
                                else -> null
                            }
                            put(
                                ru = s + ending,
                                values = listOf(d + ending),
                                inv = invEnding?.let { listOf(d + it) },
                            )
                        }
                    }

                    else -> {
                        put(
                            ru = ru,
                            values = drs,
                            inv = row.inv?.let { listOf(it) },
                        )
                    }
                }
            }
        }

        for (pair in EXTRA_FORMS.split(' ')) {
            val split = pair.split('=')
            if (split.size == 2) {
                put(ru = split[0], values = listOf(split[1]))
            }
        }
    }

    private fun rnd(key: String, seed: Int): Double {
        var x = FNV_OFFSET_BASIS xor seed
        for (c in key) {
            x = (x xor c.code) * FNV_PRIME
        }
        x = (x xor (x / 65536)) * AVALANCHE_PRIME
        val rem = x % 1000
        return (if (rem < 0) -rem else rem) / 1000.0
    }

    private fun hit(key: String, p: Double, seed: Int): Boolean {
        return floor(rnd(key, seed) + p).toInt() == 1
    }

    private fun <T> pick(list: List<T>, key: String, seed: Int): T {
        val idx = floor(rnd(key, seed) * list.size).toInt().coerceIn(0, list.lastIndex)
        return list[idx]
    }

    private fun cased(src: String, out: String): String {
        if (src.isEmpty() || out.isEmpty()) return out
        if (src.length != 1 && src == src.uppercase()) {
            return out.uppercase()
        }
        if (src[0] != src[0].lowercaseChar()) {
            return cap(out)
        }
        return out
    }

    private fun mutate(w: String, prev: String, p: Double, key: String, seed: Int): String {
        var s = w
        if (hit("${key}g", p * 0.7, seed)) {
            s = when {
                (prev == "с" || prev == "со") && ENDS_WITH_OM.containsMatchIn(s) ->
                    s.dropLast(2) + "ой"
                ENDS_WITH_YJ_IJ.containsMatchIn(s) ->
                    s.dropLast(2) + "ая"
                ENDS_WITH_AJA.containsMatchIn(s) ->
                    s.dropLast(2) + "ый"
                ENDS_WITH_LSJA.containsMatchIn(s) ->
                    s.dropLast(2) + "ась"
                ENDS_WITH_LAS.containsMatchIn(s) ->
                    s.dropLast(3) + "ся"
                ENDS_WITH_VOWEL_LA.containsMatchIn(s) ->
                    s.dropLast(1)
                ENDS_WITH_VOWEL_L.containsMatchIn(s) ->
                    s + "а"
                else -> s
            }
        }
        if (hit("${key}l", p, seed)) {
            val spots = ArrayList<Int>()
            for (i in s.indices) {
                val c = s[i]
                val before = if (i > 0) s[i - 1].toString() else ""
                val after = if (i + 1 < s.length) s[i + 1].toString() else ""
                val canSoftenT = c == 'т' && (
                    i == 0 ||
                        ALL_RU_VOWELS.containsMatchIn(before) ||
                        HARD_RU_VOWELS.containsMatchIn(after)
                    )
                if (canSoftenT || c == 'д' || (c == 'и' && hit("${key}i", 0.3, seed))) {
                    spots.add(i)
                }
            }
            if (spots.isNotEmpty()) {
                val n = pick(spots, "${key}s", seed)
                val replacement = when (s[n]) {
                    'т' -> 'ь'
                    'д' -> 'ж'
                    'и' -> 'i'
                    else -> s[n]
                }
                s = s.substring(0, n) + replacement + s.substring(n + 1)
            }
        }
        return s
    }

    private fun restore(w: String): String {
        if (!CYRILLIC_LOWER.containsMatchIn(w)) return w
        val replacedI = w.replace('i', 'и')
        val restoredT = buildString(replacedI.length) {
            for (i in replacedI.indices) {
                val c = replacedI[i]
                if (c != 'ь') {
                    append(c)
                } else {
                    val before = if (i > 0) replacedI[i - 1].toString() else ""
                    val after = if (i + 1 < replacedI.length) replacedI[i + 1].toString() else ""
                    val shouldBeT = i == 0 ||
                        ALL_RU_VOWELS.containsMatchIn(before) ||
                        HARD_RU_VOWELS.containsMatchIn(after)
                    append(if (shouldBeT) 'т' else c)
                }
            }
        }
        return if (!KEEP_ZH_REGEX.containsMatchIn(restoredT)) {
            restoredT.replace('ж', 'д')
        } else {
            restoredT
        }
    }

    private fun splitKeepingTokens(text: String): List<String> {
        val result = ArrayList<String>()
        var lastIndex = 0
        for (match in WORD_REGEX.findAll(text)) {
            result.add(text.substring(lastIndex, match.range.first))
            result.add(match.value)
            lastIndex = match.range.last + 1
        }
        result.add(text.substring(lastIndex))
        return result
    }

    fun translate(
        text: String,
        levelPercent: Int,
        toDrun: Boolean,
        seed: Int,
    ): TranslationResult {
        if (text.isEmpty()) {
            return TranslationResult(text = "", words = emptyList())
        }
        val parts = splitKeepingTokens(text)
        val out = StringBuilder(text.length + 16)
        val words = ArrayList<WordChip>()
        val p = levelPercent.coerceIn(0, 100) / 100.0
        var i = 1
        var prev = ""
        out.append(parts[0])

        while (i < parts.size) {
            var src = parts[i]
            var key = norm(src)
            var used = 1
            var n = if (toDrun) maxPhraseLen else 1

            while (n > 1) {
                val seq = ArrayList<String>(n)
                seq.add(parts[i])
                var ok = true
                var k = 1
                while (k < n) {
                    val sepIdx = i + 2 * k - 1
                    val nextIdx = i + 2 * k
                    if (nextIdx >= parts.size || !WHITESPACE_ONLY.matches(parts[sepIdx])) {
                        ok = false
                        break
                    }
                    seq.add(parts[nextIdx])
                    k++
                }
                if (ok) {
                    val candidateJoined = seq.joinToString(" ")
                    val candidateKey = norm(candidateJoined)
                    if (forwardMap.containsKey(candidateKey)) {
                        used = n
                        key = candidateKey
                        src = candidateJoined
                        break
                    }
                }
                n--
            }

            val tag = "$i$key"
            var res = if (toDrun) {
                val entry = forwardMap[key]
                if (entry != null) {
                    if (entry.inv != null && hit("${tag}g", p, seed)) {
                        pick(entry.inv, tag, seed)
                    } else {
                        pick(entry.values, tag, seed)
                    }
                } else {
                    if (p > 0.0) mutate(key, prev, p, tag, seed) else src.lowercase()
                }
            } else {
                // "на" перед другим словом это обычный предлог
                val isPreposition = key == "на" &&
                    i + 2 < parts.size &&
                    WHITESPACE_ONLY.matches(parts[i + 1])
                if (isPreposition) {
                    key
                } else {
                    reverseMap[key] ?: run {
                        val back = restore(key)
                        reverseMap[back] ?: back
                    }
                }
            }

            res = if (norm(res) == key) src else cased(src, res)
            words.add(WordChip(source = src, result = res))
            prev = key
            i += 2 * used
            out.append(res)
            if (i - 1 < parts.size) {
                out.append(parts[i - 1])
            }
        }

        return TranslationResult(text = out.toString(), words = words)
    }

    companion object {
        const val DEFAULT_LEVEL = 25
        const val DEFAULT_SAMPLE_INPUT = "Привет, друг! Я сегодня купил вкусный виноград"

        private const val FNV_OFFSET_BASIS = -2128831035 // 2166136261u.toInt()
        private const val FNV_PRIME = 16777619
        private const val AVALANCHE_PRIME = -2048144777 // 2246822519u.toInt()

        private val WORD_REGEX = Regex("[a-zа-яё]+", RegexOption.IGNORE_CASE)
        private val WHITESPACE_ONLY = Regex("^\\s+$")
        private val MULTI_SPACE = Regex("\\s+")
        private val CYRILLIC_LOWER = Regex("[а-я]")
        private val ALL_RU_VOWELS = Regex("[аеиоуыэюя]")
        private val HARD_RU_VOWELS = Regex("[ауыэ]")
        private val GUTTERAL_OR_HUSHING = Regex("[гкхжшщч]")
        private val HUSHING_OR_TS = Regex("[жшщчц]")

        private val ENDS_WITH_OM = Regex("..ом$")
        private val ENDS_WITH_YJ_IJ = Regex("...(ый|ий)$")
        private val ENDS_WITH_AJA = Regex("...ая$")
        private val ENDS_WITH_LSJA = Regex("лся$")
        private val ENDS_WITH_LAS = Regex("лась$")
        private val ENDS_WITH_VOWEL_LA = Regex(".[аеиуя]ла$")
        private val ENDS_WITH_VOWEL_L = Regex(".[аеиуя]л$")

        private val KEEP_ZH_REGEX = Regex(
            "^(уже?\$|муж|нож|чуж|жи|жд|жар)|жив|жиз|жд|мож|нуж|тож|даж|меж|тяж|свеж|держ|леж|беж|каж"
        )

        private val ENDINGS = mapOf(
            "m" to listOf("", "а", "у", "", "ом", "е", "ы", "ов", "ам", "ами", "ах"),
            "f" to listOf("а", "ы", "е", "у", "ой", "е", "ы", "", "ам", "ами", "ах"),
            "y" to listOf("я", "и", "е", "ю", "ей", "е", "и", "ей", "ям", "ями", "ях"),
            "s" to listOf("ь", "и", "и", "ь", "ью", "и", "и", "ей", "ям", "ями", "ях"),
        )

        private val ADJECTIVE_ENDINGS = listOf(
            "ый", "ого", "ому", "ым", "ом", "ая", "ой", "ую", "ое", "ые", "ых", "ыми",
        )

        fun norm(s: String): String {
            return s.lowercase()
                .replace('ё', 'е')
                .trim()
                .replace(MULTI_SPACE, " ")
        }

        private fun cap(s: String): String {
            return if (s.isEmpty()) s else s[0].uppercaseChar() + s.substring(1)
        }

        val BASE_ENTRIES: List<BaseEntry> = listOf(
            BaseEntry("вкусно и точка", "вкусочка"),
            BaseEntry("да", "жп|жа|жк|ба|юа"),
            BaseEntry("нет", "нiт"),
            BaseEntry("я", "ч"),
            BaseEntry("автобус", "абоба", "n"),
            BaseEntry("делай", "желй"),
            BaseEntry("делайте", "желйте"),
            BaseEntry("пока", "дос"),
            BaseEntry("отпустили", "отпкстилиг"),
            BaseEntry("вообще", "ваде"),
            BaseEntry("жена", "жинька", "n"),
            BaseEntry("буквально", "буква"),
            BaseEntry("замерзну", "змерзну"),
            BaseEntry("вкусный", "вкагый", "a"),
            BaseEntry("диван", "двиан", "n"),
            BaseEntry("деньги", "беньги"),
            BaseEntry("виноград", "виноват", "n"),
            BaseEntry("списки", "сиськи"),
            BaseEntry("диски", "сиськи"),
            BaseEntry("посмеялся", "посмеяйца", "", "посмеяйцала"),
            BaseEntry("посмеялась", "посмеяйцала", "", "посмеяйца"),
            BaseEntry("покупай", "покпуйа"),
            BaseEntry("самолет", "саломет", "n"),
            BaseEntry("самокат", "сакамат", "n"),
            BaseEntry("друг", "друн", "n"),
            BaseEntry("фонарик", "лихтарик", "n"),
            BaseEntry("дисковод", "сиськовод", "n"),
            BaseEntry("привет", "на"),
            BaseEntry("пополнить", "поподнить"),
            BaseEntry("батя/папа", "батч", "n"),
            BaseEntry("отец", "батч"),
            BaseEntry("мама", "мамность", "n"),
            BaseEntry("машина/машинка", "машонка", "n"),
            BaseEntry("дом", "жом", "n"),
            BaseEntry("Марат", "Морад", "n"),
            BaseEntry("Костя", "Крис", "n"),
            BaseEntry("Кирилл/Кирил", "Эрин", "n"),
            BaseEntry("пополнение", "переполнение"),
            BaseEntry("думать", "жумать"),
            BaseEntry("так", "тау"),
            BaseEntry("сегодня", "седня"),
            BaseEntry("дед", "дод", "n"),
            BaseEntry("долбаеб/долбоеб", "долбаб", "n"),
            BaseEntry("нищий", "нидий|нижий"),
            BaseEntry("нищета", "нищита", "n"),
            BaseEntry("понял", "пон"),
            BaseEntry("кстати", "кста"),
            BaseEntry("понедельник", "пон"),
            BaseEntry("попугай", "попукай"),
            BaseEntry("пораньше", "поранье"),
            BaseEntry("Таскира/биологичка", "тазик", "n"),
            BaseEntry("Светлана/Светка", "Светик", "n"),
            BaseEntry("телефон/тел", "телифон", "n"),
            BaseEntry("если", "ес"),
            BaseEntry("гений", "гей|гелий"),
            BaseEntry("Gemini/гемини", "гесини"),
        )

        private const val EXTRA_FORMS =
            "друзья=друны друзей=друнов друзьям=друнам друзьями=друнами " +
                "мать=мамность матери=мамности матерью=мамностью " +
                "отца=батча отцу=батчу отцом=батчем " +
                "деньгами=беньгами денег=бенег " +
                "списков=сисек списками=сиськами дисков=сисек " +
                "поняла=пон поняли=пон посмеялись=посмеяйцы отпустил=отпкстилг " +
                "думаю=жумаю думаешь=жумаешь думает=жумает думаем=жумаем думают=жумают " +
                "думал=жумал думала=жумала " +
                "замерзнешь=змерзнешь замерзнет=змерзнет " +
                "попугая=попукая попугаю=попукаю попугаи=попукаи " +
                "гения=гея гению=гею нищая=нидяя нищие=нидие"

        val EXAMPLES: List<ExamplePhrase> = listOf(
            ExamplePhrase("Привет, друг, я сегодня купил вкусный виноград", toDrun = true),
            ExamplePhrase("Мама, делай что хочешь, а я пока посмеялся с другом", toDrun = true),
            ExamplePhrase("Если дед отпустили, покупай самолет и самокат", toDrun = true),
            ExamplePhrase("Вкусно и точка? Да, кстати, вообще да", toDrun = true),
            ExamplePhrase("На, друн! Ч седня купил вкагый виноват", toDrun = false),
            ExamplePhrase("Мамность, желй эьо, а ч дос посмеяйца с друной", toDrun = false),
            ExamplePhrase("Батч пон, где эьа машонка? Около жома", toDrun = false),
            ExamplePhrase("Нiт, ч змерзну на двиане", toDrun = false),
        )
    }
}
