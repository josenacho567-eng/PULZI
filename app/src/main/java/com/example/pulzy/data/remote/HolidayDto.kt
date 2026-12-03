package com.example.pulzy.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * DTO que mapea la respuesta JSON de la API Nager.Date v4:
 * GET https://nagerholidays.com/api/v4/Holidays/BO/{year}
 */
@Serializable
data class HolidayDto(
    @SerialName("date") val date: String,
    @SerialName("name") val name: String,
    @SerialName("localName") val localName: String? = null,
    @SerialName("countryCode") val countryCode: String? = null,
    @SerialName("fixed") val fixed: Boolean? = null,
    @SerialName("global") val global: Boolean? = null,
    @SerialName("counties") val counties: List<String>? = null,
    @SerialName("launchYear") val launchYear: Int? = null,
    @SerialName("types") val types: List<String>? = null,
    @SerialName("nationalHoliday") val nationalHoliday: Boolean? = null,
    @SerialName("subdivisionCodes") val subdivisionCodes: List<String>? = null,
    @SerialName("holidayTypes") val holidayTypes: List<String>? = null
)
