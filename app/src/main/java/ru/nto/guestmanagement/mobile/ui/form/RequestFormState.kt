package ru.nto.guestmanagement.mobile.ui.form

import androidx.annotation.StringRes
import ru.nto.guestmanagement.mobile.R
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.format.ResolverStyle
import java.util.Locale

data class FormErrors(
    @StringRes val fullName: Int? = null,
    @StringRes val phone: Int? = null,
    @StringRes val organization: Int? = null,
    @StringRes val purpose: Int? = null,
    @StringRes val date: Int? = null,
    @StringRes val validFrom: Int? = null,
    @StringRes val validTo: Int? = null,
) {
    val hasErrors: Boolean
        get() = fullName != null ||
                phone != null ||
                organization != null ||
                purpose != null ||
                date != null ||
                validFrom != null ||
                validTo != null
}

data class FormValidation(
    val errors: FormErrors = FormErrors(),
    val validFrom: LocalDateTime? = null,
    val validTo: LocalDateTime? = null,
)

object FormFieldKeys {
    const val FULL_NAME = "fullName"
    const val PHONE = "phone"
    const val ORGANIZATION = "organization"
    const val PURPOSE = "purpose"
    const val VALID_FROM = "validFrom"
    const val VALID_TO = "validTo"
}

data class RequestFormState(
    val fullName: String = "",
    val phone: String = "",
    val organization: String = "",
    val purpose: String = "",
    val date: String = "",
    val timeFrom: String = "",
    val timeTo: String = "",
    val clientErrors: FormErrors = FormErrors(),
    val serverErrors: Map<String, String> = emptyMap(),
    @StringRes val commonError: Int? = null,
    val loading: Boolean = false,
    val attempted: Boolean = false,
)

private val formDateFormatter = DateTimeFormatter
    .ofPattern("dd.MM.uuuu", Locale.ROOT)
    .withResolverStyle(ResolverStyle.STRICT)

private val formTimeFormatter = DateTimeFormatter
    .ofPattern("HH:mm", Locale.ROOT)
    .withResolverStyle(ResolverStyle.STRICT)

private val phoneRegex = Regex("^\\+7\\d{10}$")

fun validateRequestForm(
    fullName: String,
    phone: String,
    organization: String,
    purpose: String,
    date: String,
    timeFrom: String,
    timeTo: String,
    now: LocalDateTime,
): FormValidation {
    val trimmedName = fullName.trim()
    val trimmedPhone = phone.trim()
    val trimmedOrganization = organization.trim()
    val trimmedPurpose = purpose.trim()

    val parsedDate = parseDate(date)
    val parsedFrom = parseTime(timeFrom)
    val parsedTo = parseTime(timeTo)

    val validFrom = if (parsedDate != null && parsedFrom != null) {
        LocalDateTime.of(parsedDate, parsedFrom)
    } else {
        null
    }

    val validTo = if (parsedDate != null && parsedTo != null) {
        LocalDateTime.of(parsedDate, parsedTo)
    } else {
        null
    }

    val errors = FormErrors(
        fullName = if (trimmedName.length !in 5..150) {
            R.string.form_error_full_name
        } else {
            null
        },
        phone = if (!phoneRegex.matches(trimmedPhone)) {
            R.string.form_error_phone
        } else {
            null
        },
        organization = if (trimmedOrganization.length > 150) {
            R.string.form_error_organization
        } else {
            null
        },
        purpose = if (trimmedPurpose.length !in 5..200) {
            R.string.form_error_purpose
        } else {
            null
        },
        date = if (parsedDate == null) {
            R.string.form_error_date
        } else {
            null
        },
        validFrom = when {
            parsedFrom == null -> R.string.form_error_time_from_format
            validFrom != null && validFrom.isBefore(now) -> R.string.form_error_time_from_past
            else -> null
        },
        validTo = when {
            parsedTo == null -> R.string.form_error_time_to_format
            validFrom != null &&
                    validTo != null &&
                    !validTo.isAfter(validFrom) -> R.string.form_error_time_to_order
            else -> null
        },
    )

    return FormValidation(
        errors = errors,
        validFrom = validFrom,
        validTo = validTo,
    )
}

private fun parseDate(value: String): LocalDate? =
    try {
        LocalDate.parse(value.trim(), formDateFormatter)
    } catch (e: DateTimeParseException) {
        null
    }

private fun parseTime(value: String): LocalTime? =
    try {
        LocalTime.parse(value.trim(), formTimeFormatter)
    } catch (e: DateTimeParseException) {
        null
    }