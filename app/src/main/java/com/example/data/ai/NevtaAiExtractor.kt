package com.example.data.ai

import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.stringsFor

data class ExtractedNevta(
    val naam: String,
    val pata: String,
    val rakam: String,
    val isPlaceholderResponse: Boolean,
    val noticeMessage: String? = null
)

/**
 * Single extraction interface so Gemini via Firebase AI Logic can be plugged in
 * seamlessly if Firebase is enabled in the future.
 */
interface NevtaAiExtractor {
    suspend fun extractFromSpeech(
        spokenText: String,
        language: AppLanguage = AppLanguage.HINDI
    ): Result<ExtractedNevta>
}

/**
 * Deterministic on-device Hindi & English speech parser used when Firebase AI Logic is not enabled.
 * Parses the user's actual spoken words into naam, pata, and rakam.
 */
class PlaceholderNevtaAiExtractor : NevtaAiExtractor {

    override suspend fun extractFromSpeech(
        spokenText: String,
        language: AppLanguage
    ): Result<ExtractedNevta> {
        val strings = stringsFor(language)
        val raw = spokenText.trim()
        if (raw.isEmpty()) {
            return Result.failure(IllegalArgumentException(strings.errNoSpeechCaptured))
        }

        val parsed = HindiSpeechParser.parse(raw)
        return Result.success(
            ExtractedNevta(
                naam = parsed.naam,
                pata = parsed.pata,
                rakam = parsed.rakam,
                isPlaceholderResponse = false,
                noticeMessage = strings.speechParserNotice
            )
        )
    }
}

data class ParsedSpeechFields(
    val naam: String,
    val pata: String,
    val rakam: String
)

object HindiSpeechParser {

    private val COMMON_SURNAMES = setOf(
        "यादव", "सिंह", "कुमार", "कुमारी", "प्रसाद", "शर्मा", "वर्मा", "पटेल",
        "राय", "झा", "मिश्रा", "मिश्र", "तिवारी", "पांडे", "पांडेय", "चौधरी",
        "महतो", "साह", "साहू", "पासवान", "मांझी", "मंडल", "ठाकुर", "गुप्ता",
        "अंसारी", "खान", "अली", "दास", "राम", "देवी", "जी", "बाबू", "भगत", "साहनी",
        "yadav", "singh", "kumar", "kumari", "prasad", "sharma", "verma", "patel",
        "rai", "jha", "mishra", "tiwari", "pandey", "chaudhary", "mahto", "sah", "sahu",
        "paswan", "manjhi", "mandal", "thakur", "gupta", "ansari", "khan", "ali", "das", "devi"
    )

    private val PLACE_MARKERS = setOf(
        "पता", "ग्राम", "गाँव", "गांव", "निवासी", "मोहल्ला", "टोला", "बाजार", "जिला", "पोस्ट", "थाना",
        "address", "village", "place", "from", "at", "dist", "district", "post"
    )

    private val AMOUNT_LABELS = setOf(
        "रकम", "राशि", "नेवता", "रुपए", "रुपये", "रुपया", "रु", "रु.", "₹",
        "rs", "rs.", "inr", "rupees", "rupee", "amount"
    )

    private val NAME_PREFIXES = listOf(
        "नाम ", "नाम:", "श्री ", "श्रीमती ",
        "name ", "name:", "mr ", "mr. ", "mrs ", "mrs. ", "shri "
    )

    private val HINDI_UNITS = mapOf(
        "शून्य" to 0, "एक" to 1, "दो" to 2, "तीन" to 3, "चार" to 4, "पांच" to 5, "पाँच" to 5,
        "छह" to 6, "छः" to 6, "सात" to 7, "आठ" to 8, "नौ" to 9, "दस" to 10,
        "ग्यारह" to 11, "बारह" to 12, "तेरह" to 13, "चौदह" to 14, "पंद्रह" to 15, "सोलह" to 16,
        "सत्रह" to 17, "अठारह" to 18, "उन्नीस" to 19, "बीस" to 20, "इक्कीस" to 21, "बाईस" to 22,
        "तेईस" to 23, "चौबीस" to 24, "पच्चीस" to 25, "इक्यावन" to 51, "पचास" to 50, "सौ" to 100
    )

