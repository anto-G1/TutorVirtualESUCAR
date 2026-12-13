package cl.duoc.tutorvirtual.cloud

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.gson.annotations.SerializedName
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeParseException
import java.util.concurrent.TimeUnit

internal data class HolidayResponse(
    @SerializedName("date") val date: String?,
    @SerializedName("localName") val localName: String?,
    @SerializedName("countryCode") val countryCode: String?,
    @SerializedName("global") val national: Boolean?,
    @SerializedName("types") val types: List<String>?
)

internal data class ChileHoliday(val date: LocalDate, val name: String)

internal fun nationalChileHolidays(year: Int, rows: List<HolidayResponse>): List<ChileHoliday> =
    rows.mapNotNull { row ->
        if (row.countryCode != "CL" || row.national != true || "Public" !in row.types.orEmpty()) {
            return@mapNotNull null
        }
        val label = row.localName?.trim()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
        val date = try {
            LocalDate.parse(row.date ?: return@mapNotNull null)
        } catch (_: DateTimeParseException) {
            return@mapNotNull null
        }
        if (date.year == year) ChileHoliday(date, label) else null
    }.distinct().sortedBy { it.date }

internal interface ChileHolidayApi {
    @GET("api/v3/PublicHolidays/{year}/CL")
    suspend fun holidays(@Path("year") year: Int): List<HolidayResponse>
}

internal data class ChileHolidayState(
    val loading: Boolean = true,
    val failed: Boolean = false,
    val holidays: List<ChileHoliday> = emptyList()
)

internal class ChileHolidayViewModel(private val api:ChileHolidayApi = Retrofit.Builder()
        .baseUrl("https://date.nager.at/")
        .client(OkHttpClient.Builder().callTimeout(10, TimeUnit.SECONDS).build())
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(ChileHolidayApi::class.java)) : ViewModel() {

    val year = LocalDate.now(ZoneId.of("America/Santiago")).year
    private val mutable = MutableStateFlow(ChileHolidayState())
    val state = mutable.asStateFlow()

    init {
        reload()
    }

    fun reload() {
        mutable.value = ChileHolidayState()
        viewModelScope.launch {
            try {
                mutable.value = ChileHolidayState(
                    loading = false,
                    holidays = nationalChileHolidays(year, api.holidays(year))
                )
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                mutable.value = ChileHolidayState(loading = false, failed = true)
            }
        }
    }
}
