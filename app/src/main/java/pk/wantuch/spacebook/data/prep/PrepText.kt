package pk.wantuch.spacebook.data.prep

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle

/**
 * The key a sentence's stored translation is filed under: the website's SBSentKey.key (public/js/sb_sentkey.js), a cyrb53 hash in base 36
 * of the text's letters and digits in lower case. The same text gives the same key here, on the website and in the build tools.
 */
object SentKey {
    fun norm(s: String?): String = (s ?: "").lowercase().filter { it in 'a'..'z' || it in '0'..'9' }

    fun key(text: String?): String {
        val n = norm(text)
        if (n.isEmpty()) return ""
        var h1 = 0xdeadbeef.toInt()
        var h2 = 0x41c6ce57
        for (c in n) {
            h1 = (h1 xor c.code) * 2654435761L.toInt()
            h2 = (h2 xor c.code) * 1597334677
        }
        h1 = ((h1 xor (h1 ushr 16)) * 2246822507L.toInt()) xor ((h2 xor (h2 ushr 13)) * 3266489909L.toInt())
        h2 = ((h2 xor (h2 ushr 16)) * 2246822507L.toInt()) xor ((h1 xor (h1 ushr 13)) * 3266489909L.toInt())
        val v = 4294967296L * (2097151 and h2).toLong() + (h1.toLong() and 0xffffffffL)
        return v.toString(36)
    }
}

/**
 * The question bank's text as the website shows it (richText() in sb-pastprep.js): **bold**, line breaks, and LaTeX maths in $..$, $$..$$
 * and \(..\). The website draws the maths with KaTeX; here it is turned into ordinary Unicode maths (½-style fractions as a/b, x², √x,
 * ×, ≤, θ, A⃗ ...) in a serif face, which reads the same on a phone without a WebView per question.
 */
object PrepText {
    private val MATH = Regex("""\$\$([\s\S]+?)\$\$|\$([^$\n]+?)\$|\\\(([\s\S]+?)\\\)""")
    private val BOLD = Regex("""\*\*(.+?)\*\*""")
    private val mathStyle = SpanStyle(fontFamily = FontFamily.Serif)

    /** some book MCQs repeat their options ("○ 2 ○ 3") in the question: only the question is shown */
    fun stem(q: String?): String = (q ?: "").replace(Regex("""\s*○[\s\S]*$"""), "")

    fun rich(s: String?): AnnotatedString = buildAnnotatedString {
        val text = s ?: ""
        var last = 0
        for (m in MATH.findAll(text)) {
            plain(text.substring(last, m.range.first))
            val tex = m.groups[1]?.value ?: m.groups[2]?.value ?: m.groups[3]?.value ?: ""
            withStyle(mathStyle) { append(texToUnicode(tex)) }
            last = m.range.last + 1
        }
        plain(text.substring(last))
    }

    /** text without markup, for sharing, the Restudy list and the screen reader */
    fun flat(s: String?): String = rich(s).text

