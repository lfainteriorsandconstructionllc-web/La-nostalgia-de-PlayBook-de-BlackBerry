package com.lfa.bbplaybook.messages

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Forward
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Drafts
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.MarkEmailUnread
import androidx.compose.material.icons.filled.Minimize
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tab
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.lfa.bbplaybook.designsystem.PlayBookBevelButton
import com.lfa.bbplaybook.designsystem.PlayBookBevelKey
import com.lfa.bbplaybook.designsystem.PlayBookColors
import com.lfa.bbplaybook.designsystem.PlayBookDefaultLauncherHelper
import com.lfa.bbplaybook.designsystem.PlayBookDivider
import com.lfa.bbplaybook.designsystem.PlayBookInstalledAppsStore
import com.lfa.bbplaybook.designsystem.PlayBookKeyStyle
import com.lfa.bbplaybook.designsystem.PlayBookLightSplitPane
import com.lfa.bbplaybook.designsystem.PlayBookLightTextField
import com.lfa.bbplaybook.designsystem.PlayBookSilverHeader
import com.lfa.bbplaybook.designsystem.PlayBookTypography
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class ComposeState(
    val id: String = "draft-1",
    val isForward: Boolean = false,
    val to: String = "",
    val subject: String = "",
    val body: String = "",
    val account: MessageAccount = MessageAccount.WORK_MAIL,
    val validationError: String? = null
) {
    fun toDraft(): ComposeDraft = ComposeDraft(
        id = id,
        isForward = isForward,
        to = to,
        subject = subject,
        body = body,
        account = account
    )

    fun hasContent(): Boolean = to.isNotBlank() || subject.isNotBlank() || body.isNotBlank()
}

private fun ComposeDraft.toComposeState(): ComposeState = ComposeState(
    id = id,
    isForward = isForward,
    to = to,
    subject = subject,
    body = body,
    account = account
)

