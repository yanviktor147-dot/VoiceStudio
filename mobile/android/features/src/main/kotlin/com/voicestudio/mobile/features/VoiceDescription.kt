package com.voicestudio.mobile.features

/**
 * Свободное описание голоса → параметры голосового дизайна.
 *
 * Точный порт десктопного маппера `backend/core/describe_voice.py` (issue #317):
 * детерминированный матчер по таблицам синонимов, без модели и без сети.
 * Порядок правил внутри категории решает, какой токен победит — более
 * специфичные фразы должны идти раньше общих ("very deep" → very low pitch,
 * а не low pitch).
 *
 * В отличие от десктопа здесь нет `matched` (UI его не показывает), но
 * `unmatched` сохранён: он нужен, чтобы честно сказать пользователю, какие
 * слова движок не понял, вместо молчаливого игнорирования.
 */
object VoiceDescription {

    /** Категории в каноническом порядке — как у движка и как в design.json. */
    val CATEGORY_ORDER = listOf(
        "Gender", "Age", "Pitch", "Style", "EnglishAccent", "ChineseDialect",
    )

    data class Result(
        /** Категория → токен, "Auto" если ничего не найдено. */
        val attrs: Map<String, String>,
        /** Валидная для движка строка инструкции (может быть пустой). */
        val instruct: String,
        /** Фрагменты текста, которые ни во что не отобразились. */
        val unmatched: List<String>,
    )

    // ── Пиньинь / латиница → токены китайских диалектов ───────────────────────
    private val DIALECT_PINYIN = mapOf(
        "henan" to "河南话",
        "shaanxi" to "陕西话",
        "sichuan" to "四川话",
        "szechuan" to "四川话",
        "guizhou" to "贵州话",
        "yunnan" to "云南话",
        "guilin" to "桂林话",
        "jinan" to "济南话",
        "shijiazhuang" to "石家庄话",
        "gansu" to "甘肃话",
        "ningxia" to "宁夏话",
        "qingdao" to "青岛话",
        "dongbei" to "东北话",
        "northeastern chinese" to "东北话",
    )

    private val DIALECTS = DIALECT_PINYIN.values.toSet()

    /** Китайские написания канонических токенов (движок принимает и их). */
    private val EN_TO_ZH = mapOf(
        "male" to "男",
        "female" to "女",
        "child" to "儿童",
        "teenager" to "少年",
        "young adult" to "青年",
        "middle-aged" to "中年",
        "elderly" to "老年",
        "very low pitch" to "极低音调",
        "low pitch" to "低音调",
        "moderate pitch" to "中音调",
        "high pitch" to "高音调",
        "very high pitch" to "极高音调",
        "whisper" to "耳语",
    )

    // ── Таблицы синонимов ─────────────────────────────────────────────────────
    // Порядок правил внутри списка — значимый, ровно как на десктопе.

    private val GENDER_RULES = listOf(
        "female" to listOf(
            "female", "woman", "women", "lady", "ladies", "girl", "girls",
            "feminine", "gal", "grandma", "grandmother", "granny", "mother",
            "mom", "mum", "aunt", "auntie", "queen", "princess", "actress",
            "she", "her",
        ),
        "male" to listOf(
            "male", "man", "men", "guy", "guys", "boy", "boys", "masculine",
            "gentleman", "gentlemen", "dude", "grandpa", "grandfather", "father",
            "dad", "uncle", "king", "prince", "actor", "he", "him", "his",
        ),
    )

    // "child" раньше "young adult", чтобы "young child" давал child;
    // "middle-aged" раньше "elderly", чтобы "aged" не срабатывал внутри дефиса;
    // "elderly" раньше "young adult", чтобы слова про бабушек не проваливались.
    private val AGE_RULES = listOf(
        "child" to listOf(
            "child", "children", "kid", "kiddo", "toddler", "little boy",
            "little girl", "young boy", "young girl", "small child", "childlike",
        ),
        "teenager" to listOf("teenager", "teen", "teenage", "adolescent"),
        "middle-aged" to listOf(
            "middle-aged", "middle aged", "middle age", "midlife", "forties",
            "fifties", "sixties", "mature",
        ),
        "elderly" to listOf(
            "elderly", "old man", "old woman", "old lady", "older man",
            "older woman", "elder", "senior", "aged", "grandpa", "grandfather",
            "grandma", "grandmother", "granny", "retired", "seventies",
            "eighties", "nineties", "old",
        ),
        "young adult" to listOf(
            "young adult", "young woman", "young man", "young lady", "youthful",
            "twenties", "thirties", "college", "young",
        ),
    )

