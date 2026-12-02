package pk.wantuch.spacebook.platform

import android.content.Context
import pk.wantuch.spacebook.domain.model.GrammarSummary
import pk.wantuch.spacebook.domain.model.ProjectWords

/** Reads the ProjectWords file that the app carries in its assets (the Android side of ProjectWords.parse). */
fun ProjectWords.Companion.load(context: Context): ProjectWords? =
    runCatching { context.assets.open("site/js/word_stats_summary.js").bufferedReader().use { it.readText() } }.getOrNull()?.let { parse(it) }

/** Reads the GrammarSummary file that the app carries in its assets (the Android side of GrammarSummary.parse). */
fun GrammarSummary.Companion.load(context: Context): GrammarSummary? =
    runCatching { context.assets.open("site/content/grammar/index.json").bufferedReader().use { it.readText() } }.getOrNull()?.let { parse(it) }