@Composable
fun PlayBookMessagesHubScreen(onMinimize: () -> Unit) {
    val context = LocalContext.current
    val initialState = remember(context) { MessagesPersistence.load(context) }

    var messages by remember { mutableStateOf(initialState.messages) }
    var minimizedDrafts by remember { mutableStateOf(initialState.drafts) }
    var activeFilter by remember { mutableStateOf(AccountFilter.ALL) }
    var showArchived by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedMessageId by remember { mutableStateOf<String?>(initialState.messages.firstOrNull()?.id) }
    var composeState by remember { mutableStateOf<ComposeState?>(null) }
    var quickReplyText by remember { mutableStateOf("") }
    var statusBanner by remember { mutableStateOf<String?>(null) }
    var lastRemovedMessage by remember { mutableStateOf<MessageItem?>(null) }
    var messageCounter by remember { mutableIntStateOf(initialState.messageCounter) }

    val quickReplyFocusRequester = remember { FocusRequester() }
    val readingListState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current

    var activeEcosystem by remember { mutableStateOf(PlayBookHubEcosystem.BLACKBERRY) }
    var isDefaultHome by remember {
        mutableStateOf(PlayBookDefaultLauncherHelper.isDefaultHomeLauncher(context))
    }
    var currentHomeLabel by remember {
        mutableStateOf(PlayBookDefaultLauncherHelper.currentHomeLauncherLabel(context))
    }
    val deviceApps by PlayBookInstalledAppsStore.apps.collectAsState()
    var isLoadingApps by remember { mutableStateOf(deviceApps.isEmpty()) }

    val googleApps = remember(deviceApps) { deviceApps.filter { it.isGoogle } }
    val tabletApps = remember(deviceApps) { deviceApps.filter { !it.isGoogle } }

    fun refreshDefaultLauncherStatus() {
        isDefaultHome = PlayBookDefaultLauncherHelper.isDefaultHomeLauncher(context)
        currentHomeLabel = PlayBookDefaultLauncherHelper.currentHomeLauncherLabel(context)
    }

    val roleHomeLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        refreshDefaultLauncherStatus()
    }

    fun requestDefaultHomeLauncher() {
        val roleIntent = PlayBookDefaultLauncherHelper.createRoleHomeRequestIntent(context)
        if (roleIntent != null) {
            val launched = runCatching {
                roleHomeLauncher.launch(roleIntent)
                true
            }.getOrDefault(false)
            if (!launched) {
                PlayBookDefaultLauncherHelper.openHomeSettings(context)
            }
        } else {
            PlayBookDefaultLauncherHelper.openHomeSettings(context)
        }
        refreshDefaultLauncherStatus()
    }

    LaunchedEffect(Unit) {
        isLoadingApps = deviceApps.isEmpty()
        PlayBookInstalledAppsStore.loadIfNeeded(context)
        isLoadingApps = false
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshDefaultLauncherStatus()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(messages, minimizedDrafts, messageCounter) {
        MessagesPersistence.save(
            context = context,
            messages = messages,
            drafts = minimizedDrafts,
            messageCounter = messageCounter
        )
    }

    fun stashDraftToTab(draftState: ComposeState) {
        val draft = draftState.toDraft()
        minimizedDrafts = listOf(draft) + minimizedDrafts.filterNot { it.id == draft.id }
    }

    fun startNewCompose(
        account: MessageAccount,
        isForward: Boolean = false,
        to: String = "",
        subject: String = "",
        body: String = ""
    ) {
        composeState?.let { existing ->
            if (existing.hasContent()) {
                stashDraftToTab(existing)
            }
        }
        messageCounter += 1
        composeState = ComposeState(
            id = "draft-$messageCounter",
            isForward = isForward,
            to = to,
            subject = subject,
            body = body,
            account = account
        )
    }

    fun resumeDraftTab(draft: ComposeDraft) {
        composeState?.let { current ->
            if (current.id != draft.id && current.hasContent()) {
                stashDraftToTab(current)
            }
        }
        minimizedDrafts = minimizedDrafts.filterNot { it.id == draft.id }
        composeState = draft.toComposeState()
    }

    fun launchExternalMailApp(draft: ComposeState) {
        val cleanTo = draft.to.trim()
        val cleanSubject = draft.subject.trim()
        val cleanBody = draft.body.trim()
        val mailtoUri = buildString {
            append("mailto:")
            append(Uri.encode(cleanTo))
            val params = mutableListOf<String>()
            if (cleanSubject.isNotEmpty()) params.add("subject=${Uri.encode(cleanSubject)}")
            if (cleanBody.isNotEmpty()) params.add("body=${Uri.encode(cleanBody)}")
            if (params.isNotEmpty()) {
                append("?")
                append(params.joinToString("&"))
            }
        }
        val launched = runCatching {
            val intent = Intent(Intent.ACTION_SENDTO).apply {
                data = Uri.parse(mailtoUri)
                if (cleanTo.isNotEmpty()) {
                    putExtra(Intent.EXTRA_EMAIL, arrayOf(cleanTo))
                }
                if (cleanSubject.isNotEmpty()) {
                    putExtra(Intent.EXTRA_SUBJECT, cleanSubject)
                }
                if (cleanBody.isNotEmpty()) {
                    putExtra(Intent.EXTRA_TEXT, cleanBody)
                }
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)

        statusBanner = if (launched) {
            "Opened Android Mail app for ${cleanTo.ifEmpty { "new email" }}"
        } else {
            "No external mail client available on this device"
        }
    }

    LaunchedEffect(statusBanner) {
        if (statusBanner != null) {
            delay(4000L)
            statusBanner = null
            lastRemovedMessage = null
        }
    }

    val unreadTotal = remember(messages) {
        messages.count { !it.isArchived && it.isUnread }
    }

    val archivedCount = remember(messages) {
        messages.count { it.isArchived }
    }

    val filteredMessages = remember(messages, activeFilter, searchQuery, showArchived) {
        val query = searchQuery.trim().lowercase()
        messages.filter { msg ->
            val archiveMatch = if (showArchived) msg.isArchived else !msg.isArchived
            val accountMatch = when (activeFilter) {
                AccountFilter.ALL -> true
                AccountFilter.WORK_MAIL -> msg.account == MessageAccount.WORK_MAIL
                AccountFilter.PERSONAL -> msg.account == MessageAccount.PERSONAL
                AccountFilter.SOCIAL_BBM -> msg.account == MessageAccount.SOCIAL_BBM
            }
            val searchMatch = query.isEmpty() ||
                msg.senderName.lowercase().contains(query) ||
                msg.subject.lowercase().contains(query) ||
                msg.snippet.lowercase().contains(query) ||
                msg.body.lowercase().contains(query) ||
                msg.account.label.lowercase().contains(query)
            archiveMatch && accountMatch && searchMatch
        }
    }

    val selectedMessage = remember(messages, selectedMessageId) {
        messages.find { it.id == selectedMessageId }
    }

    LaunchedEffect(filteredMessages, selectedMessageId, composeState) {
        if (composeState == null && selectedMessageId != null && filteredMessages.none { it.id == selectedMessageId }) {
            selectedMessageId = filteredMessages.firstOrNull()?.id
        } else if (composeState == null && selectedMessageId == null && filteredMessages.isNotEmpty()) {
            selectedMessageId = filteredMessages.first().id
        }
    }

    fun nowTimeLabel(): String = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date())

    Column(modifier = Modifier.fillMaxSize()) {
        PlayBookEcosystemTopBar(
            selected = activeEcosystem,
            unreadCount = unreadTotal,
            isDefaultHome = isDefaultHome,
            onSelect = { activeEcosystem = it },
            onRequestDefaultHome = { requestDefaultHomeLauncher() }
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when (activeEcosystem) {
                PlayBookHubEcosystem.BLACKBERRY -> {
                    PlayBookLightSplitPane(
        leftWeight = 0.36f,
        leftContent = {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(PlayBookColors.SidebarSilver)
            ) {
                // Brushed Silver Header: Messages + Unread Badge + Compose Bevel Button
                PlayBookSilverHeader(
                    title = if (showArchived) "Archived" else "Messages",
                    actions = {
                        PlayBookUnreadCounterBadge(unreadCount = unreadTotal)
                        PlayBookBevelButton(
                            text = "+ Compose",
                            accent = false,
                            onClick = {
                                startNewCompose(
                                    account = when (activeFilter) {
                                        AccountFilter.WORK_MAIL -> MessageAccount.WORK_MAIL
                                        AccountFilter.PERSONAL -> MessageAccount.PERSONAL
                                        AccountFilter.SOCIAL_BBM -> MessageAccount.SOCIAL_BBM
                                        AccountFilter.ALL -> MessageAccount.WORK_MAIL
                                    }
                                )
                            },
                            modifier = Modifier.width(92.dp)
                        )
                    }
                )

                // Light Metallic Account Filter Strip: All | Work Mail | Personal | Social/BBM
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(PlayBookColors.ChromeToolbarBottom)
                ) {
                    AccountFilter.entries.forEachIndexed { index, filter ->
                        val count = when (filter) {
                            AccountFilter.ALL -> unreadTotal
                            AccountFilter.WORK_MAIL -> messages.count { !it.isArchived && it.isUnread && it.account == MessageAccount.WORK_MAIL }
                            AccountFilter.PERSONAL -> messages.count { !it.isArchived && it.isUnread && it.account == MessageAccount.PERSONAL }
                            AccountFilter.SOCIAL_BBM -> messages.count { !it.isArchived && it.isUnread && it.account == MessageAccount.SOCIAL_BBM }
                        }
                        PlayBookSegmentedTab(
                            label = filter.label,
                            badgeCount = count,
                            selected = activeFilter == filter,
                            onClick = { activeFilter = filter },
                            modifier = Modifier.weight(1f)
                        )
                        if (index < AccountFilter.entries.lastIndex) {
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(34.dp)
                                    .background(PlayBookColors.LightBorder)
                            )
                        }
                    }
                }

                // Light Search Bar Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(PlayBookColors.SidebarSilver)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = "Search",
                        tint = PlayBookColors.InkSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    PlayBookLightTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = "Search sender, subject, or message...",
                        modifier = Modifier.weight(1f)
                    )
                    if (searchQuery.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(PlayBookColors.PaperWhite)
                                .border(1.dp, PlayBookColors.LightBorder, RoundedCornerShape(4.dp))
                                .clickable { searchQuery = "" },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Clear search",
                                tint = PlayBookColors.InkSecondary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
                PlayBookDivider(color = PlayBookColors.LightBorder)

                // Message List
                if (filteredMessages.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = if (showArchived) "No Archived Messages" else "No Matching Messages",
                                style = PlayBookTypography.PanelTitle,
                                color = PlayBookColors.InkPrimary,
                                fontSize = 15.sp
                            )
                            Text(
                                text = "Try clearing your search or switching accounts.",
                                style = PlayBookTypography.Caption,
                                color = PlayBookColors.InkSecondary
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(filteredMessages, key = { it.id }) { msg ->
                            MessageListRow(
                                message = msg,
                                isSelected = composeState == null && msg.id == selectedMessageId,
                                onClick = {
                                    composeState?.let { current ->
                                        if (current.hasContent()) {
                                            stashDraftToTab(current)
                                            statusBanner = "Draft minimized to tab strip"
                                        }
                                    }
                                    composeState = null
                                    selectedMessageId = msg.id
                                    quickReplyText = ""
                                    if (msg.isUnread) {
                                        messages = messages.map {
                                            if (it.id == msg.id) it.copy(isUnread = false) else it
                                        }
                                    }
                                },
                                onToggleStar = {
                                    messages = messages.map {
                                        if (it.id == msg.id) it.copy(isStarred = !it.isStarred) else it
                                    }
                                }
                            )
                        }
                    }
                }

                // Bottom Brushed Silver Folder Footer Bar (Inbox / Archived toggle)
                PlayBookDivider(color = PlayBookColors.LightBorder)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(36.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(PlayBookColors.ChromeToolbarTop, PlayBookColors.ChromeToolbarBottom)
                            )
                        )
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${filteredMessages.size} items · ${activeFilter.label}",
                        color = PlayBookColors.InkSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(
                                if (showArchived) PlayBookColors.PlayBookRoyalBlue else PlayBookColors.PaperWhite
                            )
                            .border(
                                1.dp,
                                if (showArchived) Color(0xFF145E9B) else PlayBookColors.LightBorder,
                                RoundedCornerShape(4.dp)
                            )
                            .clickable { showArchived = !showArchived }
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Archive,
                            contentDescription = "Archive Folder",
                            tint = if (showArchived) Color.White else PlayBookColors.InkPrimary,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = if (showArchived) "Back to Inbox" else "Archive ($archivedCount)",
                            color = if (showArchived) Color.White else PlayBookColors.InkPrimary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
            }
        },
        rightContent = {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(PlayBookColors.PaperWhite)
            ) {
                if (minimizedDrafts.isNotEmpty()) {
                    PlayBookDraftTabsStrip(
                        drafts = minimizedDrafts,
                        activeComposeId = composeState?.id,
                        onResumeDraft = { draft -> resumeDraftTab(draft) },
                        onDiscardDraft = { draftId ->
                            minimizedDrafts = minimizedDrafts.filterNot { it.id == draftId }
                            statusBanner = "Draft tab closed"
                        }
                    )
                    PlayBookDivider(color = PlayBookColors.LightBorder)
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    val activeCompose = composeState
                    if (activeCompose != null) {
                        PlayBookComposePane(
                            state = activeCompose,
                            statusBanner = statusBanner,
                            onUpdate = { composeState = it },
                            onDiscard = {
                                minimizedDrafts = minimizedDrafts.filterNot { it.id == activeCompose.id }
                                composeState = null
                                statusBanner = "Draft discarded"
                            },
                            onMinimizeToTab = {
                                stashDraftToTab(activeCompose)
                                composeState = null
                                statusBanner = "Draft minimized to tab — tap tab above anytime to resume"
                            },
                            onSendViaMailApp = {
                                launchExternalMailApp(activeCompose)
                            },
                            onMinimize = onMinimize,
                            onSend = {
                                val cleanTo = activeCompose.to.trim()
                                if (cleanTo.isEmpty()) {
                                    composeState = activeCompose.copy(validationError = "Please enter at least one recipient.")
                                } else {
                                    val cleanSubject = activeCompose.subject.trim().ifEmpty { "(No Subject)" }
                                    val cleanBody = activeCompose.body.trim().ifEmpty { "Sent from BlackBerry PlayBook." }
                                    messageCounter += 1
                                    val newId = "msg-sent-$messageCounter"
                                    val sentItem = MessageItem(
                                        id = newId,
                                        senderName = "Alex Mercer (Sent)",
                                        senderAddress = activeCompose.account.senderIdentity,
                                        recipients = cleanTo,
                                        subject = cleanSubject,
                                        snippet = "To $cleanTo: ${cleanBody.replace("\n", " ").take(90)}",
                                        body = cleanBody,
                                        timestamp = nowTimeLabel(),
                                        account = activeCompose.account,
                                        isUnread = false,
                                        isStarred = false,
                                        isSentByMe = true,
                                        avatarColor = activeCompose.account.accentColor
                                    )
                                    messages = listOf(sentItem) + messages
                                    minimizedDrafts = minimizedDrafts.filterNot { it.id == activeCompose.id }
                                    showArchived = false
                                    if (activeFilter != AccountFilter.ALL &&
                                        activeFilter.label != activeCompose.account.label
                                    ) {
                                        activeFilter = AccountFilter.ALL
                                    }
                                    selectedMessageId = newId
                                    composeState = null
                                    statusBanner = "Sent to $cleanTo via ${activeCompose.account.label}"
                                }
                            }
                        )
                    } else if (selectedMessage != null) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(PlayBookColors.PaperWhite)
                ) {
                    // Light Silver Metallic Reading Header + Metadata + Beveled Action Toolbar
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        PlayBookColors.ChromeToolbarTop,
                                        Color(0xFFE2E8F0),
                                        PlayBookColors.ChromeToolbarBottom
                                    )
                                )
                            )
                            .padding(horizontal = 18.dp, vertical = 12.dp)
                    ) {
                        // Top Subject Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = selectedMessage.subject,
                                style = PlayBookTypography.PanelTitle,
                                color = PlayBookColors.InkPrimary,
                                fontSize = 18.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            PlayBookAccountTag(
                                label = if (selectedMessage.isSentByMe) "SENT · ${selectedMessage.account.shortBadge}" else selectedMessage.account.shortBadge,
                                accentColor = selectedMessage.account.accentColor
                            )
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(
                                        if (selectedMessage.isStarred) Color(0xFFFFF4E3) else PlayBookColors.PaperWhite
                                    )
                                    .border(
                                        1.dp,
                                        if (selectedMessage.isStarred) PlayBookColors.PlayBookOrange else PlayBookColors.LightBorder,
                                        RoundedCornerShape(5.dp)
                                    )
                                    .clickable {
                                        messages = messages.map {
                                            if (it.id == selectedMessage.id) it.copy(isStarred = !it.isStarred) else it
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (selectedMessage.isStarred) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                    contentDescription = "Toggle Flag",
                                    tint = if (selectedMessage.isStarred) PlayBookColors.PlayBookOrange else PlayBookColors.InkSecondary,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(PlayBookColors.PaperWhite)
                                    .border(1.dp, PlayBookColors.LightBorder, RoundedCornerShape(5.dp))
                                    .clickable(onClick = onMinimize),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Minimize,
                                    contentDescription = "Minimize to PlayBook Frame",
                                    tint = PlayBookColors.InkPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Sender Monogram + From / To / Time Metadata
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            PlayBookMonogramAvatar(
                                initials = initialsFor(selectedMessage.senderName),
                                baseColor = selectedMessage.avatarColor,
                                size = 44.dp
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = selectedMessage.senderName,
                                        color = PlayBookColors.InkPrimary,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "<${selectedMessage.senderAddress}>",
                                        color = PlayBookColors.InkSecondary,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                }
                                Text(
                                    text = "To: ${selectedMessage.recipients}",
                                    color = PlayBookColors.InkSecondary,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = selectedMessage.timestamp,
                                    color = PlayBookColors.PlayBookRoyalBlue,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = selectedMessage.account.label,
                                    color = PlayBookColors.InkSecondary,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Colorful Beveled Action Toolbar: Reply (Blue) | Forward/Archive/Unread (Silver) | Delete (Red)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PlayBookToolbarBevelButton(
                                icon = Icons.AutoMirrored.Filled.Reply,
                                label = "Reply",
                                accent = true,
                                onClick = {
                                    if (quickReplyText.isBlank()) {
                                        quickReplyText = "Hi ${selectedMessage.senderName.substringBefore(" ")}, "
                                    }
                                    runCatching { quickReplyFocusRequester.requestFocus() }
                                    coroutineScope.launch {
                                        val lastIdx = (selectedMessage.threadHistory.size + 2).coerceAtLeast(0)
                                        readingListState.animateScrollToItem(lastIdx)
                                    }
                                }
                            )
                            PlayBookToolbarBevelButton(
                                icon = Icons.AutoMirrored.Filled.Forward,
                                label = "Forward",
                                onClick = {
                                    startNewCompose(
                                        account = selectedMessage.account,
                                        isForward = true,
                                        to = "",
                                        subject = if (selectedMessage.subject.startsWith("Fwd:")) {
                                            selectedMessage.subject
                                        } else {
                                            "Fwd: ${selectedMessage.subject}"
                                        },
                                        body = "\n\n---------- Forwarded Message ----------\nFrom: ${selectedMessage.senderName} <${selectedMessage.senderAddress}>\nTime: ${selectedMessage.timestamp}\nSubject: ${selectedMessage.subject}\n\n${selectedMessage.body}"
                                    )
                                }
                            )
                            PlayBookToolbarBevelButton(
                                icon = if (selectedMessage.isArchived) Icons.Filled.Unarchive else Icons.Filled.Archive,
                                label = if (selectedMessage.isArchived) "Move to Inbox" else "Archive",
                                onClick = {
                                    val wasArchived = selectedMessage.isArchived
                                    lastRemovedMessage = selectedMessage
                                    messages = messages.map {
                                        if (it.id == selectedMessage.id) it.copy(isArchived = !wasArchived) else it
                                    }
                                    statusBanner = if (wasArchived) "Restored to Unified Inbox" else "Archived \"${selectedMessage.subject}\""
                                }
                            )
                            PlayBookToolbarBevelButton(
                                icon = Icons.Filled.Delete,
                                label = "Delete",
                                destructive = true,
                                onClick = {
                                    lastRemovedMessage = selectedMessage
                                    messages = messages.filterNot { it.id == selectedMessage.id }
                                    statusBanner = "Deleted \"${selectedMessage.subject}\""
                                }
                            )
                            PlayBookToolbarBevelButton(
                                icon = if (selectedMessage.isUnread) Icons.Filled.MarkEmailRead else Icons.Filled.MarkEmailUnread,
                                label = if (selectedMessage.isUnread) "Mark Read" else "Mark Unread",
                                onClick = {
                                    val nextUnread = !selectedMessage.isUnread
                                    messages = messages.map {
                                        if (it.id == selectedMessage.id) it.copy(isUnread = nextUnread) else it
                                    }
                                    statusBanner = if (nextUnread) "Marked as unread" else "Marked as read"
                                }
                            )
                        }
                    }

                    PlayBookDivider(color = PlayBookColors.LightBorder)

                    // Optional transient status toast bar with Undo
                    if (statusBanner != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFFE8F3FC))
                                .padding(horizontal = 18.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = statusBanner.orEmpty(),
                                color = PlayBookColors.PlayBookRoyalBlue,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (lastRemovedMessage != null) {
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = "UNDO",
                                    color = PlayBookColors.PlayBookOrange,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp,
                                    modifier = Modifier.clickable {
                                        val restore = lastRemovedMessage
                                        if (restore != null) {
                                            messages = if (messages.any { it.id == restore.id }) {
                                                messages.map { if (it.id == restore.id) restore else it }
                                            } else {
                                                listOf(restore) + messages
                                            }
                                            selectedMessageId = restore.id
                                            statusBanner = null
                                            lastRemovedMessage = null
                                        }
                                    }
                                )
                            }
                        }
                        PlayBookDivider(color = PlayBookColors.PlayBookRoyalBlue.copy(alpha = 0.35f))
                    }

                    // Crisp PaperWhite Reading Body + Attachments + Quoted Thread History
                    LazyColumn(
                        state = readingListState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .background(PlayBookColors.PaperWhite),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        if (selectedMessage.attachments.isNotEmpty()) {
                            item(key = "attachments") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    selectedMessage.attachments.forEach { attachment ->
                                        PlayBookAttachmentBadge(
                                            attachment = attachment,
                                            onClick = {
                                                statusBanner = "Opened ${attachment.fileName} (${attachment.sizeLabel})"
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        // Primary message body card on crisp white paper
                        item(key = "primary-body") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(PlayBookColors.PaperWhite)
                                    .border(1.dp, PlayBookColors.LightBorder, RoundedCornerShape(6.dp))
                                    .padding(18.dp)
                            ) {
                                Text(
                                    text = selectedMessage.body,
                                    style = PlayBookTypography.Body,
                                    lineHeight = 22.sp,
                                    color = PlayBookColors.InkPrimary
                                )
                            }
                        }

                        if (selectedMessage.threadHistory.isNotEmpty()) {
                            item(key = "thread-header") {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = "THREAD HISTORY (${selectedMessage.threadHistory.size})",
                                        style = PlayBookTypography.SectionCap,
                                        color = PlayBookColors.PlayBookRoyalBlue
                                    )
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(1.dp)
                                            .background(PlayBookColors.LightBorder)
                                    )
                                }
                            }

                            items(selectedMessage.threadHistory, key = { it.id }) { entry ->
                                ThreadHistoryCard(entry = entry)
                            }
                        }
                    }

                    // Light Quick Reply Composer anchored at bottom
                    PlayBookDivider(color = PlayBookColors.LightBorder)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    listOf(PlayBookColors.ChromeToolbarTop, PlayBookColors.ChromeToolbarBottom)
                                )
                            )
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "QUICK REPLY TO ${selectedMessage.senderName.uppercase()}",
                                style = PlayBookTypography.SectionCap,
                                color = PlayBookColors.PlayBookRoyalBlue,
                                fontSize = 10.sp
                            )
                            Text(
                                text = "via ${selectedMessage.account.label}",
                                color = PlayBookColors.InkSecondary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            PlayBookLightTextField(
                                value = quickReplyText,
                                onValueChange = { quickReplyText = it },
                                placeholder = "Write a quick reply to ${selectedMessage.senderName}...",
                                singleLine = false,
                                modifier = Modifier
                                    .weight(1f)
                                    .focusRequester(quickReplyFocusRequester)
                            )
                            PlayBookBevelButton(
                                text = "Send",
                                accent = false,
                                onClick = {
                                    val replyBody = quickReplyText.trim()
                                    if (replyBody.isNotEmpty()) {
                                        messageCounter += 1
                                        val timeNow = nowTimeLabel()
                                        val newEntry = ThreadEntry(
                                            id = "reply-$messageCounter",
                                            senderName = "Alex Mercer (You)",
                                            senderAddress = selectedMessage.account.senderIdentity,
                                            timestamp = "Just now · $timeNow",
                                            body = replyBody,
                                            isFromMe = true
                                        )
                                        messages = messages.map { msg ->
                                            if (msg.id == selectedMessage.id) {
                                                msg.copy(
                                                    timestamp = "Just now",
                                                    snippet = "You: ${replyBody.replace("\n", " ").take(85)}",
                                                    isUnread = false,
                                                    threadHistory = msg.threadHistory + newEntry
                                                )
                                            } else {
                                                msg
                                            }
                                        }
                                        quickReplyText = ""
                                        statusBanner = "Reply appended to thread"
                                        coroutineScope.launch {
                                            val targetIndex = (selectedMessage.threadHistory.size + 3).coerceAtLeast(0)
                                            readingListState.animateScrollToItem(targetIndex)
                                        }
                                    }
                                },
                                modifier = Modifier.width(86.dp)
                            )
                        }
                    }
                }
            } else {
                // Empty detail fallback on PaperWhite
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(PlayBookColors.PaperWhite),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "BlackBerry PlayBook Messages Hub",
                            style = PlayBookTypography.PanelTitle,
                            color = PlayBookColors.InkPrimary
                        )
                        Text(
                            text = "Select a message from the left pane or start a new email.",
                            style = PlayBookTypography.Caption,
                            color = PlayBookColors.InkSecondary
                        )
                        PlayBookBevelButton(
                            text = "+ Compose",
                            accent = false,
                            onClick = { startNewCompose(account = MessageAccount.WORK_MAIL) },
                            modifier = Modifier.width(120.dp)
                        )
                    }
                }
            }
                }
            }
        }
                    )
                }

                PlayBookHubEcosystem.GOOGLE -> {
                    PlayBookGoogleHubPane(
                        googleApps = googleApps,
                        isLoadingApps = isLoadingApps,
                        onRefreshApps = {
                            coroutineScope.launch {
                                isLoadingApps = true
                                PlayBookInstalledAppsStore.loadIfNeeded(context, forceRefresh = true)
                                isLoadingApps = false
                            }
                        },
                        onMinimize = onMinimize
                    )
                }

                PlayBookHubEcosystem.TABLET -> {
                    PlayBookTabletSystemPane(
                        tabletApps = tabletApps,
                        isLoadingApps = isLoadingApps,
                        isDefaultHome = isDefaultHome,
                        currentHomeLabel = currentHomeLabel,
                        onRequestDefaultHome = { requestDefaultHomeLauncher() },
                        onRefreshApps = {
                            coroutineScope.launch {
                                isLoadingApps = true
                                PlayBookInstalledAppsStore.loadIfNeeded(context, forceRefresh = true)
                                isLoadingApps = false
                            }
                        },
                        onMinimize = onMinimize
                    )
                }
            }
        }
    }
}