    // "very …" раньше обычных вариантов, чтобы "very deep" не остановился на
    // "deep". Голые "low"/"high" считаются только рядом со словом про голос,
    // иначе ловится "high quality".
    private val PITCH_RULES = listOf(
        "very low pitch" to listOf(
            "very low pitch", "very low-pitched", "very low pitched",
            "very low voice", "very low tone", "very deep", "extremely deep",
            "extremely low", "ultra deep", "booming",
        ),
        "very high pitch" to listOf(
            "very high pitch", "very high-pitched", "very high pitched",
            "very high voice", "very high tone", "extremely high", "squeaky",
            "shrill", "falsetto", "chipmunk",
        ),
        "low pitch" to listOf(
            "low pitch", "low-pitched", "low pitched", "low voice", "low tone",
            "low register", "deep", "deeper", "bass", "baritone", "husky",
        ),
        "high pitch" to listOf(
            "high pitch", "high-pitched", "high pitched", "high voice",
            "high tone", "high register", "soprano",
        ),
        "moderate pitch" to listOf(
            "moderate pitch", "medium pitch", "medium-pitched", "medium pitched",
            "mid-range", "midrange", "average pitch", "moderate",
        ),
    )

    private val STYLE_RULES = listOf(
        "whisper" to listOf(
            "whisper", "whispering", "whispered", "whispery", "hushed",
            "breathy", "soft-spoken", "soft spoken",
        ),
    )

    // Голое "english" — это язык, поэтому на британский акцент ведёт только
    // явное "english accent". "chinese" — акцент, а не диалект.
    private val ACCENT_RULES = listOf(
        "american accent" to listOf(
            "american", "america", "usa", "us accent", "midwestern",
            "californian", "new york",
        ),
        "british accent" to listOf(
            "british", "britain", "english accent", "england", "uk accent",
            "london", "cockney", "posh", "received pronunciation",
        ),
        "australian accent" to listOf("australian", "australia", "aussie"),
        "canadian accent" to listOf("canadian", "canada"),
        "indian accent" to listOf("indian", "india"),
        "chinese accent" to listOf("chinese accent", "chinese-accented", "chinese"),
        "korean accent" to listOf("korean", "korea"),
        "japanese accent" to listOf("japanese", "japan"),
        "portuguese accent" to listOf("portuguese", "portugal", "brazilian", "brazil"),
        "russian accent" to listOf("russian", "russia"),
    )

    private val DIALECT_RULES = DIALECTS.sorted().map { token ->
        token to DIALECT_PINYIN.filterValues { it == token }.keys.toList()
    }

    private val RULES = linkedMapOf(
        "Gender" to GENDER_RULES,
        "Age" to AGE_RULES,
        "Pitch" to PITCH_RULES,
        "Style" to STYLE_RULES,
        "EnglishAccent" to ACCENT_RULES,
        "ChineseDialect" to DIALECT_RULES,
    )

    // ── Компиляция фраз в регулярки ──────────────────────────────────────────
    private val ZH = Regex("[\\u4e00-\\u9fff]")

    /**
     * Латиница получает границы слова (чтобы "male" не срабатывал внутри
     * "female", а "old" внутри "bold") и гибкий разделитель: пробел или дефис,
     * поэтому "middle aged" совпадает и с "middle-aged". Иероглифы ищутся
     * простой подстрокой — границы слова без пробелов бессмысленны.
     */
    private fun compilePhrase(phrase: String): Regex {
        if (ZH.containsMatchIn(phrase)) return Regex(Regex.escape(phrase))
        val parts = phrase.split(Regex("[ -]+")).filter { it.isNotEmpty() }
        val body = parts.joinToString("[\\s\\-]+") { Regex.escape(it) }
        return Regex("\\b$body\\b")
    }

