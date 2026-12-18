package com.lfa.bbplaybook.contacts

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import org.json.JSONArray
import org.json.JSONObject

internal data class PersistedContactsState(
    val contacts: List<ContactItem>,
    val idCounter: Int
)

internal object ContactsPersistence {
    private const val PREFS_NAME = "pb_contacts_prefs"
    private const val KEY_CONTACTS_JSON = "contacts_json"
    private const val KEY_ID_COUNTER = "id_counter"

    fun load(context: Context): PersistedContactsState {
        return runCatching {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val raw = prefs.getString(KEY_CONTACTS_JSON, null)
            val contacts = if (raw.isNullOrBlank()) {
                PlayBookSampleContacts.initialContacts().sortedBy { it.fullName.lowercase() }
            } else {
                parseContacts(raw).sortedBy { it.fullName.lowercase() }
            }
            val counter = prefs.getInt(KEY_ID_COUNTER, 200).coerceAtLeast(200)
            PersistedContactsState(contacts = contacts, idCounter = counter)
        }.getOrElse {
            PersistedContactsState(
                contacts = PlayBookSampleContacts.initialContacts().sortedBy { it.fullName.lowercase() },
                idCounter = 200
            )
        }
    }

    fun save(context: Context, contacts: List<ContactItem>, idCounter: Int) {
        runCatching {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit()
                .putString(KEY_CONTACTS_JSON, serializeContacts(contacts))
                .putInt(KEY_ID_COUNTER, idCounter)
                .apply()
        }
    }

    private fun serializeContacts(contacts: List<ContactItem>): String {
        val arr = JSONArray()
        contacts.forEach { c ->
            val obj = JSONObject().apply {
                put("id", c.id)
                put("fullName", c.fullName)
                put("jobTitle", c.jobTitle)
                put("company", c.company)
                put("department", c.department)
                put("mobilePhone", c.mobilePhone)
                put("workPhone", c.workPhone)
                put("email", c.email)
                put("bbmPin", c.bbmPin)
                put("officeAddress", c.officeAddress)
                put("notes", c.notes)
                put("category", c.category.name)
                put("isFavorite", c.isFavorite)
                put("avatarColor", c.avatarColor.toArgb())

                val commArr = JSONArray()
                c.recentCommunications.forEach { entry ->
                    commArr.put(
                        JSONObject().apply {
                            put("id", entry.id)
                            put("channel", entry.channel.name)
                            put("direction", entry.direction)
                            put("summary", entry.summary)
                            put("timestamp", entry.timestamp)
                        }
                    )
                }
                put("recentCommunications", commArr)
            }
            arr.put(obj)
        }
        return arr.toString()
    }

    private fun parseContacts(raw: String): List<ContactItem> {
        val arr = JSONArray(raw)
        val result = ArrayList<ContactItem>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val catName = obj.optString("category", ContactCategory.WORK.name)
            val category = runCatching { ContactCategory.valueOf(catName) }
                .getOrDefault(ContactCategory.WORK)
            val fullName = obj.optString("fullName", "Unnamed Contact")
            val colorInt = obj.optInt("avatarColor", avatarColorForName(fullName).toArgb())

            val comms = mutableListOf<CommLogEntry>()
            val commArr = obj.optJSONArray("recentCommunications")
            if (commArr != null) {
                for (j in 0 until commArr.length()) {
                    val co = commArr.optJSONObject(j) ?: continue
                    val chName = co.optString("channel", CommChannel.MESSAGE.name)
                    val channel = runCatching { CommChannel.valueOf(chName) }
                        .getOrDefault(CommChannel.MESSAGE)
                    comms.add(
                        CommLogEntry(
                            id = co.optString("id", "log-$i-$j"),
                            channel = channel,
                            direction = co.optString("direction", "Outgoing"),
                            summary = co.optString("summary", ""),
                            timestamp = co.optString("timestamp", "")
                        )
                    )
                }
            }

            result.add(
                ContactItem(
                    id = obj.optString("id", "c-$i"),
                    fullName = fullName,
                    jobTitle = obj.optString("jobTitle", "Associate"),
                    company = obj.optString("company", "Independent"),
                    department = obj.optString("department", "General"),
                    mobilePhone = obj.optString("mobilePhone", "—"),
                    workPhone = obj.optString("workPhone", "—"),
                    email = obj.optString("email", "—"),
                    bbmPin = obj.optString("bbmPin", "—"),
                    officeAddress = obj.optString("officeAddress", "—"),
                    notes = obj.optString("notes", ""),
                    category = category,
                    isFavorite = obj.optBoolean("isFavorite", false),
                    avatarColor = Color(colorInt),
                    recentCommunications = comms
                )
            )
        }
        return result
    }
}

internal fun buildVCardText(contact: ContactItem): String {
    val lines = mutableListOf(
        "BEGIN:VCARD",
        "VERSION:3.0",
        "FN:${contact.fullName}"
    )
    if (contact.company.isNotBlank() && contact.company != "—") {
        val org = if (contact.department.isNotBlank() && contact.department != "—") {
            "${contact.company};${contact.department}"
        } else {
            contact.company
        }
        lines.add("ORG:$org")
    }
    if (contact.jobTitle.isNotBlank() && contact.jobTitle != "—") {
        lines.add("TITLE:${contact.jobTitle}")
    }
    if (contact.mobilePhone.isNotBlank() && contact.mobilePhone != "—") {
        lines.add("TEL;TYPE=CELL:${contact.mobilePhone}")
    }
    if (contact.workPhone.isNotBlank() && contact.workPhone != "—") {
        lines.add("TEL;TYPE=WORK:${contact.workPhone}")
    }
    if (contact.email.isNotBlank() && contact.email != "—") {
        lines.add("EMAIL;TYPE=INTERNET:${contact.email}")
    }
    if (contact.officeAddress.isNotBlank() && contact.officeAddress != "—") {
        lines.add("ADR;TYPE=WORK:;;${contact.officeAddress};;;;")
    }
    val noteParts = mutableListOf<String>()
    if (contact.bbmPin.isNotBlank() && contact.bbmPin != "—") {
        noteParts.add("BBM PIN: ${contact.bbmPin}")
    }
    if (contact.notes.isNotBlank()) {
        noteParts.add(contact.notes)
    }
    if (noteParts.isNotEmpty()) {
        lines.add("NOTE:${noteParts.joinToString(" | ")}")
    }
    lines.add("END:VCARD")
    return lines.joinToString("\n")
}
