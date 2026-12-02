package pk.wantuch.spacebook.domain.repository

/** Who is signed in: the only thing the domain needs to know about the session. */
interface SessionRepository {
    /** The signed-in student's id, or null when nobody is signed in. */
    suspend fun currentUserId(): Int?
}