@Composable
private fun PlayBookDraftTabsStrip(
    drafts: List<ComposeDraft>,
    activeComposeId: String?,
    onResumeDraft: (ComposeDraft) -> Unit,
    onDiscardDraft: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(36.dp)
            .background(
                Brush.verticalGradient(listOf(Color(0xFFD6DEE7), Color(0xFFC3CDD9)))
            )
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Drafts,
                contentDescription = "Minimized Drafts",
                tint = PlayBookColors.PlayBookRoyalBlue,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = "DRAFTS (${drafts.size})",
                color = PlayBookColors.PlayBookRoyalBlue,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.7.sp
            )
        }
        drafts.forEach { draft ->
            val isActive = draft.id == activeComposeId
            val shape = RoundedCornerShape(5.dp)
            Row(
                modifier = Modifier
                    .height(28.dp)
                    .widthIn(min = 116.dp, max = 210.dp)
                    .clip(shape)
                    .background(
                        if (isActive) {
                            Brush.verticalGradient(listOf(Color(0xFF4CA8EB), PlayBookColors.PlayBookRoyalBlue))
                        } else {
                            Brush.verticalGradient(listOf(PlayBookColors.PaperWhite, Color(0xFFE7EEF6)))
                        }
                    )
                    .border(
                        1.dp,
                        if (isActive) Color(0xFF0E4578) else PlayBookColors.PlayBookRoyalBlue.copy(alpha = 0.55f),
                        shape
                    )
                    .clickable { onResumeDraft(draft) }
                    .padding(start = 8.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Edit,
                    contentDescription = "Resume Draft",
                    tint = if (isActive) Color.White else PlayBookColors.PlayBookRoyalBlue,
                    modifier = Modifier.size(12.dp)
                )
                Text(
                    text = draft.tabTitle,
                    color = if (isActive) Color.White else PlayBookColors.InkPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .clickable { onDiscardDraft(draft.id) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close Draft Tab",
                        tint = if (isActive) Color.White.copy(alpha = 0.9f) else PlayBookColors.InkSecondary,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MessageListRow(
    message: MessageItem,
    isSelected: Boolean,
    onClick: () -> Unit,
    onToggleStar: () -> Unit
) {
    val shape = RoundedCornerShape(6.dp)
    val rowBg = when {
        isSelected -> Brush.verticalGradient(listOf(Color(0xFFEAF4FD), Color(0xFFDCECFB)))
        message.isUnread -> Brush.verticalGradient(listOf(PlayBookColors.PaperWhite, Color(0xFFF7FAFD)))
        else -> Brush.verticalGradient(listOf(PlayBookColors.PaperOffWhite, Color(0xFFEDF2F7)))
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(rowBg)
            .border(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = if (isSelected) PlayBookColors.PlayBookRoyalBlue else PlayBookColors.LightBorder,
                shape = shape
            )
            .clickable(onClick = onClick)
    ) {
        // Left royal-blue selection bar
        Box(
            modifier = Modifier
                .width(3.5.dp)
                .height(82.dp)
                .background(if (isSelected) PlayBookColors.PlayBookRoyalBlue else Color.Transparent)
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 8.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            // Row 1: Unread blue dot + Sender + Timestamp
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PlayBookUnreadDot(visible = message.isUnread)
                Text(
                    text = message.senderName,
                    color = PlayBookColors.InkPrimary,
                    fontSize = 13.sp,
                    fontWeight = if (message.isUnread || isSelected) FontWeight.Bold else FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = message.timestamp,
                    color = if (message.isUnread || isSelected) PlayBookColors.PlayBookRoyalBlue else PlayBookColors.InkSecondary,
                    fontSize = 11.sp,
                    fontWeight = if (message.isUnread) FontWeight.Bold else FontWeight.Normal,
                    maxLines = 1
                )
            }

            // Row 2: Account badge + Subject + Star toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PlayBookAccountTag(
                    label = if (message.isSentByMe) "SENT" else message.account.shortBadge,
                    accentColor = message.account.accentColor
                )
                Text(
                    text = message.subject,
                    color = PlayBookColors.InkPrimary,
                    fontSize = 12.sp,
                    fontWeight = if (message.isUnread) FontWeight.SemiBold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = if (message.isStarred) Icons.Filled.Star else Icons.Outlined.StarBorder,
                    contentDescription = "Star message",
                    tint = if (message.isStarred) PlayBookColors.PlayBookOrange else PlayBookColors.InkMuted,
                    modifier = Modifier
                        .size(16.dp)
                        .clickable(onClick = onToggleStar)
                )
            }

            // Row 3: Snippet
            Text(
                text = message.snippet,
                color = PlayBookColors.InkSecondary,
                fontSize = 11.sp,
                lineHeight = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 16.dp)
            )
        }
    }
}

