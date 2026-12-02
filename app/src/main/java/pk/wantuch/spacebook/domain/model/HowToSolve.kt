package pk.wantuch.spacebook.domain.model


/**
 * "How to solve" on Tests Preps (Irfan, 2026-11-22), the same rules as the website (public/sb-pastprep.js, hs* functions):
 * which questions are maths questions, and their working step by step. A sum in the question (brackets, powers, × ÷, then + −, exact
 * fractions) is worked out here and used only when it reaches the answer key; otherwise the explanation is split into steps.
 * The detailed solution of SpaceBook AI comes from the server (api/ask.php?action=solve), see PastPrepViewModel.solve.
 */
data class SolveItem(val q: String, val o: List<String>, val a: Int, val e: String = "")
data class SolveStep(val title: String, val work: String)
data class SolveResult(val steps: List<SolveStep>, val answer: String)

object HowToSolve {
    private val SUBJ = Regex("""-(math|stat)\b""", RegexOption.IGNORE_CASE)
    private val STRONG = Regex(
        """\b(rational|irrational|integers?|natural numbers?|prime (numbers?|factors?|factori[sz]ation)|polynomials?|quadratic|matri(x|ces)|determinant|derivatives?|differentiat\w*|integrals?|logarithms?|l\.c\.m|lcm|h\.c\.f|hcf|g\.c\.d|gcd|perimeter|circumference|hypotenuse|pythagoras|simplify|factori[sz]e|square roots?|cube roots?|percent(age)?|fractions?|equations?|inequalit\w*|ratio|proportion|arithmetic mean|probability|trigonometr\w*)\b""",
        RegexOption.IGNORE_CASE,
    )
    private val WORD = Regex(
        """\b(solve|evaluate|calculate|find|value|sum|product|difference|quotient|remainder|divided|multiplied|times|added|subtract\w*|plus|minus|speed|velocity|distance|acceleration|force|interest|profit|loss|discount|cost|price|rs\.?|rupees|km|kg|cm|metres?|meters?|hours?|minutes?|days?|men|age|marks|average|digits?|squares?|cubes?|cubic|power|volume|area|length|width|height|radius|diameter)\b""",
        RegexOption.IGNORE_CASE,
    )
    /** computer, geography and general-knowledge questions that only sound like maths */
    private val NOT = Regex("""\b(ms[- ]?excel|excel|ms[- ]?word|spreadsheet|program(ming)?|c\+\+|java|python|html|software|keyboard|pakistan'?s?|country|countries|earth'?s?|ocean|world'?s?|population)\b""", RegexOption.IGNORE_CASE)
    private val TEX_MATH = Regex("""\$[^$]*(\\(frac|sqrt|times|div|cdot|pi|sin|cos|tan|log|int|sum|theta|alpha)|[=+^_<>]|\d\s*[-−]\s*\d)[^$]*\$""")
    private val EXPR = Regex("""[√∛π∑∫]|\d\s*[×÷*]\s*\(?\d|\d\s*[+=^]\s*\(?\d|\d\s+[-−xX/]\s+\(?\d""")

    private fun plainOpt(t: String) = t.replace(Regex("""\$+"""), " ").replace(Regex("""\\[a-zA-Z]+"""), " ").trim()
    private fun numOpt(t: String): Boolean { val p = plainOpt(t); return p.any { it.isDigit() } && p.count { it in 'a'..'z' || it in 'A'..'Z' } <= 12 }

    /** a maths question: a maths or statistics book ([s]), LaTeX maths, a sum like 45 + 32, or a word problem with numbers in the options */
    fun isMath(q: String?, o: List<String>?, s: String?): Boolean {
        if (!s.isNullOrBlank() && SUBJ.containsMatchIn(s)) return true
        val t = q.orEmpty()
        val opts = o.orEmpty()
        if (TEX_MATH.containsMatchIn(t + " " + opts.joinToString(" "))) return true
        if (EXPR.containsMatchIn(t)) return true
        if (NOT.containsMatchIn(t)) return false
        if (STRONG.containsMatchIn(t)) return true
        val nums = Regex("""\d+(\.\d+)?""").findAll(t).count()
        return nums >= 1 && WORD.containsMatchIn(t) && opts.count { numOpt(it) } >= minOf(3, opts.size)
    }