    private class Rule(val token: String, val patterns: List<Regex>)

    private val COMPILED: Map<String, List<Rule>> = RULES.mapValues { (_, rules) ->
        rules.map { (token, phrases) ->
            // Китайское написание токена и сам токен тоже считаются фразой —
            // ровно как в десктопном _compiled_rules().
            val pats = phrases.toMutableList()
            EN_TO_ZH[token]?.let { pats.add(it) }
            if (token !in pats) pats.add(token)
            Rule(token, pats.map { compilePhrase(it) })
        }
    }

    // "<N> years old", "<N>-year-old", "<N> yo", "aged <N>", "age: <N>".
    // Идёт до правил по словам, чтобы хвостовое "old" не ушло в elderly.
    private val AGE_NUM = Regex(
        "\\b(\\d{1,3})(?:[\\s\\-]*(?:years?|yrs?|yr)[\\s\\-]*old|[\\s\\-]*(?:yo|y/o))\\b" +
            "|\\baged?\\s*(?::\\s*)?(\\d{1,3})\\b",
    )

    private fun ageTokenFor(years: Int): String = when {
        years <= 12 -> "child"
        years <= 19 -> "teenager"
        years <= 39 -> "young adult"
        years <= 64 -> "middle-aged"
        else -> "elderly"
    }

    private fun normalize(description: String): String = description
        .lowercase()
        .replace('\u2019', '\'').replace('\u2018', '\'')
        .replace('\u201C', '"').replace('\u201D', '"')
        .replace(Regex("[ \t]+"), " ")

    /** Токен и диапазон первого совпадения в победившем правиле. */
    private class Hit(val token: String, val start: Int, val end: Int)

    private fun matchCategory(category: String, text: String): Hit? {
        if (category == "Age") {
            val m = AGE_NUM.find(text)
            if (m != null) {
                val raw = m.groupValues[1].ifEmpty { m.groupValues[2] }
                raw.toIntOrNull()?.let {
                    return Hit(ageTokenFor(it), m.range.first, m.range.last + 1)
                }
            }
        }
        for (rule in COMPILED[category].orEmpty()) {
            var best: IntRange? = null
            for (pat in rule.patterns) {
                val m = pat.find(text) ?: continue
                if (best == null || m.range.first < best.first) best = m.range
            }
            if (best != null) return Hit(rule.token, best.first, best.last + 1)
        }
        return null
    }

    // Разбиение на фрагменты для отчёта "не распознано": разделители клауз,
    // включая китайские запятую и точку.
    private val FRAGMENT = Regex("[^,;.!?()\\n，。；！？、]+")
    private val HAS_CONTENT = Regex("[\\w\\u4e00-\\u9fff]")

    /** Отобразить свободное описание на пространство параметров дизайна. */
    fun parse(description: String): Result {
        val text = normalize(description)
        val attrs = CATEGORY_ORDER.associateWith { "Auto" }.toMutableMap()
        val spans = mutableListOf<IntRange>()

        for (category in CATEGORY_ORDER) {
            val hit = matchCategory(category, text) ?: continue
            attrs[category] = hit.token
            spans.add(hit.start until hit.end)
        }

        // Акценты в таксономии движка только английские, диалекты — только
        // китайские: диалект говорит по-китайски, акцент рядом с ним
        // противоречив (класс конфликтов issue #114). Побеждает диалект.
        if (attrs["ChineseDialect"] != "Auto" && attrs["EnglishAccent"] != "Auto") {
            attrs["EnglishAccent"] = "Auto"
        }

        val instruct = CATEGORY_ORDER
            .mapNotNull { c -> attrs[c]?.takeIf { it != "Auto" } }
            .joinToString(", ")

        val unmatched = FRAGMENT.findAll(text)
            .filter { HAS_CONTENT.containsMatchIn(it.value) }
            .filter { frag ->
                val lo = frag.range.first
                val hi = frag.range.last + 1
                spans.none { it.first < hi && it.last + 1 > lo }
            }
            .map { it.value.trim() }
            .filter { it.isNotEmpty() }
            .toList()

        return Result(attrs = attrs, instruct = instruct, unmatched = unmatched)
    }
}