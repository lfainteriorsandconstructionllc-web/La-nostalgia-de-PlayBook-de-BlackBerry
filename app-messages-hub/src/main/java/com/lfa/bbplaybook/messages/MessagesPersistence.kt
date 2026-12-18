package com.lfa.bbplaybook.messages

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import org.json.JSONArray
import org.json.JSONObject

internal data class PersistedMessagesState(
    val messages: List<MessageItem>,
    val drafts: List<ComposeDraft>,
    val messageCounter: Int
)

internal object MessagesPersistence {
    private const val PREFS_NAME = "pb_messages_prefs"
    private const val KEY_MESSAGES_JSON = "messages_json"
    private const val KEY_DRAFTS_JSON = "drafts_json"
    private const val KEY_COUNTER = "message_counter"

    fun load(context: Context): PersistedMessagesState {
        return runCatching {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val messagesJson = prefs.getString(KEY_MESSAGES_JSON, null)
            val messages = if (messagesJson.isNullOrBlank()) {
                PlayBookSampleMessages.initialMessages()
            } else {
                parseMessages(messagesJson)
            }
            val draftsJson = prefs.getString(KEY_DRAFTS_JSON, null)
            val drafts = if (draftsJson.isNullOrBlank()) {
                emptyList()
            } else {
                parseDrafts(draftsJson)
            }
            val counter = prefs.getInt(KEY_COUNTER, 100).coerceAtLeast(100)
            PersistedMessagesState(
                messages = messages,
                drafts = drafts,
                messageCounter = counter
            )
        }.getOrElse {
            PersistedMessagesState(
                messages = PlayBookSampleMessages.initialMessages(),
                drafts = emptyList(),
                messageCounter = 100
            )
        }
    }

    fun save(
        context: Context,
        messages: List<MessageItem>,
        drafts: List<ComposeDraft>,
        messageCounter: Int
    ) {
        runCatching {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit()
                .putString(KEY_MESSAGES_JSON, serializeMessages(messages))
                .putString(KEY_DRAFTS_JSON, serializeDrafts(drafts))
                .putInt(KEY_COUNTER, messageCounter)
                .apply()
        }
    }

    private fun serializeMessages(messages: List<MessageItem>): String {
        val arr = JSONArray()
        messages.forEach { msg ->
            val obj = JSONObject().apply {
                put("id", msg.id)
                put("senderName", msg.senderName)
                put("senderAddress", msg.senderAddress)
                put("recipients", msg.recipients)
                put("subject", msg.subject)
                put("snippet", msg.snippet)
                put("body", msg.body)
                put("timestamp", msg.timestamp)
                put("account", msg.account.name)
                put("isUnread", msg.isUnread)
                put("isStarred", msg.isStarred)
                put("isArchived", msg.isArchived)
                put("isSentByMe", msg.isSentByMe)
                put("avatarColor", msg.avatarColor.toArgb())

                val attArr = JSONArray()
                msg.attachments.forEach { att ->
                    attArr.put(
                        JSONObject().apply {
                            put("fileName", att.fileName)
                            put("sizeLabel", att.sizeLabel)
                        }
                    )
                }
                put("attachments", attArr)

                val threadArr = JSONArray()
                msg.threadHistory.forEach { entry ->
                    threadArr.put(
                        JSONObject().apply {
                            put("id", entry.id)
                            put("senderName", entry.senderName)
                            put("senderAddress", entry.senderAddress)
                            put("timestamp", entry.timestamp)
                            put("body", entry.body)
                            put("isFromMe", entry.isFromMe)
                        }
                    )
                }
                put("threadHistory", threadArr)
            }
            arr.put(obj)
        }
        return arr.toString()
    }

    private fun parseMessages(raw: String): List<MessageItem> {
        val arr = JSONArray(raw)
        val result = ArrayList<MessageItem>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val accountName = obj.optString("account", MessageAccount.WORK_MAIL.name)
            val account = runCatching { MessageAccount.valueOf(accountName) }
                .getOrDefault(MessageAccount.WORK_MAIL)

            val attachments = mutableListOf<AttachmentChip>()
            val attArr = obj.optJSONArray("attachments")
            if (attArr != null) {
                for (a in 0 until attArr.length()) {
                    val ao = attArr.optJSONObject(a) ?: continue
                    attachments.add(
                        AttachmentChip(
                            fileName = ao.optString("fileName", "Attachment"),
                            sizeLabel = ao.optString("sizeLabel", "—")
                        )
                    )
                }
            }

            val history = mutableListOf<ThreadEntry>()
            val threadArr = obj.optJSONArray("threadHistory")
            if (threadArr != null) {
                for (t in 0 until threadArr.length()) {
                    val to = threadArr.optJSONObject(t) ?: continue
                    history.add(
                        ThreadEntry(
                            id = to.optString("id", "t-$i-$t"),
                            senderName = to.optString("senderName", ""),
                            senderAddress = to.optString("senderAddress", ""),
                            timestamp = to.optString("timestamp", ""),
                            body = to.optString("body", ""),
                            isFromMe = to.optBoolean("isFromMe", false)
                        )
                    )
                }
            }

            val colorInt = obj.optInt("avatarColor", Color(0xFF2D5F8A).toArgb())
            result.add(
                MessageItem(
                    id = obj.optString("id", "msg-$i"),
                    senderName = obj.optString("senderName", ""),
                    senderAddress = obj.optString("senderAddress", ""),
                    recipients = obj.optString("recipients", ""),
                    subject = obj.optString("subject", "(No Subject)"),
                    snippet = obj.optString("snippet", ""),
                    body = obj.optString("body", ""),
                    timestamp = obj.optString("timestamp", ""),
                    account = account,
                    isUnread = obj.optBoolean("isUnread", false),
                    isStarred = obj.optBoolean("isStarred", false),
                    isArchived = obj.optBoolean("isArchived", false),
                    isSentByMe = obj.optBoolean("isSentByMe", false),
                    avatarColor = Color(colorInt),
                    attachments = attachments,
                    threadHistory = history
                )
            )
        }
        return result
    }

    private fun serializeDrafts(drafts: List<ComposeDraft>): String {
        val arr = JSONArray()
        drafts.forEach { d ->
            arr.put(
                JSONObject().apply {
                    put("id", d.id)
                    put("isForward", d.isForward)
                    put("to", d.to)
                    put("subject", d.subject)
                    put("body", d.body)
                    put("account", d.account.name)
                }
            )
        }
        return arr.toString()
    }

    private fun parseDrafts(raw: String): List<ComposeDraft> {
        val arr = JSONArray(raw)
        val result = ArrayList<ComposeDraft>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val accountName = obj.optString("account", MessageAccount.WORK_MAIL.name)
            val account = runCatching { MessageAccount.valueOf(accountName) }
                .getOrDefault(MessageAccount.WORK_MAIL)
            result.add(
                ComposeDraft(
                    id = obj.optString("id", "draft-$i"),
                    isForward = obj.optBoolean("isForward", false),
                    to = obj.optString("to", ""),
                    subject = obj.optString("subject", ""),
                    body = obj.optString("body", ""),
                    account = account
                )
            )
        }
        return result
    }
}