    // ------------------------------------------------------------ exact numbers (fractions of Longs; null = too big)

    private data class Fr(val n: Long, val d: Long)
    private tailrec fun gcd(a: Long, b: Long): Long = if (b == 0L) (if (a == 0L) 1L else Math.abs(a)) else gcd(b, a % b)
    private fun fr(n: Long, d: Long): Fr? {
        if (d == 0L) return null
        val g = gcd(Math.abs(n), Math.abs(d))
        return if (d < 0) Fr(-n / g, -d / g) else Fr(n / g, d / g)
    }
    private fun safe(block: () -> Fr?): Fr? = try { block() } catch (e: ArithmeticException) { null }
    private fun op(a: Fr?, o: Char, b: Fr?): Fr? {
        if (a == null || b == null) return null
        return safe {
            when (o) {
                '+' -> fr(Math.addExact(Math.multiplyExact(a.n, b.d), Math.multiplyExact(b.n, a.d)), Math.multiplyExact(a.d, b.d))
                '-' -> fr(Math.subtractExact(Math.multiplyExact(a.n, b.d), Math.multiplyExact(b.n, a.d)), Math.multiplyExact(a.d, b.d))
                '×' -> fr(Math.multiplyExact(a.n, b.n), Math.multiplyExact(a.d, b.d))
                '÷' -> if (b.n == 0L) null else fr(Math.multiplyExact(a.n, b.d), Math.multiplyExact(a.d, b.n))
                '^' -> if (b.d != 1L || b.n < 0 || b.n > 12) null else {
                    var r = Fr(1, 1)
                    repeat(b.n.toInt()) { r = fr(Math.multiplyExact(r.n, a.n), Math.multiplyExact(r.d, a.d)) ?: return@safe null }
                    r
                }
                else -> null
            }
        }
    }
    private var fracs = false
    private fun parseNum(raw: String): Fr? {
        val s = raw.replace(Regex(""",(?=\d{3}\b)"""), "")
        Regex("""^(\d{1,9})⁄(\d{1,9})$""").find(s)?.let { fracs = true; return fr(it.groupValues[1].toLong(), it.groupValues[2].toLong()) }
        val m = Regex("""^(\d*)(?:\.(\d+))?$""").find(s) ?: return null
        val whole = m.groupValues[1]
        val dec = m.groupValues[2]
        if ((whole + dec).isEmpty() || (whole + dec).length > 15) return null
        var den = 1L
        repeat(dec.length) { den *= 10 }
        return fr(((whole.ifEmpty { "0" }) + dec).toLong(), den)
    }
    /** a whole number, an exact decimal, or \frac{n}{d} (always \frac when the question has fractions) */
    private fun show(f: Fr): String {
        val sign = if (f.n < 0) "-" else ""
        if (fracs && f.d != 1L) return sign + "\\frac{" + Math.abs(f.n) + "}{" + f.d + "}"
        var d = f.d; var two = 0; var five = 0
        while (d % 2 == 0L) { d /= 2; two++ }
        while (d % 5 == 0L) { d /= 5; five++ }
        val places = maxOf(two, five)
        if (d == 1L && places <= 8) {
            val v = java.math.BigDecimal(f.n).divide(java.math.BigDecimal(f.d)).setScale(places)
            return v.stripTrailingZeros().toPlainString()
        }
        return sign + "\\frac{" + Math.abs(f.n) + "}{" + f.d + "}"
    }

    private class Tok(val num: Fr? = null, val op: Char? = null, val t: Char? = null, val neg: Boolean = false, val lcd: Boolean = false, val tex: String? = null)

