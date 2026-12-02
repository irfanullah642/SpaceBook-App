package pk.wantuch.spacebook.domain.repository

import pk.wantuch.spacebook.domain.model.ApiResult
import pk.wantuch.spacebook.domain.model.SalePlansDto

/** The plans the student can buy (api/v2/plans.php): prices, offers and the support WhatsApp number. */
interface SalePlansRepository {
    suspend fun load(): ApiResult<SalePlansDto>
}
