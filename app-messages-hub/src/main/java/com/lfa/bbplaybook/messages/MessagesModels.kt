package com.lfa.bbplaybook.messages

import androidx.compose.ui.graphics.Color

enum class MessageAccount(
    val label: String,
    val shortBadge: String,
    val accentColor: Color,
    val senderIdentity: String
) {
    WORK_MAIL(
        label = "Work Mail",
        shortBadge = "WORK",
        accentColor = Color(0xFF1E7CC8),
        senderIdentity = "alex.mercer@rim-enterprise.com"
    ),
    PERSONAL(
        label = "Personal",
        shortBadge = "PERSONAL",
        accentColor = Color(0xFF1E8A4C),
        senderIdentity = "alex.mercer@qnxmail.net"
    ),
    SOCIAL_BBM(
        label = "Social/BBM",
        shortBadge = "BBM",
        accentColor = Color(0xFFD97214),
        senderIdentity = "PIN: 2A8F4C19"
    )
}

enum class AccountFilter(val label: String) {
    ALL("All"),
    WORK_MAIL("Work Mail"),
    PERSONAL("Personal"),
    SOCIAL_BBM("Social/BBM")
}

data class ThreadEntry(
    val id: String,
    val senderName: String,
    val senderAddress: String,
    val timestamp: String,
    val body: String,
    val isFromMe: Boolean = false
)

data class AttachmentChip(
    val fileName: String,
    val sizeLabel: String
)

data class ComposeDraft(
    val id: String,
    val isForward: Boolean = false,
    val to: String = "",
    val subject: String = "",
    val body: String = "",
    val account: MessageAccount = MessageAccount.WORK_MAIL
) {
    val tabTitle: String
        get() {
            val cleanSubject = subject.trim()
            val cleanTo = to.trim()
            return when {
                cleanSubject.isNotEmpty() -> cleanSubject
                cleanTo.isNotEmpty() -> "To: $cleanTo"
                isForward -> "Forward Draft"
                else -> "Untitled Draft"
            }
        }
}

data class MessageItem(
    val id: String,
    val senderName: String,
    val senderAddress: String,
    val recipients: String,
    val subject: String,
    val snippet: String,
    val body: String,
    val timestamp: String,
    val account: MessageAccount,
    val isUnread: Boolean,
    val isStarred: Boolean = false,
    val isArchived: Boolean = false,
    val isSentByMe: Boolean = false,
    val avatarColor: Color = Color(0xFF2D5F8A),
    val attachments: List<AttachmentChip> = emptyList(),
    val threadHistory: List<ThreadEntry> = emptyList()
)

fun initialsFor(name: String): String {
    val parts = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    return when {
        parts.isEmpty() -> "?"
        parts.size == 1 -> parts.first().take(2).uppercase()
        else -> "${parts.first().first()}${parts.last().first()}".uppercase()
    }
}

