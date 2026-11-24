package pk.wantuch.spacebook.ui.reader

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import pk.wantuch.spacebook.R

/**
 * Qur'anic ayat in the app's own (native) text, in the same Qur'anic face as the reader pages (Amiri; web: .quran-ayah in
 * js/sb_trilingual.js). A run counts as an ayat when it is two or more vowelled words that are mostly marks (as SBTranslate.isQuranic),
 * holds an ayah sign ﴿١﴾, or is one fully vowelled word (كٓهٰيٰعٓصٓ). Urdu with an odd zer (حدیثِ نبوی) stays as it is.
 */
val QuranFont = FontFamily(Font(R.font.amiri_regular))

private fun isMark(c: Char) = c in 'ً'..'ٟ' || c == 'ٰ' || c in 'ۖ'..'ۭ'
private fun isLetter(c: Char) = c in 'ء'..'ي' || c in 'ٱ'..'ۓ'
private fun isSign(c: Char) = c == '﴾' || c == '﴿' || c == '۝' || c == '۞'
private fun quranic(s: String): Boolean {
    if (s.any(::isSign)) return true
    val letters = s.count(::isLetter); if (letters < 3) return false
    val marks = s.count(::isMark)
    return marks.toFloat() / letters >= 0.45f
}
private fun ayatWord(w: String) = (w.any(::isLetter) && w.any(::isMark)) || w.any(::isSign)

fun quranAnnotated(text: String): AnnotatedString {
    if (text.none(::isMark) && text.none(::isSign)) return AnnotatedString(text)
    val words = Regex("\\S+").findAll(text).toList()
    val runs = mutableListOf<IntRange>()
    var i = 0
    while (i < words.size) {
        if (!ayatWord(words[i].value)) { i++; continue }
        var b = i
        while (b + 1 < words.size && ayatWord(words[b + 1].value)) b++
        val seg = words.subList(i, b + 1).joinToString(" ") { it.value }
        val n = b - i + 1
        if ((n >= 2 && quranic(seg)) || seg.any(::isSign) || (n == 1 && seg.count(::isMark) >= 3 && quranic(seg))) {
            runs += words[i].range.first..words[b].range.last; i = b + 1
        } else i++
    }
    if (runs.isEmpty()) return AnnotatedString(text)
    return buildAnnotatedString {
        append(text)
        runs.forEach { addStyle(SpanStyle(fontFamily = QuranFont), it.first, it.last + 1) }
    }
}