    private fun tokens(src: String): List<Tok>? {
        val s = src.replace(Regex("""\s+"""), " ")
        val out = ArrayList<Tok>()
        var i = 0
        val numRe = Regex("""^\d+⁄\d+|^\d[\d,]*(?:\.\d+)?|^\.\d+""")
        while (i < s.length) {
            val c = s[i]
            if (c == ' ') { i++; continue }
            val prev = out.lastOrNull()
            val operand = prev == null || prev.op != null || prev.t == '('
            val m = numRe.find(s.substring(i))
            if (m != null) {
                if (prev != null && (prev.num != null || prev.t == ')')) return null
                var f = parseNum(m.value) ?: return null
                if (prev != null && prev.neg) { out.removeAt(out.size - 1); f = Fr(-f.n, f.d) }
                out.add(Tok(num = f)); i += m.value.length; continue
            }
            if (c == '(' || c == ')') {
                if (c == '(' && prev != null && (prev.num != null || prev.t == ')')) out.add(Tok(op = '×'))
                out.add(Tok(t = c)); i++; continue
            }
            val o = when (c) { '+' -> '+'; '-', '−', '–' -> '-'; '×', '*', 'x', 'X', '·' -> '×'; '÷', '/', ':' -> '÷'; '^' -> '^'; else -> null } ?: return null
            if (operand) {
                if (o == '-' && !(prev?.neg ?: false)) { out.add(Tok(neg = true)); i++; continue }
                return null
            }
            out.add(Tok(op = o)); i++
        }
        var depth = 0
        for (t in out) { if (t.t == '(') depth++; if (t.t == ')' && --depth < 0) return null }
        val last = out.lastOrNull()
        return if (depth == 0 && out.size >= 3 && last != null && (last.num != null || last.t == ')')) out else null
    }

    private fun tex(toks: List<Tok>): String = toks.joinToString("") { t ->
        when {
            t.num != null -> { val x = t.tex ?: show(t.num); if (t.num.n < 0) "\\left($x\\right)" else x }
            t.op != null -> when (t.op) { '×' -> " \\times "; '÷' -> " \\div "; '^' -> "^"; else -> " ${t.op} " }
            else -> t.t.toString()
        }
    }.replace(Regex("""\^(\(?[^ ()]+\)?)"""), "^{$1}").replace(Regex("""\s+"""), " ").trim()

    private val WHY = mapOf('^' to "Work out the power", '×' to "Multiply", '÷' to "Divide", '+' to "Add", '-' to "Subtract")

    /** one step: the innermost brackets first; in them (or in the whole sum) powers, then × ÷, then + − (left to right) */
    private fun reduce(toks: List<Tok>): Pair<List<Tok>, String>? {
        var lo = 0; var hi = toks.size
        for (i in toks.indices) {
            if (toks[i].t == '(') lo = i + 1
            if (toks[i].t == ')') { hi = i; break }
        }
        if (hi - lo == 1 && toks[lo].num != null && lo > 0) return (toks.subList(0, lo - 1) + toks[lo] + toks.subList(hi + 1, toks.size)) to "Open the bracket"
        var at = -1
        for (group in listOf(listOf('^'), listOf('×', '÷'), listOf('+', '-'))) {
            if (at >= 0) break
            for (j in lo until hi) if (toks[j].op != null && toks[j].op in group) { at = j; break }
        }
        if (at < 1 || toks[at - 1].num == null || at + 1 >= toks.size || toks[at + 1].num == null) return null
        val a = toks[at - 1]; val b = toks[at + 1]; val o = toks[at].op!!
        val inside = if (lo > 0) "Inside the bracket: " else ""
        val an = a.num!!; val bn = b.num!!
        if (fracs && (o == '+' || o == '-') && an.d != bn.d && !(a.lcd && b.lcd)) {
            val l = try { Math.multiplyExact(an.d / gcd(an.d, bn.d), bn.d) } catch (e: ArithmeticException) { -1L }
            if (l in 1..1_000_000) {
                fun over(f: Fr) = "\\frac{" + Math.abs(f.n) * (l / f.d) + "}{" + l + "}"
                val c = toks.toMutableList()
                c[at - 1] = Tok(num = an, lcd = true, tex = over(an))
                c[at + 1] = Tok(num = bn, lcd = true, tex = over(bn))
                return c to "${inside}Make the denominators the same (LCM of ${an.d} and ${bn.d} is $l)"
            }
        }
        val v = op(an, o, bn) ?: return null
        var next = toks.subList(0, at - 1) + Tok(num = v) + toks.subList(at + 2, toks.size)
        val k = at - 1
        if (k >= 1 && next[k - 1].t == '(' && k + 1 < next.size && next[k + 1].t == ')') next = next.subList(0, k - 1) + next[k] + next.subList(k + 2, next.size)
        return next to inside + WHY.getValue(o)
    }