@Composable
private fun ThreadHistoryCard(entry: ThreadEntry) {
    val barColor = if (entry.isFromMe) PlayBookColors.PlayBookRoyalBlue else Color(0xFF9AA7B8)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .clip(RoundedCornerShape(5.dp))
            .background(if (entry.isFromMe) Color(0xFFF0F7FD) else PlayBookColors.PaperOffWhite)
            .border(
                1.dp,
                if (entry.isFromMe) PlayBookColors.PlayBookRoyalBlue.copy(alpha = 0.45f) else PlayBookColors.LightBorder,
                RoundedCornerShape(5.dp)
            )
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .fillMaxHeight()
                .background(barColor)
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = entry.senderName,
                    color = if (entry.isFromMe) PlayBookColors.PlayBookRoyalBlue else PlayBookColors.InkPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = entry.timestamp,
                    color = PlayBookColors.InkSecondary,
                    fontSize = 11.sp,
                    maxLines = 1
                )
            }
            Text(
                text = entry.body,
                color = PlayBookColors.InkPrimary,
                fontSize = 13.sp,
                lineHeight = 19.sp
            )
        }
    }
}

@Composable
private fun PlayBookComposePane(
    state: ComposeState,
    statusBanner: String?,
    onUpdate: (ComposeState) -> Unit,
    onDiscard: () -> Unit,
    onMinimizeToTab: () -> Unit,
    onSendViaMailApp: () -> Unit,
    onSend: () -> Unit,
    onMinimize: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PlayBookColors.PaperWhite)
    ) {
        // Brushed Silver Compose Header
        PlayBookSilverHeader(
            title = if (state.isForward) "Forward Message" else "Compose Email",
            subtitle = "From: ${state.account.senderIdentity}",
            actions = {
                PlayBookBevelKey(
                    label = "Discard",
                    onClick = onDiscard,
                    style = PlayBookKeyStyle.FUNCTION_SLATE,
                    fontSize = 12.sp,
                    cornerRadius = 5.dp,
                    modifier = Modifier
                        .width(76.dp)
                        .height(34.dp)
                )
                PlayBookBevelButton(
                    text = "Send",
                    accent = false,
                    onClick = onSend,
                    modifier = Modifier.width(78.dp)
                )
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(PlayBookColors.PaperWhite)
                        .border(1.dp, PlayBookColors.LightBorder, RoundedCornerShape(5.dp))
                        .clickable(onClick = onMinimize),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Minimize,
                        contentDescription = "Minimize",
                        tint = PlayBookColors.InkPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        )

        // PlayBook OS 2.0 Compose Multitasking & Native Mail Action Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(listOf(PlayBookColors.PaperOffWhite, PlayBookColors.SidebarSilver))
                )
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PlayBookToolbarBevelButton(
                icon = Icons.Filled.Tab,
                label = "Minimize to Tab",
                onClick = onMinimizeToTab
            )
            PlayBookToolbarBevelButton(
                icon = Icons.AutoMirrored.Filled.OpenInNew,
                label = "Send via Mail App",
                accent = true,
                onClick = onSendViaMailApp
            )
        }
        PlayBookDivider(color = PlayBookColors.LightBorder)

        if (statusBanner != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFE8F3FC))
                    .padding(horizontal = 18.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = statusBanner,
                    color = PlayBookColors.PlayBookRoyalBlue,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            PlayBookDivider(color = PlayBookColors.PlayBookRoyalBlue.copy(alpha = 0.35f))
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (state.validationError != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xFFFDECEC))
                        .border(1.dp, PlayBookColors.PlayBookRed.copy(alpha = 0.65f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = state.validationError,
                        color = PlayBookColors.PlayBookRed,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Account Selector Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "ACCOUNT",
                    style = PlayBookTypography.SectionCap,
                    color = PlayBookColors.PlayBookRoyalBlue,
                    modifier = Modifier.width(74.dp)
                )
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MessageAccount.entries.forEach { account ->
                        val selected = state.account == account
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(34.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(
                                    if (selected) {
                                        Brush.verticalGradient(
                                            listOf(account.accentColor.copy(alpha = 0.18f), account.accentColor.copy(alpha = 0.10f))
                                        )
                                    } else {
                                        Brush.verticalGradient(listOf(PlayBookColors.PaperWhite, PlayBookColors.PaperOffWhite))
                                    }
                                )
                                .border(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) account.accentColor else PlayBookColors.LightBorder,
                                    shape = RoundedCornerShape(5.dp)
                                )
                                .clickable { onUpdate(state.copy(account = account)) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = account.label,
                                color = if (selected) account.accentColor else PlayBookColors.InkSecondary,
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // To field
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "TO",
                    style = PlayBookTypography.SectionCap,
                    color = PlayBookColors.PlayBookRoyalBlue,
                    modifier = Modifier.width(74.dp)
                )
                PlayBookLightTextField(
                    value = state.to,
                    onValueChange = { onUpdate(state.copy(to = it, validationError = null)) },
                    placeholder = "recipient@company.com or BBM PIN",
                    modifier = Modifier.weight(1f)
                )
            }

            // Subject field
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "SUBJECT",
                    style = PlayBookTypography.SectionCap,
                    color = PlayBookColors.PlayBookRoyalBlue,
                    modifier = Modifier.width(74.dp)
                )
                PlayBookLightTextField(
                    value = state.subject,
                    onValueChange = { onUpdate(state.copy(subject = it)) },
                    placeholder = "Enter subject line...",
                    modifier = Modifier.weight(1f)
                )
            }

            PlayBookDivider(color = PlayBookColors.LightBorder)

            // Message Body
            Text(
                text = "MESSAGE BODY",
                style = PlayBookTypography.SectionCap,
                color = PlayBookColors.PlayBookRoyalBlue
            )
            PlayBookLightTextField(
                value = state.body,
                onValueChange = { onUpdate(state.copy(body = it)) },
                placeholder = "Compose your message here...",
                singleLine = false,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
            )
        }
    }
}
