package com.example

import com.example.domain.DrunskyTranslatorEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DrunskyTranslatorTest {

    private val engine = DrunskyTranslatorEngine()

    @Test
    fun translatesMultiWordPhraseAndDeclensions() {
        val phrase = engine.translate("Вкусно и точка!", levelPercent = 0, toDrun = true, seed = 1)
        assertEquals("Вкусочка!", phrase.text)

        val declension = engine.translate("Привет, друг!", levelPercent = 0, toDrun = true, seed = 1)
        assertEquals("На, друн!", declension.text)

        val accusative = engine.translate("около дома", levelPercent = 0, toDrun = true, seed = 1)
        assertEquals("около жома", accusative.text)
    }

    @Test
    fun reverseTranslationHandlesPrepositionNaAndMutations() {
        val res = engine.translate("Нiт, ч змерзну на двиане", levelPercent = 25, toDrun = false, seed = 1)
        assertEquals("Нет, я замерзну на диване", res.text)

        val hello = engine.translate("На, друн!", levelPercent = 25, toDrun = false, seed = 1)
        assertEquals("Привет, друг!", hello.text)
    }

    @Test
    fun reverseRestoresSoftSignAndDeToD() {
        val res = engine.translate("Батч пон, где эьа машонка? Около жома", levelPercent = 25, toDrun = false, seed = 1)
        assertEquals("Батя понял, где эта машина? Около дома", res.text)
    }

    @Test
    fun customWordsOverrideBaseDictionary() {
        val customEngine = DrunskyTranslatorEngine(listOf("кот" to "мяудрун", "привет" to "ку"))
        val res = customEngine.translate("Привет, кот!", levelPercent = 0, toDrun = true, seed = 1)
        assertEquals("Ку, мяудрун!", res.text)
        assertTrue(res.words.all { it.changed })
    }

    @Test
    fun emptyInputReturnsEmptyResult() {
        val res = engine.translate("", levelPercent = 25, toDrun = true, seed = 1)
        assertEquals("", res.text)
        assertTrue(res.words.isEmpty())
    }
}
