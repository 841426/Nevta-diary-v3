package com.example

import com.example.data.ai.HindiSpeechParser
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.stringsFor
import org.junit.Assert.assertEquals
import org.junit.Test

class HindiSpeechParserTest {

    @Test
    fun parsesCommaSeparatedHindiSpeech() {
        val parsed = HindiSpeechParser.parse("सुरेश प्रसाद, पटना, 1101")
        assertEquals("सुरेश प्रसाद", parsed.naam)
        assertEquals("पटना", parsed.pata)
        assertEquals("1101", parsed.rakam)
    }

    @Test
    fun parsesSpaceSeparatedHindiSpeechWithoutCommas() {
        val parsed = HindiSpeechParser.parse("रमेश यादव हाजीपुर 501")
        assertEquals("रमेश यादव", parsed.naam)
        assertEquals("हाजीपुर", parsed.pata)
        assertEquals("501", parsed.rakam)
    }

    @Test
    fun parsesLabeledHindiSpeechWithCurrencyAndDevanagariDigits() {
        val parsed = HindiSpeechParser.parse("नाम मोहन सिंह पता ग्राम महनार रकम ₹२,१०० रुपये")
        assertEquals("मोहन सिंह", parsed.naam)
        assertEquals("ग्राम महनार", parsed.pata)
        assertEquals("2100", parsed.rakam)
    }

    @Test
    fun parsesSpokenHindiNumberWords() {
        val parsed = HindiSpeechParser.parse("अशोक पटेल, वैशाली, पांच सौ एक रुपए")
        assertEquals("अशोक पटेल", parsed.naam)
        assertEquals("वैशाली", parsed.pata)
        assertEquals("501", parsed.rakam)
    }

    @Test
    fun preservesTwoWordNameWithSurnameWhenNoPlaceGiven() {
        val parsed = HindiSpeechParser.parse("राजेश कुमार 251")
        assertEquals("राजेश कुमार", parsed.naam)
        assertEquals("", parsed.pata)
        assertEquals("251", parsed.rakam)
    }

    @Test
    fun parsesEnglishSpeechInputsCleanly() {
        val commaParsed = HindiSpeechParser.parse("Ramesh Yadav, Hajipur, 501 rupees")
        assertEquals("Ramesh Yadav", commaParsed.naam)
        assertEquals("Hajipur", commaParsed.pata)
        assertEquals("501", commaParsed.rakam)

        val labeledParsed = HindiSpeechParser.parse("Name Sita Devi from Patna 1101")
        assertEquals("Sita Devi", labeledParsed.naam)
        assertEquals("Patna", labeledParsed.pata)
        assertEquals("1101", labeledParsed.rakam)
    }

    @Test
    fun bilingualStringsKeepEnglishAppNameAndSwitchLabels() {
        val hi = stringsFor(AppLanguage.HINDI)
        val en = stringsFor(AppLanguage.ENGLISH)
        assertEquals("Nevta Diary", hi.appName)
        assertEquals("Nevta Diary", en.appName)
        assertEquals("सेटिंग्स", hi.navSettings)
        assertEquals("Settings", en.navSettings)
    }
}