    private class Worked(val lines: List<Pair<String, String>>, val value: Fr, val pct: Boolean = false)

    /** the sum in a question ("Add 0.98+45.102+…", "Simplify $3 + 4 \times 2$"), worked out line by line */
    private fun arith(q: String): Worked? {
        fracs = false
        val s = q.replace(Regex("""\\times|\\cdot"""), "×").replace("\\div", "÷").replace(Regex("""\\left|\\right"""), "")
            .replace(Regex("""\\[dt]?frac\{(\d+)\}\{(\d+)\}"""), " $1⁄$2 ")
            .replace(Regex("""(^|[^\d.,⁄])(\d{1,4})/(\d{1,4})(?![\d.⁄])"""), "$1 $2⁄$3 ")
            .replace(Regex("""\\frac\{([^{}]+)\}\{([^{}]+)\}"""), "(($1)÷($2))").replace(Regex("""\^\{([^{}]+)\}"""), "^($1)")
            .replace(Regex("""\\[,;! ]"""), " ").replace(Regex("""[{}$]"""), " ")
        var best: List<Tok>? = null
        for (r in Regex("""[(\d.][\d\s.,⁄+\-−–×÷*/^()xX·]*[\d)]""").findAll(s)) {
            val t = tokens(r.value.trim()) ?: continue
            if (t.any { it.op != null } && (best == null || t.size > best.size)) best = t
        }
        var cur = best ?: return null
        val lines = mutableListOf(tex(cur) to "")
        var k = 0
        while (k++ < 40 && !(cur.size == 1 && cur[0].num != null)) {
            val (next, why) = reduce(cur) ?: return null
            cur = next
            val tx = tex(cur)
            if (tx != lines.last().first) lines.add(tx to why)
        }
        val v = cur.singleOrNull()?.num ?: return null
        return if (lines.size <= 14) Worked(lines, v) else null
    }

    /** "15% of 240" */
    private fun percent(q: String): Worked? {
        val m = Regex("""(\d+(?:\.\d+)?)\s*(?:\\?%|percent)\s*of\s*(?:rs\.?\s*)?(\d[\d,]*(?:\.\d+)?)""", RegexOption.IGNORE_CASE).find(q.replace("$", "")) ?: return null
        fracs = false
        val p = parseNum(m.groupValues[1]) ?: return null
        val x = parseNum(m.groupValues[2]) ?: return null
        val v = op(op(p, '÷', Fr(100, 1)), '×', x) ?: return null
        return Worked(listOf("${show(p)}\\% \\text{ of } ${show(x)}" to "", "\\frac{${show(p)}}{100} \\times ${show(x)}" to "Percent means \"out of 100\": write it as a fraction",
            show(v) to "Multiply"), v, pct = true)
    }

    /** the number an option stands for ("135 km", "$\frac{3}{4}$", "1,250"), or null */
    private fun optVal(t: String): Fr? {
        val s = t.replace("$", "").replace(Regex("""\\mathbin\{-\}|−"""), "-").trim()
        (Regex("""^(-?)\\frac\{(\d+)\}\{(\d+)\}""").find(s) ?: Regex("""^(-?)(\d+)\s*/\s*(\d+)(?![\d.])""").find(s))?.let { m ->
            val f = safe { fr(m.groupValues[2].toLong(), m.groupValues[3].toLong()) } ?: return null
            return if (m.groupValues[1].isNotEmpty()) Fr(-f.n, f.d) else f
        }
        val m = Regex("""^(?:rs\.?\s*)?(-?)(\d[\d,]*(?:\.\d+)?|\.\d+)""", RegexOption.IGNORE_CASE).find(s) ?: return null
        val v = parseNum(m.groupValues[2]) ?: return null
        return if (m.groupValues[1].isNotEmpty()) Fr(-v.n, v.d) else v
    }
    private fun same(a: Fr?, b: Fr?): Boolean = a != null && b != null &&
        try { Math.multiplyExact(a.n, b.d) == Math.multiplyExact(b.n, a.d) } catch (e: ArithmeticException) { false }