    private fun AnnotatedString.Builder.plain(t: String) {
        var last = 0
        for (m in BOLD.findAll(t)) {
            append(t.substring(last, m.range.first))
            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(m.groupValues[1]) }
            last = m.range.last + 1
        }
        append(t.substring(last))
    }

    // ---------------------------------------------------------------- LaTeX -> Unicode

    private val SYMBOLS = mapOf(
        "times" to "×", "div" to "÷", "cdot" to "·", "pm" to "±", "mp" to "∓", "le" to "≤", "leq" to "≤", "ge" to "≥", "geq" to "≥",
        "ne" to "≠", "neq" to "≠", "approx" to "≈", "equiv" to "≡", "sim" to "∼", "propto" to "∝", "infty" to "∞", "to" to "→", "rightarrow" to "→",
        "leftarrow" to "←", "Rightarrow" to "⇒", "implies" to "⇒", "Leftarrow" to "⇐", "iff" to "⇔", "Leftrightarrow" to "⇔", "leftrightarrow" to "↔",
        "in" to "∈", "notin" to "∉", "subset" to "⊂", "subseteq" to "⊆", "cup" to "∪", "cap" to "∩", "emptyset" to "∅", "forall" to "∀", "exists" to "∃",
        "angle" to "∠", "triangle" to "△", "perp" to "⊥", "parallel" to "∥", "therefore" to "∴", "because" to "∵", "degree" to "°", "circ" to "°",
        "sum" to "Σ", "prod" to "∏", "int" to "∫", "oint" to "∮", "partial" to "∂", "nabla" to "∇", "prime" to "′", "ldots" to "…", "cdots" to "⋯", "dots" to "…",
        "alpha" to "α", "beta" to "β", "gamma" to "γ", "delta" to "δ", "epsilon" to "ε", "varepsilon" to "ε", "zeta" to "ζ", "eta" to "η", "theta" to "θ",
        "iota" to "ι", "kappa" to "κ", "lambda" to "λ", "mu" to "μ", "nu" to "ν", "xi" to "ξ", "pi" to "π", "rho" to "ρ", "sigma" to "σ", "tau" to "τ",
        "phi" to "φ", "varphi" to "φ", "chi" to "χ", "psi" to "ψ", "omega" to "ω", "Gamma" to "Γ", "Delta" to "Δ", "Theta" to "Θ", "Lambda" to "Λ",
        "Pi" to "Π", "Sigma" to "Σ", "Phi" to "Φ", "Psi" to "Ψ", "Omega" to "Ω",
        "sin" to "sin", "cos" to "cos", "tan" to "tan", "sec" to "sec", "csc" to "cosec", "cosec" to "cosec", "cot" to "cot", "log" to "log", "ln" to "ln",
        "exp" to "exp", "lim" to "lim", "max" to "max", "min" to "min", "det" to "det", "%" to "%", "{" to "{", "}" to "}", "&" to "&", "$" to "$", "#" to "#", "_" to "_",
        "," to " ", ";" to " ", ":" to " ", "!" to "", " " to " ", "quad" to "  ", "qquad" to "    ", "\\" to "\n", "lbrace" to "{", "rbrace" to "}",
        "langle" to "⟨", "rangle" to "⟩", "lfloor" to "⌊", "rfloor" to "⌋", "lceil" to "⌈", "rceil" to "⌉", "vert" to "|", "mid" to "|",
    )
    private val SUP = mapOf('0' to '⁰', '1' to '¹', '2' to '²', '3' to '³', '4' to '⁴', '5' to '⁵', '6' to '⁶', '7' to '⁷', '8' to '⁸', '9' to '⁹',
        '+' to '⁺', '-' to '⁻', '−' to '⁻', '=' to '⁼', '(' to '⁽', ')' to '⁾', 'n' to 'ⁿ', 'i' to 'ⁱ', 'x' to 'ˣ', 'y' to 'ʸ', 'a' to 'ᵃ', 'b' to 'ᵇ',
        'c' to 'ᶜ', 'd' to 'ᵈ', 'e' to 'ᵉ', 'k' to 'ᵏ', 'm' to 'ᵐ', 't' to 'ᵗ', 'r' to 'ʳ', 's' to 'ˢ', 'T' to 'ᵀ', '°' to '°', '′' to '′', '/' to 'ᐟ')
    private val SUB = mapOf('0' to '₀', '1' to '₁', '2' to '₂', '3' to '₃', '4' to '₄', '5' to '₅', '6' to '₆', '7' to '₇', '8' to '₈', '9' to '₉',
        '+' to '₊', '-' to '₋', '=' to '₌', '(' to '₍', ')' to '₎', 'a' to 'ₐ', 'e' to 'ₑ', 'o' to 'ₒ', 'x' to 'ₓ', 'i' to 'ᵢ', 'r' to 'ᵣ', 'n' to 'ₙ',
        'm' to 'ₘ', 'k' to 'ₖ', 'p' to 'ₚ', 's' to 'ₛ', 't' to 'ₜ', 'h' to 'ₕ', 'l' to 'ₗ', 'j' to 'ⱼ', 'v' to 'ᵥ', 'u' to 'ᵤ')

    fun texToUnicode(tex: String): String = runCatching { Parser(tex).run() }.getOrDefault(tex)

    private class Parser(val s: String) {
        var i = 0
        fun run(): String = seq(stopAt = null).replace(Regex(" {2,}"), " ").trim()

        /** reads until [stopAt] ('}' or ']') or the end */
        fun seq(stopAt: Char?): String {
            val out = StringBuilder()
            while (i < s.length) {
                val c = s[i]
                if (stopAt != null && c == stopAt) { i++; return out.toString() }
                when (c) {
                    '\\' -> out.append(command())
                    '{' -> { i++; out.append(seq('}')) }
                    '}' -> i++
                    '^' -> { i++; out.append(script(SUP, "^")) }
                    '_' -> { i++; out.append(script(SUB, "_")) }
                    '~' -> { i++; out.append(' ') }
                    '-' -> { i++; out.append('−') }
                    else -> { i++; out.append(c) }
                }
            }
            return out.toString()
        }

        /** one argument: {…} or a single character / command */
        fun arg(): String {
            while (i < s.length && s[i] == ' ') i++
            if (i >= s.length) return ""
            return when (s[i]) {
                '{' -> { i++; seq('}') }
                '\\' -> command()
                else -> s[i++].toString().let { if (it == "-") "−" else it }
            }
        }

        fun script(map: Map<Char, Char>, mark: String): String {
            val a = arg()
            val conv = a.map { map[it] }
            return if (a.isNotEmpty() && conv.all { it != null }) conv.joinToString("") else if (a.length == 1) "$mark$a" else "$mark($a)"
        }

        fun group(x: String) = if (x.length <= 1 || x.all { it.isLetterOrDigit() || it == '.' || it == '′' || it in "²³¹⁰⁴⁵⁶⁷⁸⁹" }) x else "($x)"

        fun command(): String {
            i++ // backslash
            if (i >= s.length) return ""
            val start = i
            if (s[i].isLetter()) { while (i < s.length && s[i].isLetter()) i++ } else i++
            val name = s.substring(start, i)
            return when (name) {
                "frac", "dfrac", "tfrac", "cfrac" -> { val a = arg(); val b = arg(); "${group(a)}/${group(b)}" }
                "sqrt" -> {
                    var root = ""
                    if (i < s.length && s[i] == '[') { i++; root = seq(']') }
                    val a = arg()
                    val r = when (root) { "3" -> "∛"; "4" -> "∜"; "" -> "√"; else -> root.map { SUP[it] ?: it }.joinToString("") + "√" }
                    r + group(a)
                }
                "text", "mathrm", "textrm", "operatorname", "mathbf", "textbf", "mathit", "textit", "mathsf", "mbox", "boldsymbol", "bm", "displaystyle" ->
                    if (name == "displaystyle") "" else arg()
                "vec", "overrightarrow" -> arg() + "⃗"
                "hat", "widehat" -> arg() + "̂"
                "bar", "overline" -> arg().map { "$it̅" }.joinToString("")
                "dot" -> arg() + "̇"
                "underline" -> { val a = arg(); if (a.isBlank()) "_____" else a }
                "hspace", "vspace", "phantom", "label" -> { arg(); " " }
                "left", "right", "big", "Big", "bigg", "Bigg", "bigl", "bigr", "Bigl", "Bigr" -> {
                    if (i < s.length && s[i] == '.') { i++; "" } else if (i < s.length && s[i] == '\\') command() else if (i < s.length) s[i++].toString() else ""
                }
                "begin", "end" -> { arg(); "" }
                else -> SYMBOLS[name] ?: name
            }
        }
    }
}
