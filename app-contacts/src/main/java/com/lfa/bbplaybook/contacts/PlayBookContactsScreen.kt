package com.lfa.bbplaybook.contacts

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Minimize
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lfa.bbplaybook.designsystem.PlayBookBevelButton
import com.lfa.bbplaybook.designsystem.PlayBookBevelKey
import com.lfa.bbplaybook.designsystem.PlayBookColors
import com.lfa.bbplaybook.designsystem.PlayBookDivider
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

private sealed interface DirectoryRow {
    data class SectionHeader(val letter: Char) : DirectoryRow
    data class Entry(val contact: ContactItem) : DirectoryRow
}

private data class ContactFormState(
    val editingId: String? = null,
    val fullName: String = "",
    val jobTitle: String = "",
    val company: String = "",
    val department: String = "",
    val mobilePhone: String = "",
    val workPhone: String = "",
    val email: String = "",
    val bbmPin: String = "",
    val officeAddress: String = "",
    val notes: String = "",
    val category: ContactCategory = ContactCategory.WORK,
    val isFavorite: Boolean = false,
    val validationError: String? = null
)

@Composable
fun PlayBookContactsScreen(onMinimize: () -> Unit) {
    val context = LocalContext.current
    val initialState = remember(context) { ContactsPersistence.load(context) }

    var contacts by remember { mutableStateOf(initialState.contacts) }
    var groupFilter by remember { mutableStateOf(ContactGroupFilter.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedContactId by remember { mutableStateOf<String?>(initialState.contacts.firstOrNull()?.id) }
    var formState by remember { mutableStateOf<ContactFormState?>(null) }
    var activeJumpLetter by remember { mutableStateOf<Char?>(null) }
    var actionBanner by remember { mutableStateOf<String?>(null) }
    var idCounter by remember { mutableIntStateOf(initialState.idCounter) }

    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(contacts, idCounter) {
        ContactsPersistence.save(context, contacts, idCounter)
    }

    LaunchedEffect(actionBanner) {
        if (actionBanner != null) {
            delay(3800L)
            actionBanner = null
        }
    }

    LaunchedEffect(activeJumpLetter) {
        if (activeJumpLetter != null) {
            delay(900L)
            activeJumpLetter = null
        }
    }

    val filteredContacts = remember(contacts, groupFilter, searchQuery) {
        val query = searchQuery.trim().lowercase()
        contacts
            .filter { contact ->
                val groupMatch = when (groupFilter) {
                    ContactGroupFilter.ALL -> true
                    ContactGroupFilter.FAVORITES -> contact.isFavorite
                    ContactGroupFilter.WORK -> contact.category == ContactCategory.WORK
                }
                val queryMatch = query.isEmpty() ||
                    contact.fullName.lowercase().contains(query) ||
                    contact.company.lowercase().contains(query) ||
                    contact.jobTitle.lowercase().contains(query) ||
                    contact.email.lowercase().contains(query) ||
                    contact.mobilePhone.lowercase().contains(query) ||
                    contact.department.lowercase().contains(query)
                groupMatch && queryMatch
            }
            .sortedBy { it.fullName.lowercase() }
    }

    val (directoryRows, letterToIndex, availableLetters) = remember(filteredContacts) {
        val rows = mutableListOf<DirectoryRow>()
        val indexMap = mutableMapOf<Char, Int>()
        val grouped = filteredContacts.groupBy { it.sortLetter }.toSortedMap()
        grouped.forEach { (letter, groupItems) ->
            indexMap[letter] = rows.size
            rows.add(DirectoryRow.SectionHeader(letter))
            groupItems.forEach { contact ->
                rows.add(DirectoryRow.Entry(contact))
            }
        }
        Triple(rows, indexMap, indexMap.keys.toSet())
    }

    val selectedContact = remember(contacts, selectedContactId) {
        contacts.find { it.id == selectedContactId }
    }

    LaunchedEffect(filteredContacts, selectedContactId, formState) {
        if (formState == null && selectedContactId != null && filteredContacts.none { it.id == selectedContactId }) {
            selectedContactId = filteredContacts.firstOrNull()?.id
        } else if (formState == null && selectedContactId == null && filteredContacts.isNotEmpty()) {
            selectedContactId = filteredContacts.first().id
        }
    }

    fun jumpToLetter(letter: Char) {
        activeJumpLetter = letter
        if (letterToIndex.isEmpty()) return
        val targetIndex = letterToIndex[letter]
            ?: letterToIndex.entries.firstOrNull { it.key >= letter }?.value
            ?: letterToIndex.entries.lastOrNull()?.value
        if (targetIndex != null) {
            coroutineScope.launch {
                listState.scrollToItem(targetIndex)
            }
        }
    }

    fun logQuickComm(contact: ContactItem, channel: CommChannel, summary: String, bannerText: String) {
        idCounter += 1
        val now = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date())
        val entry = CommLogEntry(
            id = "log-$idCounter",
            channel = channel,
            direction = "Outgoing",
            summary = summary,
            timestamp = "Just now · $now"
        )
        contacts = contacts.map { item ->
            if (item.id == contact.id) {
                item.copy(recentCommunications = listOf(entry) + item.recentCommunications)
            } else {
                item
            }
        }
        actionBanner = bannerText
    }

    PlayBookLightSplitPane(
        leftWeight = 0.35f,
        leftContent = {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(PlayBookColors.SidebarSilver)
            ) {
                // Brushed Silver Header: Contacts + "+ New" Bevel Button
                PlayBookSilverHeader(
                    title = "Contacts",
                    subtitle = "${filteredContacts.size} of ${contacts.size}",
                    actions = {
                        PlayBookBevelButton(
                            text = "+ New",
                            accent = false,
                            onClick = {
                                formState = ContactFormState(category = ContactCategory.WORK)
                            },
                            modifier = Modifier.width(78.dp)
                        )
                    }
                )

                // Light Search bar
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
                        contentDescription = "Search Contacts",
                        tint = PlayBookColors.InkSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    PlayBookLightTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = "Search name, company, title...",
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

                // Light Metallic Group Filter Strip: All | Favorites | Work
                PlayBookDivider(color = PlayBookColors.LightBorder)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(PlayBookColors.ChromeToolbarBottom)
                ) {
                    val allCount = contacts.size
                    val favCount = contacts.count { it.isFavorite }
                    val workCount = contacts.count { it.category == ContactCategory.WORK }
                    ContactGroupFilter.entries.forEachIndexed { idx, filter ->
                        val count = when (filter) {
                            ContactGroupFilter.ALL -> allCount
                            ContactGroupFilter.FAVORITES -> favCount
                            ContactGroupFilter.WORK -> workCount
                        }
                        PlayBookGroupTab(
                            label = filter.label,
                            count = count,
                            selected = groupFilter == filter,
                            onClick = { groupFilter = filter },
                            modifier = Modifier.weight(1f)
                        )
                        if (idx < ContactGroupFilter.entries.lastIndex) {
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(34.dp)
                                    .background(PlayBookColors.LightBorder)
                            )
                        }
                    }
                }

                // Rolodex List + Metallic A–Z Quick-Jump Index Rail
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(PlayBookColors.PaperOffWhite)
                ) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        if (directoryRows.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .padding(20.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "No Contacts Found",
                                        style = PlayBookTypography.PanelTitle,
                                        color = PlayBookColors.InkPrimary,
                                        fontSize = 15.sp
                                    )
                                    Text(
                                        text = "Clear search or tap + New to add a contact.",
                                        style = PlayBookTypography.Caption,
                                        color = PlayBookColors.InkSecondary
                                    )
                                }
                            }
                        } else {
                            LazyColumn(
                                state = listState,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            ) {
                                items(
                                    items = directoryRows,
                                    key = { row ->
                                        when (row) {
                                            is DirectoryRow.SectionHeader -> "hdr-${row.letter}"
                                            is DirectoryRow.Entry -> row.contact.id
                                        }
                                    }
                                ) { row ->
                                    when (row) {
                                        is DirectoryRow.SectionHeader -> {
                                            RolodexLetterHeader(letter = row.letter)
                                        }
                                        is DirectoryRow.Entry -> {
                                            RolodexContactRow(
                                                contact = row.contact,
                                                isSelected = formState == null && row.contact.id == selectedContactId,
                                                onClick = {
                                                    formState = null
                                                    selectedContactId = row.contact.id
                                                }
                                            )
                                            PlayBookDivider(color = PlayBookColors.LightBorder.copy(alpha = 0.75f))
                                        }
                                    }
                                }
                            }
                        }

                        // Metallic A–Z Interactive Quick-Jump Index Rail
                        PlayBookAlphabetRail(
                            availableLetters = availableLetters,
                            activeLetter = activeJumpLetter,
                            onSelectLetter = { jumpToLetter(it) },
                            onRelease = { }
                        )
                    }

                    // Crisp PlayBook Silver/Blue HUD Letter Overlay while jumping A–Z
                    val hudLetter = activeJumpLetter
                    if (hudLetter != null) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .size(62.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    Brush.verticalGradient(
                                        listOf(PlayBookColors.PaperWhite.copy(alpha = 0.96f), PlayBookColors.SidebarSilver.copy(alpha = 0.96f))
                                    )
                                )
                                .border(2.dp, PlayBookColors.PlayBookRoyalBlue, RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = hudLetter.toString(),
                                color = PlayBookColors.PlayBookRoyalBlue,
                                fontSize = 28.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        },
        rightContent = {
            val activeForm = formState
            if (activeForm != null) {
                PlayBookContactFormPane(
                    state = activeForm,
                    onUpdate = { formState = it },
                    onCancel = { formState = null },
                    onMinimize = onMinimize,
                    onDelete = if (activeForm.editingId != null) {
                        {
                            val targetId = activeForm.editingId
                            contacts = contacts.filterNot { it.id == targetId }
                            formState = null
                            selectedContactId = contacts.firstOrNull()?.id
                            actionBanner = "Deleted contact \"${activeForm.fullName}\""
                        }
                    } else null,
                    onSave = {
                        val cleanName = activeForm.fullName.trim()
                        if (cleanName.isEmpty()) {
                            formState = activeForm.copy(validationError = "Full Name is required.")
                        } else {
                            val existingId = activeForm.editingId
                            if (existingId != null) {
                                contacts = contacts
                                    .map { item ->
                                        if (item.id == existingId) {
                                            item.copy(
                                                fullName = cleanName,
                                                jobTitle = activeForm.jobTitle.trim().ifEmpty { "Associate" },
                                                company = activeForm.company.trim().ifEmpty { "Independent" },
                                                department = activeForm.department.trim().ifEmpty { "General" },
                                                mobilePhone = activeForm.mobilePhone.trim().ifEmpty { "—" },
                                                workPhone = activeForm.workPhone.trim().ifEmpty { "—" },
                                                email = activeForm.email.trim().ifEmpty { "—" },
                                                bbmPin = activeForm.bbmPin.trim().uppercase().ifEmpty { "—" },
                                                officeAddress = activeForm.officeAddress.trim().ifEmpty { "—" },
                                                notes = activeForm.notes.trim(),
                                                category = activeForm.category,
                                                isFavorite = activeForm.isFavorite
                                            )
                                        } else {
                                            item
                                        }
                                    }
                                    .sortedBy { it.fullName.lowercase() }
                                selectedContactId = existingId
                                formState = null
                                actionBanner = "Updated $cleanName"
                            } else {
                                idCounter += 1
                                val newId = "c-new-$idCounter"
                                val created = ContactItem(
                                    id = newId,
                                    fullName = cleanName,
                                    jobTitle = activeForm.jobTitle.trim().ifEmpty { "Contact" },
                                    company = activeForm.company.trim().ifEmpty { "Personal Network" },
                                    department = activeForm.department.trim().ifEmpty { "General" },
                                    mobilePhone = activeForm.mobilePhone.trim().ifEmpty { "+1 (519) 555-0100" },
                                    workPhone = activeForm.workPhone.trim().ifEmpty { "—" },
                                    email = activeForm.email.trim().ifEmpty { "—" },
                                    bbmPin = activeForm.bbmPin.trim().uppercase().ifEmpty { "2A9F${idCounter}B" },
                                    officeAddress = activeForm.officeAddress.trim().ifEmpty { "—" },
                                    notes = activeForm.notes.trim().ifEmpty { "Added on BlackBerry PlayBook." },
                                    category = activeForm.category,
                                    isFavorite = activeForm.isFavorite,
                                    avatarColor = avatarColorForName(cleanName),
                                    recentCommunications = listOf(
                                        CommLogEntry(
                                            id = "log-init-$idCounter",
                                            channel = CommChannel.MESSAGE,
                                            direction = "System",
                                            summary = "Contact card created in PlayBook Contacts",
                                            timestamp = "Just now"
                                        )
                                    )
                                )
                                contacts = (contacts + created).sortedBy { it.fullName.lowercase() }
                                if (groupFilter == ContactGroupFilter.FAVORITES && !created.isFavorite) {
                                    groupFilter = ContactGroupFilter.ALL
                                } else if (groupFilter == ContactGroupFilter.WORK && created.category != ContactCategory.WORK) {
                                    groupFilter = ContactGroupFilter.ALL
                                }
                                selectedContactId = newId
                                formState = null
                                actionBanner = "Added $cleanName to PlayBook Contacts"
                            }
                        }
                    }
                )
            } else if (selectedContact != null) {
                PlayBookContactDetailPane(
                    contact = selectedContact,
                    actionBanner = actionBanner,
                    onMinimize = onMinimize,
                    onToggleFavorite = {
                        val nextFav = !selectedContact.isFavorite
                        contacts = contacts.map {
                            if (it.id == selectedContact.id) it.copy(isFavorite = nextFav) else it
                        }
                        actionBanner = if (nextFav) {
                            "Added ${selectedContact.fullName} to Favorites"
                        } else {
                            "Removed ${selectedContact.fullName} from Favorites"
                        }
                    },
                    onQuickMessage = {
                        val dialable = selectedContact.mobilePhone
                            .takeIf { it.isNotBlank() && it != "—" }
                            ?: selectedContact.workPhone.takeIf { it.isNotBlank() && it != "—" }
                            ?: ""
                        val cleanNumber = dialable.filter { it.isDigit() || it == '+' }
                        val launched = if (cleanNumber.isNotEmpty()) {
                            runCatching {
                                val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$cleanNumber")).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                context.startActivity(intent)
                                true
                            }.getOrDefault(false)
                        } else {
                            false
                        }
                        logQuickComm(
                            contact = selectedContact,
                            channel = CommChannel.MESSAGE,
                            summary = if (cleanNumber.isNotEmpty()) {
                                "SMS / Message initiated ($dialable · PIN: ${selectedContact.bbmPin})"
                            } else {
                                "Started BBM message session (PIN: ${selectedContact.bbmPin})"
                            },
                            bannerText = when {
                                launched -> "Opening Messaging app for ${selectedContact.fullName} ($dialable)..."
                                cleanNumber.isEmpty() -> "No phone number on file — logged BBM note (${selectedContact.bbmPin})"
                                else -> "Logged message to ${selectedContact.fullName} (no SMS app installed)"
                            }
                        )
                    },
                    onQuickEmail = {
                        val cleanEmail = selectedContact.email.trim().takeIf { it.isNotEmpty() && it != "—" }.orEmpty()
                        val launched = if (cleanEmail.isNotEmpty()) {
                            runCatching {
                                val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${Uri.encode(cleanEmail)}")).apply {
                                    putExtra(Intent.EXTRA_EMAIL, arrayOf(cleanEmail))
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                context.startActivity(intent)
                                true
                            }.getOrDefault(false)
                        } else {
                            false
                        }
                        logQuickComm(
                            contact = selectedContact,
                            channel = CommChannel.EMAIL,
                            summary = if (cleanEmail.isNotEmpty()) {
                                "Email composed to $cleanEmail"
                            } else {
                                "Attempted email (no email address recorded)"
                            },
                            bannerText = when {
                                launched -> "Launching Android Mail for $cleanEmail..."
                                cleanEmail.isEmpty() -> "No email address recorded for ${selectedContact.fullName}"
                                else -> "Logged email to $cleanEmail (no mail client installed)"
                            }
                        )
                    },
                    onQuickCall = {
                        val dialable = selectedContact.mobilePhone
                            .takeIf { it.isNotBlank() && it != "—" }
                            ?: selectedContact.workPhone.takeIf { it.isNotBlank() && it != "—" }
                            ?: ""
                        val cleanNumber = dialable.filter { it.isDigit() || it == '+' || it == '*' || it == '#' }
                        val launched = if (cleanNumber.isNotEmpty()) {
                            runCatching {
                                val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$cleanNumber")).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                context.startActivity(intent)
                                true
                            }.getOrDefault(false)
                        } else {
                            false
                        }
                        logQuickComm(
                            contact = selectedContact,
                            channel = CommChannel.CALL,
                            summary = if (dialable.isNotEmpty()) {
                                "Dialer opened for $dialable"
                            } else {
                                "Call attempt (no phone number recorded)"
                            },
                            bannerText = when {
                                launched -> "Opening Dialer for ${selectedContact.fullName} ($dialable)..."
                                dialable.isEmpty() -> "No phone number recorded for ${selectedContact.fullName}"
                                else -> "Logged call to ${selectedContact.fullName} (no dialer available)"
                            }
                        )
                    },
                    onShareContact = {
                        val vCard = buildVCardText(selectedContact)
                        val shared = runCatching {
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "${selectedContact.fullName} — Contact vCard")
                                putExtra(Intent.EXTRA_TEXT, vCard)
                            }
                            val chooser = Intent.createChooser(sendIntent, "Share Contact (vCard)").apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            context.startActivity(chooser)
                            true
                        }.getOrDefault(false)
                        actionBanner = if (shared) {
                            "Sharing vCard for ${selectedContact.fullName}..."
                        } else {
                            "Unable to open system share sheet on this device"
                        }
                    },
                    onEdit = {
                        formState = ContactFormState(
                            editingId = selectedContact.id,
                            fullName = selectedContact.fullName,
                            jobTitle = selectedContact.jobTitle,
                            company = selectedContact.company,
                            department = selectedContact.department,
                            mobilePhone = selectedContact.mobilePhone,
                            workPhone = selectedContact.workPhone,
                            email = selectedContact.email,
                            bbmPin = selectedContact.bbmPin,
                            officeAddress = selectedContact.officeAddress,
                            notes = selectedContact.notes,
                            category = selectedContact.category,
                            isFavorite = selectedContact.isFavorite
                        )
                    }
                )
            } else {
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
                            text = "BlackBerry PlayBook Contacts",
                            style = PlayBookTypography.PanelTitle,
                            color = PlayBookColors.InkPrimary
                        )
                        Text(
                            text = "Select a contact from the Rolodex or create a new card.",
                            style = PlayBookTypography.Caption,
                            color = PlayBookColors.InkSecondary
                        )
                        PlayBookBevelButton(
                            text = "+ New Contact",
                            accent = false,
                            onClick = { formState = ContactFormState() },
                            modifier = Modifier.width(136.dp)
                        )
                    }
                }
            }
        }
    )
}

