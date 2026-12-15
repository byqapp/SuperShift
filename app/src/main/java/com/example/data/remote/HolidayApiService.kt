package com.example.data.remote

import com.example.data.local.HolidayEntity
import com.example.data.model.ShiftDate
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.util.concurrent.TimeUnit
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query

@JsonClass(generateAdapter = true)
data class ApiHolidayDto(
  @Json(name = "holiday_date") val holidayDate: String? = null,
  @Json(name = "holiday_name") val holidayName: String? = null,
  @Json(name = "is_national_holiday") val isNationalHoliday: Boolean? = null,
)

interface HolidayApi {
  @GET("api")
  suspend fun getHolidaysByYear(@Query("year") year: Int): List<ApiHolidayDto>
}

object HolidayApiClient {
  private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()

  private val okHttpClient =
    OkHttpClient.Builder()
      .connectTimeout(8, TimeUnit.SECONDS)
      .readTimeout(8, TimeUnit.SECONDS)
      .build()

  val api: HolidayApi by lazy {
    Retrofit.Builder()
      .baseUrl("https://api-harilibur.vercel.app/")
      .client(okHttpClient)
      .addConverterFactory(MoshiConverterFactory.create(moshi))
      .build()
      .create(HolidayApi::class.java)
  }

  fun normalizeDateIso(raw: String?): ShiftDate? {
    if (raw.isNullOrBlank()) return null
    val parts = raw.trim().split("-")
    if (parts.size != 3) return null
    val y = parts[0].toIntOrNull() ?: return null
    val m = parts[1].toIntOrNull() ?: return null
    val d = parts[2].toIntOrNull() ?: return null
    if (m !in 1..12 || d !in 1..31) return null
    return ShiftDate(y, m, d)
  }
}

object IndonesiaHolidayFallback {
  fun getDefaultHolidaysForYear(year: Int): List<HolidayEntity> =
    when (year) {
      2025 ->
        listOf(
          h("2025-01-01", "Tahun Baru 2025 Masehi"),
          h("2025-01-27", "Isra Mikraj Nabi Muhammad SAW"),
          h("2025-01-29", "Tahun Baru Imlek 2576 Kongzili"),
          h("2025-03-29", "Hari Suci Nyepi (Tahun Baru Saka 1947)"),
          h("2025-03-31", "Hari Raya Idul Fitri 1446 Hijriah"),
          h("2025-04-01", "Hari Raya Idul Fitri 1446 Hijriah"),
          h("2025-04-18", "Wafat Yesus Kristus"),
          h("2025-04-20", "Kebangkitan Yesus Kristus (Paskah)"),
          h("2025-05-01", "Hari Buruh Internasional"),
          h("2025-05-12", "Hari Raya Waisak 2569 BE"),
          h("2025-05-29", "Kenaikan Yesus Kristus"),
          h("2025-06-01", "Hari Lahir Pancasila"),
          h("2025-06-06", "Hari Raya Idul Adha 1446 Hijriah"),
          h("2025-06-27", "1 Muharam Tahun Baru Islam 1447 H"),
          h("2025-08-17", "Proklamasi Kemerdekaan RI"),
          h("2025-09-05", "Maulid Nabi Muhammad SAW"),
          h("2025-12-25", "Kelahiran Yesus Kristus (Natal)"),
        )
      2026 ->
        listOf(
          h("2026-01-01", "Tahun Baru 2026 Masehi"),
          h("2026-01-16", "Isra Mikraj Nabi Muhammad SAW"),
          h("2026-02-17", "Tahun Baru Imlek 2577 Kongzili"),
          h("2026-03-19", "Hari Suci Nyepi (Tahun Baru Saka 1948)"),
          h("2026-03-21", "Hari Raya Idul Fitri 1447 Hijriah"),
          h("2026-03-22", "Hari Raya Idul Fitri 1447 Hijriah"),
          h("2026-04-03", "Wafat Yesus Kristus"),
          h("2026-04-05", "Kebangkitan Yesus Kristus (Paskah)"),
          h("2026-05-01", "Hari Buruh Internasional"),
          h("2026-05-14", "Kenaikan Yesus Kristus"),
          h("2026-05-27", "Hari Raya Idul Adha 1447 Hijriah"),
          h("2026-05-31", "Hari Raya Waisak 2570 BE"),
          h("2026-06-01", "Hari Lahir Pancasila"),
          h("2026-06-16", "1 Muharam Tahun Baru Islam 1448 H"),
          h("2026-08-17", "Proklamasi Kemerdekaan RI"),
          h("2026-08-25", "Maulid Nabi Muhammad SAW"),
          h("2026-12-25", "Kelahiran Yesus Kristus (Natal)"),
        )
      2027 ->
        listOf(
          h("2027-01-01", "Tahun Baru 2027 Masehi"),
          h("2027-01-05", "Isra Mikraj Nabi Muhammad SAW"),
          h("2027-02-06", "Tahun Baru Imlek 2578 Kongzili"),
          h("2027-03-08", "Hari Suci Nyepi (Tahun Baru Saka 1949)"),
          h("2027-03-10", "Hari Raya Idul Fitri 1448 Hijriah"),
          h("2027-03-11", "Hari Raya Idul Fitri 1448 Hijriah"),
          h("2027-03-26", "Wafat Yesus Kristus"),
          h("2027-03-28", "Kebangkitan Yesus Kristus (Paskah)"),
          h("2027-05-01", "Hari Buruh Internasional"),
          h("2027-05-06", "Kenaikan Yesus Kristus"),
          h("2027-05-17", "Hari Raya Idul Adha 1448 Hijriah"),
          h("2027-05-20", "Hari Raya Waisak 2571 BE"),
          h("2027-06-01", "Hari Lahir Pancasila"),
          h("2027-06-06", "1 Muharam Tahun Baru Islam 1449 H"),
          h("2027-08-15", "Maulid Nabi Muhammad SAW"),
          h("2027-08-17", "Proklamasi Kemerdekaan RI"),
          h("2027-12-25", "Kelahiran Yesus Kristus (Natal)"),
        )
      else ->
        listOf(
          h("$year-01-01", "Tahun Baru $year Masehi"),
          h("$year-05-01", "Hari Buruh Internasional"),
          h("$year-06-01", "Hari Lahir Pancasila"),
          h("$year-08-17", "Proklamasi Kemerdekaan RI"),
          h("$year-12-25", "Kelahiran Yesus Kristus (Natal)"),
        )
    }

  private fun h(dateIso: String, name: String): HolidayEntity {
    val year = dateIso.substring(0, 4).toInt()
    return HolidayEntity(
      dateIso = dateIso,
      year = year,
      name = name,
      isNational = true,
      isManual = false,
      isDeleted = false,
    )
  }
}
