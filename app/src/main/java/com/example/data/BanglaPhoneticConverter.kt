package com.example.data

/**
 * Built-in Phonetic Banglish-to-Bangla converter so users can type either directly
 * in Bengali script OR type phonetically in English (e.g. "amar sonar bangla",
 * "shubho noboborsho", "joy maa durga") and convert with one tap.
 */
object BanglaPhoneticConverter {

    private val commonWords: Map<String, String> = mapOf(
        "amar" to "আমার",
        "ami" to "আমি",
        "bangla" to "বাংলা",
        "banglar" to "বাংলার",
        "banglay" to "বাংলায়",
        "bengal" to "বেঙ্গল",
        "poschimbongo" to "পশ্চিমবঙ্গ",
        "pashchimbanga" to "পশ্চিমবঙ্গ",
        "kolkata" to "কলকাতা",
        "calcutta" to "কলকাতা",
        "shantiniketan" to "শান্তিনিকেতন",
        "bishnupur" to "বিষ্ণুপুর",
        "darjeeling" to "দার্জিলিং",
        "howrah" to "হাওড়া",
        "hooghly" to "হুগলি",
        "shubho" to "শুভ",
        "subho" to "শুভ",
        "noboborsho" to "নববর্ষ",
        "nababarsha" to "নববর্ষ",
        "poila" to "পহেলা",
        "boishakh" to "বৈশাখ",
        "sharadiya" to "শারদীয়া",
        "sharodiya" to "শারদীয়া",
        "durga" to "দুর্গা",
        "puja" to "পূজা",
        "pujo" to "পুজো",
        "maa" to "মা",
        "joy" to "জয়",
        "sonar" to "সোনার",
        "mati" to "মাটি",
        "jol" to "জল",
        "bhalobasha" to "ভালোবাসা",
        "valobasha" to "ভালোবাসা",
        "valobashi" to "ভালোবাসি",
        "bhalobashi" to "ভালোবাসি",
        "tumi" to "তুমি",
        "tomar" to "তোমার",
        "bondhu" to "বন্ধু",
        "adda" to "আড্ডা",
        "cha" to "চা",
        "sundor" to "সুন্দর",
        "shanti" to "শান্তি",
        "prithibi" to "পৃথিবী",
        "borno" to "বর্ণ",
        "akshar" to "অক্ষর",
        "kelography" to "ক্যালিগ্রাফি",
        "calligraphy" to "ক্যালিগ্রাফি",
        "rabindranath" to "রবীন্দ্রনাথ",
        "nazrul" to "নজরুল",
        "tilottama" to "তিলোত্তমা",
        "obiram" to "অবিরাম",
        "gorbo" to "গর্ব",
        "pran" to "প্রাণ",
        "mon" to "মন",
        "gan" to "গান",
        "kobita" to "কবিতা",
        "ek" to "এক",
        "kap" to "কাপ",
        "aar" to "আর",
        "ar" to "আর",
        "mishti" to "মিষ্টি",
        "doi" to "দই",
        "rosogolla" to "রসগোল্লা",
        "shukriya" to "ধন্যবাদ",
        "dhonnobad" to "ধন্যবাদ",
        "nomoshkar" to "নমস্কার",
        "namaskar" to "নমস্কার",
        "bhai" to "ভাই",
        "bon" to "বোন",
        "didi" to "দিদি",
        "dada" to "দাদা",
    )

    private val independentVowels: List<Pair<String, String>> = listOf(
        "ou" to "ঔ",
        "oi" to "ঐ",
        "aa" to "আ",
        "ee" to "ঈ",
        "oo" to "ঊ",
        "ri" to "ঋ",
        "a" to "অ",
        "i" to "ই",
        "u" to "উ",
        "e" to "এ",
        "o" to "ও",
    )

    private val vowelSigns: List<Pair<String, String>> = listOf(
        "ou" to "ৌ",
        "oi" to "ৈ",
        "aa" to "া",
        "ee" to "ী",
        "oo" to "ূ",
        "ri" to "ৃ",
        "a" to "া",
        "i" to "ি",
        "u" to "ু",
        "e" to "ে",
        "o" to "ো",
    )