    fun parse(spokenText: String): ParsedSpeechFields {
        val normalized = normalizeDevanagariDigits(spokenText)
            .replace("।", " ")
            .replace("|", " ")
            .replace(Regex("\\s+"), " ")
            .trim()

        // 1. Extract numeric amount (preferring explicit digits like 501, 1,101, ₹501)
        val (rakam, textWithoutAmount) = extractAmountAndStrip(normalized)

        // 2. Check if comma-separated segments exist (e.g. "रमेश यादव, हाजीपुर, 501")
        val commaSegments = textWithoutAmount
            .split(",", "،")
            .map { cleanSegment(it) }
            .filter { it.isNotEmpty() }

        if (commaSegments.size >= 2) {
            val naam = stripNameLabel(commaSegments.first())
            val pata = stripPlaceLabel(commaSegments.drop(1).joinToString(", "))
            return ParsedSpeechFields(naam = naam, pata = pata, rakam = rakam)
        }

        val singleClean = cleanSegment(textWithoutAmount)
        if (singleClean.isEmpty()) {
            return ParsedSpeechFields(naam = "", pata = "", rakam = rakam)
        }

        val words = singleClean.split(" ").filter { it.isNotBlank() }

        // 3. Check for explicit place keywords like "ग्राम", "गाँव", "पता", "village", "from"
        val markerIndex = words.indexOfFirst { token ->
            val cleanTok = token.trimEnd(':', '-').lowercase()
            cleanTok in PLACE_MARKERS
        }
        if (markerIndex >= 0) {
            val namePart = stripNameLabel(words.take(markerIndex).joinToString(" "))
            val placeTokens = words.drop(markerIndex).toMutableList()
            if (placeTokens.isNotEmpty()) {
                val firstLower = placeTokens.first().trimEnd(':', '-').lowercase()
                if (firstLower in setOf("पता", "address", "place", "from", "at")) {
                    placeTokens.removeAt(0)
                }
            }
            val placePart = stripPlaceLabel(placeTokens.joinToString(" "))
            return ParsedSpeechFields(naam = namePart, pata = placePart, rakam = rakam)
        }

        // 4. Heuristic split for space-separated phrases without commas
        val cleanedWords = stripLeadingNameWord(words)
        return when {
            cleanedWords.isEmpty() -> ParsedSpeechFields("", "", rakam)
            cleanedWords.size == 1 -> ParsedSpeechFields(cleanedWords[0], "", rakam)
            cleanedWords.size == 2 -> {
                if (cleanedWords[1].lowercase() in COMMON_SURNAMES) {
                    ParsedSpeechFields(cleanedWords.joinToString(" "), "", rakam)
                } else {
                    ParsedSpeechFields(cleanedWords[0], cleanedWords[1], rakam)
                }
            }
            else -> {
                val last = cleanedWords.last()
                if (last.lowercase() in COMMON_SURNAMES) {
                    ParsedSpeechFields(cleanedWords.joinToString(" "), "", rakam)
                } else {
                    val naam = cleanedWords.dropLast(1).joinToString(" ")
                    ParsedSpeechFields(naam, last, rakam)
                }
            }
        }
    }

