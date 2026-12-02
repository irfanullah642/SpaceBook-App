package pk.wantuch.spacebook.domain.model


/** What a call to the site came back as; screens show [Failure.message] and keep working offline. */
sealed interface ApiResult<out T> {
    data class Success<T>(val value: T) : ApiResult<T>
    data class Failure(val message: String, val code: Int = 0, val offline: Boolean = false) : ApiResult<Nothing>
}

/** The one message users see when something fails on our side: no codes, no technical words. */
const val FRIENDLY_ERROR = "Something went wrong on our side. Please try again in a moment."