    private val consonants: List<Pair<String, String>> = listOf(
        "chh" to "ছ",
        "ksh" to "ক্ষ",
        "kh" to "খ",
        "gh" to "ঘ",
        "ng" to "ঙ",
        "ch" to "চ",
        "jh" to "ঝ",
        "ny" to "ঞ",
        "th" to "থ",
        "dh" to "ধ",
        "ph" to "ফ",
        "bh" to "ভ",
        "sh" to "শ",
        "ss" to "ষ",
        "rh" to "ঢ়",
        "k" to "ক",
        "g" to "গ",
        "c" to "চ",
        "j" to "জ",
        "t" to "ত",
        "d" to "দ",
        "n" to "ন",
        "p" to "প",
        "f" to "ফ",
        "b" to "ব",
        "v" to "ভ",
        "m" to "ম",
        "y" to "য়",
        "r" to "র",
        "l" to "ল",
        "s" to "স",
        "h" to "হ",
        "z" to "জ",
        "w" to "ও",
    )

    private val digits: Map<Char, Char> = mapOf(
        '0' to '০', '1' to '১', '2' to '২', '3' to '৩', '4' to '৪',
        '5' to '৫', '6' to '৬', '7' to '৭', '8' to '৮', '9' to '৯',
    )

    fun containsLatinLetters(input: String): Boolean =
        input.any { it in 'a'..'z' || it in 'A'..'Z' }

    fun toBangla(input: String): String {
        if (input.isBlank()) return input
        val sb = StringBuilder()
        val token = StringBuilder()

        fun flushToken() {
            if (token.isNotEmpty()) {
                sb.append(convertWord(token.toString()))
                token.clear()
            }
        }

        for (ch in input) {
            when {
                ch in 'a'..'z' || ch in 'A'..'Z' -> token.append(ch)
                ch in '0'..'9' -> {
                    flushToken()
                    sb.append(digits[ch] ?: ch)
                }
                else -> {
                    flushToken()
                    sb.append(ch)
                }
            }
        }
        flushToken()
        return sb.toString()
    }

    private fun convertWord(rawWord: String): String {
        val lower = rawWord.lowercase()
        commonWords[lower]?.let { return it }

        val out = StringBuilder()
        var i = 0
        var lastWasConsonant = false

        while (i < lower.length) {
            val rest = lower.substring(i)

            if (rest.startsWith("ng") && lastWasConsonant) {
                out.append("ং")
                i += 2
                lastWasConsonant = false
                continue
            }

            if (lastWasConsonant) {
                val vMatch = vowelSigns.firstOrNull { rest.startsWith(it.first) }
                if (vMatch != null) {
                    // Inherent 'o' in Bengali often omits 'ো' in short words, but keep 'া','ি','ু','ে','ো' cleanly
                    if (vMatch.first == "o" && i + 1 < lower.length && !isVowelStart(lower.substring(i + 1))) {
                        // inherent vowel 'o' inside syllable (e.g., 'mon', 'kol')
                    } else {
                        out.append(vMatch.second)
                    }
                    i += vMatch.first.length
                    lastWasConsonant = false
                    continue
                }
            }

            val cMatch = consonants.firstOrNull { rest.startsWith(it.first) }
            if (cMatch != null) {
                // Check for common conjuncts like 'nd', 'nt', 'st', 'pr', 'tr', 'kr'
                if (lastWasConsonant) {
                    val prevChar = out.lastOrNull()
                    if (prevChar != null && shouldJoinWithHasanta(prevChar, cMatch.second[0])) {
                        out.append('্')
                    }
                }
                out.append(cMatch.second)
                i += cMatch.first.length
                lastWasConsonant = true
                continue
            }

            val ivMatch = independentVowels.firstOrNull { rest.startsWith(it.first) }
            if (ivMatch != null) {
                out.append(ivMatch.second)
                i += ivMatch.first.length
                lastWasConsonant = false
                continue
            }

            out.append(lower[i])
            i++
            lastWasConsonant = false
        }
        return out.toString()
    }

    private fun isVowelStart(s: String): Boolean =
        independentVowels.any { s.startsWith(it.first) }

    private fun shouldJoinWithHasanta(prev: Char, next: Char): Boolean {
        return when {
            prev == 'ন' && (next == 'দ' || next == 'ত' || next == 'ধ') -> true
            prev == 'স' && (next == 'ত' || next == 'থ' || next == 'প') -> true
            prev == 'শ' && (next == 'চ') -> true
            prev == 'ম' && (next == 'ব' || next == 'প') -> true
            prev == 'ঙ' && (next == 'ক' || next == 'গ') -> true
            (prev == 'প' || prev == 'ত' || prev == 'ক' || prev == 'গ' || prev == 'ভ' || prev == 'দ' || prev == 'ব') && next == 'র' -> true
            else -> false
        }
    }
}