@Composable
private fun RolodexLetterHeader(letter: Char) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(24.dp)
            .background(
                Brush.verticalGradient(listOf(PlayBookColors.ChromeToolbarTop, PlayBookColors.ChromeToolbarBottom))
            )
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = letter.toString(),
            color = PlayBookColors.PlayBookRoyalBlue,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(PlayBookColors.LightBorder)
        )
    }
}

@Composable
private fun RolodexContactRow(
    contact: ContactItem,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val bgBrush = if (isSelected) {
        Brush.verticalGradient(listOf(Color(0xFFEAF4FD), Color(0xFFD9ECFC)))
    } else {
        Brush.verticalGradient(listOf(PlayBookColors.PaperWhite, PlayBookColors.PaperOffWhite))
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(58.dp)
            .background(bgBrush)
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(3.5.dp)
                .fillMaxHeight()
                .background(if (isSelected) PlayBookColors.PlayBookRoyalBlue else Color.Transparent)
        )
        Spacer(modifier = Modifier.width(9.dp))
        PlayBookContactMonogram(
            initials = contactInitials(contact.fullName),
            baseColor = contact.avatarColor,
            size = 36.dp,
            cornerRadius = 7.dp
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = contact.fullName,
                    color = PlayBookColors.InkPrimary,
                    fontSize = 13.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (contact.isFavorite) {
                    Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = "Favorite",
                        tint = PlayBookColors.PlayBookOrange,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
            Text(
                text = "${contact.jobTitle} · ${contact.company}",
                color = PlayBookColors.InkSecondary,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PlayBookContactDetailPane(
    contact: ContactItem,
    actionBanner: String?,
    onMinimize: () -> Unit,
    onToggleFavorite: () -> Unit,
    onQuickMessage: () -> Unit,
    onQuickEmail: () -> Unit,
    onQuickCall: () -> Unit,
    onShareContact: () -> Unit,
    onEdit: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PlayBookColors.PaperWhite)
    ) {
        // Silver Metallic Contact Hero Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            PlayBookColors.ChromeToolbarTop,
                            Color(0xFFE3E9F0),
                            PlayBookColors.ChromeToolbarBottom
                        )
                    )
                )
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                PlayBookContactMonogram(
                    initials = contactInitials(contact.fullName),
                    baseColor = contact.avatarColor,
                    size = 74.dp,
                    cornerRadius = 12.dp
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = contact.fullName,
                            color = PlayBookColors.InkPrimary,
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(3.dp))
                                .background(contact.category.badgeColor.copy(alpha = 0.14f))
                                .border(
                                    1.dp,
                                    contact.category.badgeColor.copy(alpha = 0.55f),
                                    RoundedCornerShape(3.dp)
                                )
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = contact.category.label.uppercase(),
                                color = contact.category.badgeColor,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.7.sp
                            )
                        }
                    }
                    Text(
                        text = contact.jobTitle,
                        color = PlayBookColors.PlayBookRoyalBlue,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${contact.company} — ${contact.department}",
                        color = PlayBookColors.InkSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Favorite Star Toggle + Minimize Button
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(
                                if (contact.isFavorite) Color(0xFFFFF4E3) else PlayBookColors.PaperWhite
                            )
                            .border(
                                1.dp,
                                if (contact.isFavorite) PlayBookColors.PlayBookOrange else PlayBookColors.LightBorder,
                                RoundedCornerShape(6.dp)
                            )
                            .clickable(onClick = onToggleFavorite),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (contact.isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                            contentDescription = "Toggle Favorite",
                            tint = if (contact.isFavorite) PlayBookColors.PlayBookOrange else PlayBookColors.InkSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(PlayBookColors.PaperWhite)
                            .border(1.dp, PlayBookColors.LightBorder, RoundedCornerShape(6.dp))
                            .clickable(onClick = onMinimize),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Minimize,
                            contentDescription = "Minimize",
                            tint = PlayBookColors.InkPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Vibrant Blue Beveled Buttons Row: Message | Email | Call | Share | Edit
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PlayBookQuickActionBevelButton(
                    icon = Icons.AutoMirrored.Filled.Chat,
                    label = "Message",
                    accent = true,
                    onClick = onQuickMessage,
                    modifier = Modifier.weight(1f)
                )
                PlayBookQuickActionBevelButton(
                    icon = Icons.Filled.Email,
                    label = "Email",
                    onClick = onQuickEmail,
                    modifier = Modifier.weight(1f)
                )
                PlayBookQuickActionBevelButton(
                    icon = Icons.Filled.Call,
                    label = "Call",
                    onClick = onQuickCall,
                    modifier = Modifier.weight(1f)
                )
                PlayBookQuickActionBevelButton(
                    icon = Icons.Filled.Share,
                    label = "Share",
                    onClick = onShareContact,
                    modifier = Modifier.weight(1f)
                )
                PlayBookQuickActionBevelButton(
                    icon = Icons.Filled.Edit,
                    label = "Edit",
                    onClick = onEdit,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        PlayBookDivider(color = PlayBookColors.LightBorder)

        // Transient Action Banner
        if (actionBanner != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFE8F3FC))
                    .padding(horizontal = 20.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = actionBanner,
                    color = PlayBookColors.PlayBookRoyalBlue,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            PlayBookDivider(color = PlayBookColors.PlayBookRoyalBlue.copy(alpha = 0.35f))
        }

        // Scrollable Crisp White Bordered Detail Cards + Recent Communications Log
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(PlayBookColors.PaperOffWhite)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Row 1: Phone + Email / BBM
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                PlayBookDetailCard(
                    sectionTitle = "Phone",
                    icon = Icons.Filled.Phone,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    DetailKeyValueRow(label = "MOBILE", value = contact.mobilePhone, highlight = true)
                    DetailKeyValueRow(label = "WORK", value = contact.workPhone)
                }

                PlayBookDetailCard(
                    sectionTitle = "Email & BBM",
                    icon = Icons.Filled.Email,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    DetailKeyValueRow(label = "EMAIL", value = contact.email, highlight = true)
                    DetailKeyValueRow(label = "BBM PIN", value = contact.bbmPin)
                }
            }

            // Row 2: Company / Department + Office Address
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                PlayBookDetailCard(
                    sectionTitle = "Company & Department",
                    icon = Icons.Filled.Business,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    DetailKeyValueRow(label = "ORGANIZATION", value = contact.company)
                    DetailKeyValueRow(label = "DEPARTMENT", value = contact.department)
                    DetailKeyValueRow(label = "ROLE", value = contact.jobTitle)
                }

                PlayBookDetailCard(
                    sectionTitle = "Office Address",
                    icon = Icons.Filled.LocationOn,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    DetailKeyValueRow(label = "LOCATION", value = contact.officeAddress)
                }
            }

            // Notes Card
            PlayBookDetailCard(
                sectionTitle = "Notes",
                icon = Icons.Filled.Description,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = contact.notes.ifBlank { "No notes recorded for this contact." },
                    style = PlayBookTypography.Body,
                    color = if (contact.notes.isBlank()) PlayBookColors.InkMuted else PlayBookColors.InkPrimary,
                    lineHeight = 20.sp
                )
            }

            // Recent Communications Log Panel
            PlayBookDetailCard(
                sectionTitle = "Recent Communications (${contact.recentCommunications.size})",
                icon = Icons.Filled.History,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (contact.recentCommunications.isEmpty()) {
                    Text(
                        text = "No recent calls, emails, or BBM messages.",
                        style = PlayBookTypography.Caption,
                        color = PlayBookColors.InkMuted
                    )
                } else {
                    contact.recentCommunications.forEachIndexed { index, entry ->
                        CommLogRow(entry = entry)
                        if (index < contact.recentCommunications.lastIndex) {
                            PlayBookDivider(color = PlayBookColors.LightBorder.copy(alpha = 0.7f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailKeyValueRow(
    label: String,
    value: String,
    highlight: Boolean = false
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            color = PlayBookColors.InkSecondary,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp
        )
        Text(
            text = value,
            color = if (highlight) PlayBookColors.PlayBookRoyalBlue else PlayBookColors.InkPrimary,
            fontSize = 13.sp,
            fontWeight = if (highlight) FontWeight.SemiBold else FontWeight.Normal,
            lineHeight = 18.sp
        )
    }
}

@Composable
private fun CommLogRow(entry: CommLogEntry) {
    val icon = when (entry.channel) {
        CommChannel.CALL -> Icons.Filled.Call
        CommChannel.EMAIL -> Icons.Filled.Email
        CommChannel.MESSAGE -> Icons.AutoMirrored.Filled.Chat
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(entry.channel.accent.copy(alpha = 0.14f))
                .border(1.dp, entry.channel.accent.copy(alpha = 0.45f), RoundedCornerShape(5.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = entry.channel.label,
                tint = entry.channel.accent,
                modifier = Modifier.size(14.dp)
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = entry.channel.label,
                    color = PlayBookColors.InkPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "· ${entry.direction}",
                    color = entry.channel.accent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Text(
                text = entry.summary,
                color = PlayBookColors.InkSecondary,
                fontSize = 12.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            text = entry.timestamp,
            color = PlayBookColors.InkMuted,
            fontSize = 11.sp,
            maxLines = 1
        )
    }
}

@Composable
private fun PlayBookContactFormPane(
    state: ContactFormState,
    onUpdate: (ContactFormState) -> Unit,
    onCancel: () -> Unit,
    onSave: () -> Unit,
    onDelete: (() -> Unit)?,
    onMinimize: () -> Unit
) {
    val isEditing = state.editingId != null
    val previewName = state.fullName.trim().ifEmpty { "New Contact" }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PlayBookColors.PaperWhite)
    ) {
        PlayBookSilverHeader(
            title = if (isEditing) "Edit Contact" else "New Contact",
            subtitle = if (isEditing) "Updating Rolodex Card" else "Add to PlayBook Directory",
            actions = {
                if (onDelete != null) {
                    PlayBookBevelKey(
                        label = "Delete",
                        onClick = onDelete,
                        style = PlayBookKeyStyle.CLEAR_COPPER,
                        fontSize = 12.sp,
                        cornerRadius = 5.dp,
                        modifier = Modifier
                            .width(74.dp)
                            .height(36.dp)
                    )
                }
                PlayBookBevelKey(
                    label = "Cancel",
                    onClick = onCancel,
                    style = PlayBookKeyStyle.FUNCTION_SLATE,
                    fontSize = 12.sp,
                    cornerRadius = 5.dp,
                    modifier = Modifier
                        .width(80.dp)
                        .height(36.dp)
                )
                PlayBookBevelButton(
                    text = "Save",
                    accent = false,
                    onClick = onSave,
                    modifier = Modifier.width(80.dp)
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

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(PlayBookColors.PaperOffWhite)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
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

            // Live Monogram Preview + Category + Favorite Toggle Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(6.dp))
                    .background(PlayBookColors.PaperWhite)
                    .border(1.dp, PlayBookColors.LightBorder, RoundedCornerShape(6.dp))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                PlayBookContactMonogram(
                    initials = contactInitials(previewName),
                    baseColor = avatarColorForName(previewName),
                    size = 54.dp,
                    cornerRadius = 10.dp
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = previewName,
                        color = PlayBookColors.InkPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ContactCategory.entries.forEach { cat ->
                            val selected = state.category == cat
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(
                                        if (selected) cat.badgeColor.copy(alpha = 0.16f) else PlayBookColors.PaperOffWhite
                                    )
                                    .border(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) cat.badgeColor else PlayBookColors.LightBorder,
                                        shape = RoundedCornerShape(4.dp)
                                    )
                                    .clickable { onUpdate(state.copy(category = cat)) }
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = cat.label,
                                    color = if (selected) cat.badgeColor else PlayBookColors.InkSecondary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(5.dp))
                        .background(if (state.isFavorite) Color(0xFFFFF4E3) else PlayBookColors.PaperOffWhite)
                        .border(
                            1.dp,
                            if (state.isFavorite) PlayBookColors.PlayBookOrange else PlayBookColors.LightBorder,
                            RoundedCornerShape(5.dp)
                        )
                        .clickable { onUpdate(state.copy(isFavorite = !state.isFavorite)) }
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = if (state.isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                        contentDescription = "Favorite",
                        tint = if (state.isFavorite) PlayBookColors.PlayBookOrange else PlayBookColors.InkSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Favorite",
                        color = if (state.isFavorite) PlayBookColors.PlayBookOrange else PlayBookColors.InkSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Form Grid Row 1: Full Name + Job Title
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FormLabeledField(
                    label = "FULL NAME *",
                    value = state.fullName,
                    onValueChange = { onUpdate(state.copy(fullName = it, validationError = null)) },
                    placeholder = "e.g. Jordan Vance",
                    modifier = Modifier.weight(1f)
                )
                FormLabeledField(
                    label = "JOB TITLE",
                    value = state.jobTitle,
                    onValueChange = { onUpdate(state.copy(jobTitle = it)) },
                    placeholder = "e.g. VP Engineering",
                    modifier = Modifier.weight(1f)
                )
            }

            // Form Grid Row 2: Company + Department
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FormLabeledField(
                    label = "COMPANY",
                    value = state.company,
                    onValueChange = { onUpdate(state.copy(company = it)) },
                    placeholder = "e.g. RIM Enterprise",
                    modifier = Modifier.weight(1f)
                )
                FormLabeledField(
                    label = "DEPARTMENT",
                    value = state.department,
                    onValueChange = { onUpdate(state.copy(department = it)) },
                    placeholder = "e.g. QNX Platform",
                    modifier = Modifier.weight(1f)
                )
            }

            // Form Grid Row 3: Mobile Phone + Work Phone
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FormLabeledField(
                    label = "MOBILE PHONE",
                    value = state.mobilePhone,
                    onValueChange = { onUpdate(state.copy(mobilePhone = it)) },
                    placeholder = "+1 (519) 555-0199",
                    modifier = Modifier.weight(1f)
                )
                FormLabeledField(
                    label = "WORK PHONE",
                    value = state.workPhone,
                    onValueChange = { onUpdate(state.copy(workPhone = it)) },
                    placeholder = "+1 (519) 555-8200",
                    modifier = Modifier.weight(1f)
                )
            }

            // Form Grid Row 4: Email + BBM PIN
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FormLabeledField(
                    label = "EMAIL ADDRESS",
                    value = state.email,
                    onValueChange = { onUpdate(state.copy(email = it)) },
                    placeholder = "name@company.com",
                    modifier = Modifier.weight(1f)
                )
                FormLabeledField(
                    label = "BBM PIN",
                    value = state.bbmPin,
                    onValueChange = { onUpdate(state.copy(bbmPin = it)) },
                    placeholder = "e.g. 2A8F4C19",
                    modifier = Modifier.weight(1f)
                )
            }

            // Office Address
            FormLabeledField(
                label = "OFFICE ADDRESS",
                value = state.officeAddress,
                onValueChange = { onUpdate(state.copy(officeAddress = it)) },
                placeholder = "Street, Suite, City, Province/State",
                modifier = Modifier.fillMaxWidth()
            )

            // Notes
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(
                    text = "NOTES",
                    style = PlayBookTypography.SectionCap,
                    color = PlayBookColors.PlayBookRoyalBlue,
                    fontSize = 10.sp
                )
                PlayBookLightTextField(
                    value = state.notes,
                    onValueChange = { onUpdate(state.copy(notes = it)) },
                    placeholder = "Executive context, meeting cadence, preferences...",
                    singleLine = false,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(92.dp)
                )
            }
        }
    }
}

@Composable
private fun FormLabeledField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Text(
            text = label,
            style = PlayBookTypography.SectionCap,
            color = PlayBookColors.PlayBookRoyalBlue,
            fontSize = 10.sp
        )
        PlayBookLightTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = placeholder,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