    private fun extractAmountAndStrip(input: String): Pair<String, String> {
        // Match numbers like ₹501, 1,101, 2100, 501/-
        val numberRegex = Regex("(?:₹|रु\\.?|रुपये|रुपए|रुपया|rs\\.?)?\\s*(\\d[\\d,]*)\\s*(?:/-|रुपये|रुपए|रुपया|रु\\.?)?", RegexOption.IGNORE_CASE)
        val matches = numberRegex.findAll(input).toList()
        if (matches.isNotEmpty()) {
            // Take the last numeric token as amount (typical order: Name, Place, Amount)
            val chosen = matches.last()
            val digits = chosen.groupValues[1].replace(",", "")
            val stripped = (input.substring(0, chosen.range.first) + " " + input.substring(chosen.range.last + 1))
                .replace(Regex("\\s+"), " ")
                .trim()
            return digits to stripped
        }

        // Fallback: parse common spoken Hindi number words (e.g. "पांच सौ एक", "ग्यारह सौ", "दो सौ इक्यावन")
        val wordResult = extractSpokenHindiNumber(input)
        if (wordResult != null) {
            return wordResult
        }

        return "" to input
    }

    private fun extractSpokenHindiNumber(input: String): Pair<String, String>? {
        val tokens = input.split(" ").filter { it.isNotBlank() }
        var total = 0
        var matchedAny = false
        var firstIdx = -1
        var lastIdx = -1

        var i = 0
        while (i < tokens.size) {
            val tok = tokens[i]
            val next = tokens.getOrNull(i + 1)
            when {
                tok in HINDI_UNITS && next == "हजार" -> {
                    val mult = HINDI_UNITS[tok] ?: 0
                    if (mult > 0) {
                        if (firstIdx == -1) firstIdx = i
                        total += mult * 1000
                        lastIdx = i + 1
                        matchedAny = true
                        i += 2
                        continue
                    }
                }
                tok in HINDI_UNITS && next == "सौ" -> {
                    val mult = HINDI_UNITS[tok] ?: 0
                    if (mult > 0) {
                        if (firstIdx == -1) firstIdx = i
                        total += mult * 100
                        lastIdx = i + 1
                        matchedAny = true
                        i += 2
                        continue
                    }
                }
                matchedAny && tok in HINDI_UNITS && tok != "सौ" -> {
                    total += HINDI_UNITS[tok] ?: 0
                    lastIdx = i
                }
            }
            i++
        }

        if (!matchedAny || total <= 0) return null
        val remaining = tokens.filterIndexed { index, _ -> index < firstIdx || index > lastIdx }
            .joinToString(" ")
        return total.toString() to remaining
    }

    private fun cleanSegment(segment: String): String {
        val tokens = segment.trim().split(Regex("\\s+")).filter { tok ->
            val normalized = tok.trim(',', '.', ':', '-').lowercase()
            normalized.isNotEmpty() && normalized !in AMOUNT_LABELS
        }
        return tokens.joinToString(" ").trim(',', ' ', ':', '-')
    }

    private fun stripLeadingNameWord(words: List<String>): List<String> {
        if (words.isEmpty()) return words
        val first = words.first().trimEnd(':', '-').lowercase()
        return if (first == "नाम" || first == "name") words.drop(1) else words
    }

    private fun stripNameLabel(text: String): String {
        var result = text.trim()
        for (prefix in NAME_PREFIXES) {
            if (result.startsWith(prefix, ignoreCase = true)) {
                result = result.substring(prefix.length).trim()
            }
        }
        return result.trim(',', ':', '-', ' ')
    }

    private fun stripPlaceLabel(text: String): String {
        var result = text.trim()
        val placePrefixes = listOf("पता:", "पता ", "address:", "address ", "place:", "place ", "from ")
        for (prefix in placePrefixes) {
            if (result.startsWith(prefix, ignoreCase = true)) {
                result = result.substring(prefix.length).trim()
            }
        }
        return result.trim(',', ':', '-', ' ')
    }

    private fun normalizeDevanagariDigits(text: String): String {
        val sb = StringBuilder(text.length)
        for (ch in text) {
            val mapped = when (ch) {
                '०' -> '0'
                '१' -> '1'
                '२' -> '2'
                '३' -> '3'
                '४' -> '4'
                '५' -> '5'
                '६' -> '6'
                '७' -> '7'
                '८' -> '8'
                '९' -> '9'
                else -> ch
            }
            sb.append(mapped)
        }
        return sb.toString()
    }
}
