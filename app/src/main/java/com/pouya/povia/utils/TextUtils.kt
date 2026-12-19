package com.pouya.povia.utils

object TextUtils {
    /** Normalizes Persian/Arabic variants, digits, punctuation and half-spaces. */
    fun normalize(input: String): String {
        val sb = StringBuilder()
        for (ch in input.lowercase()) {
            when (ch) {
                'ي', 'ى' -> sb.append('ی')
                'ك' -> sb.append('ک')
                'آ' -> sb.append('ا')
                'ة' -> sb.append('ه')
                '\u200c', '\u200f', '\u200e', '\u200d' -> sb.append(' ')
                '\u0640' -> {}
                in '\u064B'..'\u065F' -> {}
                '،', '؛', '؟', '.', ',', '!', '?', '"', '\'', '«', '»', '(', ')', '…', '-', '_', ':', ';' -> sb.append(' ')
                in '۰'..'۹' -> sb.append('0' + (ch - '۰'))
                in '٠'..'٩' -> sb.append('0' + (ch - '٠'))
                else -> sb.append(ch)
            }
        }
        return sb.toString().replace(Regex("\\s+"), " ").trim()
    }
}