object PlayBookSampleMessages {
    fun initialMessages(): List<MessageItem> = listOf(
        MessageItem(
            id = "msg-1",
            senderName = "Elena Vance",
            senderAddress = "e.vance@rim-enterprise.com",
            recipients = "Alex Mercer, Product Architecture Group",
            subject = "PlayBook Tablet OS 2.1 QNX Release Sign-Off",
            snippet = "Final kernel compositor benchmarks are in — 60 FPS steady on split-pane transitions...",
            body = "Alex,\n\nThe final QNX Neutrino compositor benchmarks from Waterloo QA are attached below. All split-pane productivity apps hit a locked 60 FPS frame budget during rapid bezel gestures and card minimization.\n\nPlease review Section 4 on hardware-accelerated bevel shading before tomorrow's 09:00 executive sign-off call. If everything looks solid on your side, we will cut the gold master image by 16:00 EST.\n\nBest regards,\nElena Vance\nVP, Platform Engineering",
            timestamp = "10:42 AM",
            account = MessageAccount.WORK_MAIL,
            isUnread = true,
            isStarred = true,
            avatarColor = Color(0xFF1F6E9C),
            attachments = listOf(
                AttachmentChip("OS21_Compositor_Benchmarks.pdf", "2.4 MB"),
                AttachmentChip("Bezel_Gesture_Telemetry.csv", "418 KB")
            ),
            threadHistory = listOf(
                ThreadEntry(
                    id = "t-1a",
                    senderName = "Alex Mercer",
                    senderAddress = "alex.mercer@rim-enterprise.com",
                    timestamp = "Yesterday, 5:18 PM",
                    body = "Elena, let me know as soon as Waterloo finishes the thermal soak test on the 7-inch hardware units.",
                    isFromMe = true
                ),
                ThreadEntry(
                    id = "t-1b",
                    senderName = "Elena Vance",
                    senderAddress = "e.vance@rim-enterprise.com",
                    timestamp = "Yesterday, 4:02 PM",
                    body = "Thermal soak is running across 18 PlayBook units right now. Zero frame drops recorded after hour 6."
                )
            )
        ),
        MessageItem(
            id = "msg-2",
            senderName = "Marcus Thorne",
            senderAddress = "PIN: 29C4E10B (BBM)",
            recipients = "Alex Mercer (PIN: 2A8F4C19)",
            subject = "BBM Bridge: Conference Room B Updated",
            snippet = "Ping — we moved the BlackBerry Bridge pairing demo to Boardroom B on floor 4...",
            body = "Hey Alex — quick BBM update before you head over. Facilities swapped us into Boardroom B (Floor 4) because the HDMI micro-port wall matrix in Room A is being calibrated.\n\nBring your PlayBook sleeve and the test SIM unit. Coffee is already set up.",
            timestamp = "10:15 AM",
            account = MessageAccount.SOCIAL_BBM,
            isUnread = true,
            isStarred = false,
            avatarColor = Color(0xFF9A541C),
            threadHistory = listOf(
                ThreadEntry(
                    id = "t-2a",
                    senderName = "Marcus Thorne",
                    senderAddress = "PIN: 29C4E10B",
                    timestamp = "9:50 AM",
                    body = "Are we still on for the 11:00 Bridge demo with the enterprise security team?"
                )
            )
        ),
        MessageItem(
            id = "msg-3",
            senderName = "Claire Beaumont",
            senderAddress = "claire.beaumont@atelier-north.ca",
            recipients = "Alex Mercer",
            subject = "Weekend Flight Itinerary & Hotel Confirmation",
            snippet = "Booked the Friday evening departure to Montreal — check-in opens 24h prior...",
            body = "Hi Alex,\n\nI finalized our Friday flights to Montreal and confirmed the late check-in at Hotel Saint-Paul. Our dinner reservation at Garde Manger is set for 8:15 PM.\n\nI attached the PDF boarding pass summary so you can save it offline to the PlayBook Documents folder before we board.\n\nSee you at 6!",
            timestamp = "9:28 AM",
            account = MessageAccount.PERSONAL,
            isUnread = true,
            isStarred = true,
            avatarColor = Color(0xFF237A57),
            attachments = listOf(
                AttachmentChip("Montreal_Itinerary_Oct.pdf", "890 KB")
            )
        ),
        MessageItem(
            id = "msg-4",
            senderName = "David Chen",
            senderAddress = "d.chen@rim-enterprise.com",
            recipients = "Alex Mercer, Security Review Board",
            subject = "BES 10 Certificate Pinning Audit Complete",
            snippet = "Zero critical findings on ActiveSync and IMAP TLS handshake verification...",
            body = "Team,\n\nOur external security partners completed the BlackBerry Enterprise Server certificate pinning audit for the Unified Messages Hub.\n\nKey highlights:\n• TLS 1.2 mutual authentication verified across all corporate mail profiles\n• Encrypted local message cache passed FIPS 140-2 inspection\n• Push notification channel latency averaged 140ms\n\nNo blocking issues remain for the Q4 enterprise rollout.",
            timestamp = "8:54 AM",
            account = MessageAccount.WORK_MAIL,
            isUnread = true,
            isStarred = false,
            avatarColor = Color(0xFF39557A),
            threadHistory = listOf(
                ThreadEntry(
                    id = "t-4a",
                    senderName = "David Chen",
                    senderAddress = "d.chen@rim-enterprise.com",
                    timestamp = "Oct 14, 2:10 PM",
                    body = "Starting the final FIPS cryptographic module verification pass this afternoon."
                )
            )
        ),
        MessageItem(
            id = "msg-5",
            senderName = "Sophia Lindqvist",
            senderAddress = "s.lindqvist@nordic-industrial.se",
            recipients = "Alex Mercer",
            subject = "CNC Brushed Aluminum Bezel Samples Shipped",
            snippet = "DHL tracking confirms arrival in Toronto tomorrow morning before noon...",
            body = "Hello Alex,\n\nThe anodized slate-graphite and dark titanium bezel samples left Stockholm last night via priority air freight. We refined the chamfer reflection angle to 18 degrees so it catches overhead ambient lighting without distracting from the LCD.\n\nLet me know which finish pairs best with the rubberized rear soft-touch chassis.",
            timestamp = "Yesterday",
            account = MessageAccount.WORK_MAIL,
            isUnread = false,
            isStarred = true,
            avatarColor = Color(0xFF4C4F78),
            attachments = listOf(
                AttachmentChip("Chamfer_Spec_Rev7.step", "6.1 MB")
            )
        ),
        MessageItem(
            id = "msg-6",
            senderName = "BBM Channels · Dev Group",
            senderAddress = "PIN: 2C119F04 (BBM Group)",
            recipients = "QNX UI Engineers (8 members)",
            subject = "Dark Slate Palette Contrast Verification",
            snippet = "Nadia: Checked #00A8E8 cyan legibility on #12151A detail panel — passes AAA...",
            body = "Nadia K.: Just ran the full luminance check on the updated #12151A detail pane paired with #00A8E8 PlayBook Cyan accents and #F4F7FA bright text. Everything passes high-glare cabin testing.\n\nRaj P.: Awesome. Pushing the updated token sheet to the design-system repo now.",
            timestamp = "Yesterday",
            account = MessageAccount.SOCIAL_BBM,
            isUnread = false,
            isStarred = false,
            avatarColor = Color(0xFF8C4B27),
            threadHistory = listOf(
                ThreadEntry(
                    id = "t-6a",
                    senderName = "Raj Patel",
                    senderAddress = "PIN: 2B70A311",
                    timestamp = "Yesterday, 1:15 PM",
                    body = "Can someone verify the 1dp specular bevel line at 28% alpha on hardware?"
                )
            )
        ),
        MessageItem(
            id = "msg-7",
            senderName = "Robert Gallagher",
            senderAddress = "r.gallagher@meridian-capital.com",
            recipients = "Alex Mercer, Finance Ops",
            subject = "Q4 Hardware Procurement & Forecast Deck",
            snippet = "Updated BOM projections attached for review prior to Thursday's steering committee...",
            body = "Alex,\n\nAttached is the revised Q4 component forecast reflecting the updated IPS display panel tiering. Margin improvement sits at +3.4% across the 64GB Wi-Fi SKU.\n\nPlease flag any engineering tooling adjustments before Wednesday 17:00 so finance can lock the board deck.",
            timestamp = "Oct 14",
            account = MessageAccount.WORK_MAIL,
            isUnread = false,
            isStarred = false,
            avatarColor = Color(0xFF3E5C6E),
            attachments = listOf(
                AttachmentChip("Q4_BOM_Forecast_v3.xlsx", "1.1 MB")
            )
        ),
        MessageItem(
            id = "msg-8",
            senderName = "Daniel Mercer",
            senderAddress = "dan.mercer@qnxmail.net",
            recipients = "Alex Mercer",
            subject = "Classic Espresso Grinder Restored",
            snippet = "Replaced the burrs and polished the brass hopper — stopping by Sunday afternoon...",
            body = "Hey bro,\n\nFinished rebuilding the vintage Mazzer grinder — fresh 64mm flat steel burrs are aligned and dialed in. Bringing a bag of Ethiopian single-origin beans over on Sunday afternoon so we can pull a few test shots.\n\nLet me know if you need anything from the hardware store before then.",
            timestamp = "Oct 13",
            account = MessageAccount.PERSONAL,
            isUnread = false,
            isStarred = false,
            avatarColor = Color(0xFF2E6F5E)
        ),
        MessageItem(
            id = "msg-9",
            senderName = "Hannah Okafor",
            senderAddress = "PIN: 2D09B882 (BBM)",
            recipients = "Alex Mercer",
            subject = "Audio Codec Latency Notes",
            snippet = "Confirmed 11ms round-trip over Bluetooth A2DP with the PlayBook stereo speakers...",
            body = "Quick heads-up on the stereo speaker acoustic profile: the front-facing chamber EQ curve is finalized and Bluetooth A2DP handoff is seamless when switching between Music and Video tabs.",
            timestamp = "Oct 12",
            account = MessageAccount.SOCIAL_BBM,
            isUnread = false,
            isStarred = false,
            avatarColor = Color(0xFF7D4B66)
        )
    )
}
