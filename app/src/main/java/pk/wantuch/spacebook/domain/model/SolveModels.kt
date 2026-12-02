package pk.wantuch.spacebook.domain.model

import kotlinx.serialization.Serializable

/** "How to solve" on Tests Preps: one MCQ sent to api/ask.php?action=solve (AskController::solve) */
@Serializable
data class SolveBody(val q: String, val o: List<String>, val a: Int, val e: String = "")

@Serializable
data class SolveStepDto(val title: String = "", val work: String = "")

/** the worked solution; ai = false when the AI assistant is switched off (then only the steps from the book are shown) */
@Serializable
data class SolveDto(
    val ok: Boolean = false, val ai: Boolean? = null, val steps: List<SolveStepDto> = emptyList(), val answer: String = "",
    val error: String? = null, val limit: Boolean = false, val cached: Boolean = false,
)
