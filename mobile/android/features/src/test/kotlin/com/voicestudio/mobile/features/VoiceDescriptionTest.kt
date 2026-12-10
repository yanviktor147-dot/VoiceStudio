package com.voicestudio.mobile.features

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Паритет с десктопным маппером описания голоса (backend/core/describe_voice.py).
 *
 * Ожидания сняты с реального Python-кода, а не придуманы: каждый кейс прогнан
 * через parse_description() и зафиксирован здесь. Если кто-то поправит таблицы
 * синонимов в VoiceDescription, эти тесты покажут расхождение с десктопом.
 */
class VoiceDescriptionTest {

    private fun attrs(description: String) = VoiceDescription.parse(description).attrs

    private fun instruct(description: String) = VoiceDescription.parse(description).instruct

    @Test fun placeholderExampleFromDesktopMapsToAgeAndAccent() {
        val warm = "a warm elderly British storyteller, slightly raspy"
        assertEquals("Auto", attrs(warm)["Gender"])
        assertEquals("elderly", attrs(warm)["Age"])
        assertEquals("british accent", attrs(warm)["EnglishAccent"])
        assertEquals("elderly, british accent", instruct(warm))
        assertEquals(listOf("slightly raspy"), VoiceDescription.parse(warm).unmatched)
    }

    @Test fun wordBoundariesKeepMaleOutOfFemale() {
        assertEquals("female", attrs("a female voice")["Gender"])
        assertEquals("male", attrs("a male voice")["Gender"])
        // "male" не должен срабатывать внутри слова без границы слова.
        assertEquals("Auto", attrs("femaleness")["Gender"])
    }

    @Test fun ruleOrderPutsSpecificPhrasesFirst() {
        assertEquals("very low pitch", attrs("very deep voice")["Pitch"])
        assertEquals("low pitch", attrs("deep voice")["Pitch"])
        assertEquals("child", attrs("young child")["Age"])
        assertEquals("young adult", attrs("young voice")["Age"])
        // Голое "high" без слова про голос не должно давать высокий тон.
        assertEquals("Auto", attrs("high quality recording")["Pitch"])
    }

    @Test fun numericAgesMapToBrackets() {
        assertEquals("child", attrs("a 8 years old kid")["Age"])
        assertEquals("teenager", attrs("15-year-old")["Age"])
        assertEquals("young adult", attrs("30 yo")["Age"])
        assertEquals("middle-aged", attrs("aged 50")["Age"])
        assertEquals("elderly", attrs("age: 70")["Age"])
    }

    @Test fun styleAndChineseDialects() {
        assertEquals("whisper", attrs("whispering softly")["Style"])
        assertEquals("四川话", attrs("sichuan")["ChineseDialect"])
        assertEquals("东北话", attrs("northeastern chinese")["ChineseDialect"])
        // Диалект говорит по-китайски: акцент рядом с ним противоречив.
        assertEquals("Auto", attrs("british sichuan")["EnglishAccent"])
    }

    @Test fun chineseTokensAreRecognized() {
        assertEquals("male", attrs("男")["Gender"])
        assertEquals("middle-aged", attrs("中年")["Age"])
        assertEquals("whisper", attrs("耳语")["Style"])
    }

    @Test fun emptyAndUnmatchedInput() {
        assertEquals("", instruct(""))
        assertEquals("Auto", attrs("")["Gender"])
        assertEquals("", instruct("just a normal person"))
        assertEquals(listOf("just a normal person"), VoiceDescription.parse("just a normal person").unmatched)
    }

    @Test fun instructUsesCanonicalCategoryOrder() {
        assertEquals(
            "female, very low pitch, whisper, russian accent",
            instruct("russian woman, whisper, very deep, 70"),
        )
    }
}