    /** the explanation as steps: one line or sentence each; "a = b = c" becomes "a = b" with "= c" under it */
    private fun split(e: String?): List<String> {
        val out = mutableListOf<String>()
        for (raw in (e ?: "").split(Regex("""\n+"""))) {
            val line = raw.trim()
            if (line.isEmpty() || line.startsWith("last verified", ignoreCase = true)) continue
            if (line.startsWith("additional information", ignoreCase = true)) break
            val parts = mutableListOf<String>()
            val cur = StringBuilder()
            var inM = false
            for (i in line.indices) {
                val c = line[i]
                if (c == '$') inM = !inM
                val sentence = c == '.' && line.getOrNull(i + 1) == ' ' && (line.getOrNull(i + 2)?.isUpperCase() == true) && line.getOrNull(i - 1)?.isDigit() != true
                if (!inM && (c == ';' || sentence)) {
                    if (cur.isNotBlank()) parts.add(cur.toString().trim() + if (c == '.') "." else "")
                    cur.clear()
                    continue
                }
                cur.append(c)
            }
            if (cur.isNotBlank()) parts.add(cur.toString().trim())
            parts.forEach { out.add(chain(it)) }
            if (out.size >= 8) break
        }
        return out
    }
    private fun chain(p: String): String = Regex("""\$([^$]+)\$""").replace(p) { mr ->
        val m = mr.groupValues[1]
        val bits = mutableListOf<String>()
        var depth = 0
        val cur = StringBuilder()
        for (i in m.indices) {
            val c = m[i]
            if (c == '{') depth++
            if (c == '}') depth--
            if (c == '=' && depth == 0 && m.getOrNull(i - 1)?.let { it in "<>!\\" } != true) { bits.add(cur.toString().trim()); cur.clear(); continue }
            cur.append(c)
        }
        bits.add(cur.toString().trim())
        if (bits.size < 3 || bits.drop(1).any { it.isEmpty() }) mr.value
        else "$" + (if (bits[0].isNotEmpty()) bits[0] + " " else "") + "= " + bits[1] + "$" + bits.drop(2).joinToString("") { "\n$= $it$" }
    }

    /** the steps of one MCQ, as on the website */
    fun steps(x: SolveItem): SolveResult {
        val ans = x.o.getOrNull(x.a).orEmpty()
        val letter = ('A' + x.a).toString()
        val q = QuestionText.stem(x.q)
        val steps = mutableListOf<SolveStep>()
        var w = runCatching { percent(q) ?: arith(q) }.getOrNull()
        if (w != null && !same(w.value, optVal(ans))) w = null   // never a worked sum that misses the answer key
        if (w != null) {
            val first = w.lines[0].first
            val mixed = Regex("""\\times|\\div|\^|\(""").containsMatchIn(first) && Regex(""" [+-] """).containsMatchIn(first)
            steps.add(SolveStep(if (w.pct) "Write what is asked" else if (mixed) "Write the sum (brackets and powers first, then × and ÷, then + and −)" else "Write the sum", "$$first$"))
            w.lines.drop(1).forEach { (tx, why) -> steps.add(SolveStep(why, "$= $tx$")) }
        } else {
            val ex = split(x.e)
            ex.forEach { steps.add(SolveStep("", it)) }
            if (ex.isEmpty()) steps.add(SolveStep("Test the options", "Check each option against what the question gives: only one of them fits. The detailed solution below shows the working."))
        }
        steps.add(SolveStep("Choose the answer", "The working gives option $letter: $ans"))
        return SolveResult(steps, "$letter) $ans")
    }
}
