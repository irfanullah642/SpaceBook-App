package pk.wantuch.spacebook.domain.repository

import pk.wantuch.spacebook.domain.model.ApiResult
import pk.wantuch.spacebook.domain.model.OkResponse
import pk.wantuch.spacebook.domain.model.SendOtpResponse
import pk.wantuch.spacebook.domain.model.UserDto

/** Sign in, sign up, reset the password, verify the email, delete the account. The data layer implements it (data.repo.AuthRepositoryImpl); screens and use-cases depend on this interface only. */
interface AuthRepository {
    suspend fun login(whatsapp: String, password: String): ApiResult<UserDto>
    suspend fun googleLogin(idToken: String, name: String?, ref: String? = null): ApiResult<UserDto>

    /**
     * The sign-in was stopped (device limit): remove the old device [ref] with the emailed [code] and sign this phone in.
     * An empty [ticket] means this phone is already signed in (nothing to sign in again).
     */
    suspend fun swapDevice(ticket: String, code: String, ref: String): ApiResult<Unit>
    suspend fun sendSignupCode(email: String, name: String): ApiResult<SendOtpResponse>
    suspend fun sendResetCode(email: String): ApiResult<SendOtpResponse>
    suspend fun resetPassword(email: String, code: String, password: String): ApiResult<UserDto>
    suspend fun register(name: String, email: String, whatsapp: String, password: String, code: String, ref: String = ""): ApiResult<UserDto>
    suspend fun sendEmailVerify(email: String): ApiResult<SendOtpResponse>
    suspend fun confirmEmailVerify(email: String, code: String): ApiResult<OkResponse>
    suspend fun refreshUser()
    suspend fun deleteAccount(password: String?, confirmWord: String?): ApiResult<OkResponse>
    suspend fun logout()
    suspend fun guestEventCount(): Int
    suspend fun adoptGuestEvents(userId: Int)
    suspend fun keepGuestEventsOnDevice()
}
