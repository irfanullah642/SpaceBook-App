package pk.wantuch.spacebook.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class CtBookRef(val s: String = "", val name: String = "", val n: Int = 0, val file: String = "", val bank: Int = 0)

@Serializable
data class CtIndex(val v: Int = 0, val n: Int = 100, val classes: Map<String, List<CtBookRef>> = emptyMap())

/** one MCQ of a class test: question, options, answer, explanation, chapter (0-based, -1 unknown), topic line, Urdu */
@Serializable
data class CtItem(val q: String = "", val o: List<String> = emptyList(), val a: Int = 0, val e: String? = null, val u: Int = -1, val t: String? = null, val ur: String? = null)

/** one book's paper: its 100 (or fewer) question ids in order, each one's alternatives, and every item by id */
@Serializable
data class CtBook(
    val v: Int = 0, val cls: Int = 0, val s: String = "", val name: String = "",
    val qs: List<String> = emptyList(), val alt: Map<String, List<String>> = emptyMap(), val items: Map<String, CtItem> = emptyMap(),
)

@Serializable
data class CtClassFile(val books: Map<String, CtBook> = emptyMap())

/** one class of a Class wise Test (assets/classwise/<test>.json): the class's books, its target size (N x 100), changes per question (N - 1),
 *  and one slot per question: "bookIndex:itemId|bookIndex:itemId|..." (the question first, then its changes) */
@Serializable
data class CwClass(val b: List<String> = emptyList(), val target: Int = 0, val ch: Int = 0, val n: Int = 0, val sl: List<String> = emptyList())

@Serializable
data class CwFile(val v: Int = 0, val test: String = "", val classes: Map<String, CwClass> = emptyMap())

/** a resolved MCQ of a Class wise Test: its book (subject id), item id and the item */
data class CwRef(val s: String, val id: String, val item: CtItem)
