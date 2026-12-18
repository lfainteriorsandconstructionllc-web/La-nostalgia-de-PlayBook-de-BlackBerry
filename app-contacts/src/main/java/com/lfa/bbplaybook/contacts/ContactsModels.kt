package com.lfa.bbplaybook.contacts

import androidx.compose.ui.graphics.Color

enum class ContactGroupFilter(val label: String) {
    ALL("All"),
    FAVORITES("Favorites"),
    WORK("Work")
}

enum class ContactCategory(val label: String, val badgeColor: Color) {
    WORK("Work", Color(0xFF1E7CC8)),
    PERSONAL("Personal", Color(0xFF1E8A4C))
}

enum class CommChannel(val label: String, val accent: Color) {
    CALL("Call", Color(0xFF1E8A4C)),
    EMAIL("Email", Color(0xFF1E7CC8)),
    MESSAGE("BBM / Message", Color(0xFFD97214))
}

data class CommLogEntry(
    val id: String,
    val channel: CommChannel,
    val direction: String,
    val summary: String,
    val timestamp: String
)

data class ContactItem(
    val id: String,
    val fullName: String,
    val jobTitle: String,
    val company: String,
    val department: String,
    val mobilePhone: String,
    val workPhone: String,
    val email: String,
    val bbmPin: String,
    val officeAddress: String,
    val notes: String,
    val category: ContactCategory,
    val isFavorite: Boolean,
    val avatarColor: Color,
    val recentCommunications: List<CommLogEntry> = emptyList()
) {
    val sortLetter: Char
        get() {
            val ch = fullName.trim().firstOrNull()?.uppercaseChar() ?: '#'
            return if (ch in 'A'..'Z') ch else '#'
        }
}

fun contactInitials(name: String): String {
    val parts = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    return when {
        parts.isEmpty() -> "?"
        parts.size == 1 -> parts.first().take(2).uppercase()
        else -> "${parts.first().first()}${parts.last().first()}".uppercase()
    }
}

private val AvatarPalette = listOf(
    Color(0xFF1F6E9C),
    Color(0xFF2E6B5E),
    Color(0xFF8C5320),
    Color(0xFF47557D),
    Color(0xFF6E3F5E),
    Color(0xFF2D5973),
    Color(0xFF53693A),
    Color(0xFF7A4435)
)

fun avatarColorForName(name: String): Color {
    if (name.isBlank()) return AvatarPalette.first()
    val hash = name.fold(0) { acc, c -> acc * 31 + c.code }
    return AvatarPalette[kotlin.math.abs(hash) % AvatarPalette.size]
}

object PlayBookSampleContacts {
    fun initialContacts(): List<ContactItem> = listOf(
        ContactItem(
            id = "c-1",
            fullName = "Amara Al-Mansoor",
            jobTitle = "Director of Enterprise Security",
            company = "RIM Enterprise Systems",
            department = "BES Cryptography & Compliance",
            mobilePhone = "+1 (519) 555-0114",
            workPhone = "+1 (519) 555-8200 x412",
            email = "a.almansoor@rim-enterprise.com",
            bbmPin = "2A4F91C0",
            officeAddress = "295 Phillip St, Building B, Suite 410, Waterloo, ON",
            notes = "Lead contact for FIPS 140-2 certification and BES 10 mobile device management policies.",
            category = ContactCategory.WORK,
            isFavorite = true,
            avatarColor = Color(0xFF1F6E9C),
            recentCommunications = listOf(
                CommLogEntry("l-1", CommChannel.EMAIL, "Incoming", "BES 10 TLS 1.2 audit sign-off attached", "Today, 9:40 AM"),
                CommLogEntry("l-2", CommChannel.CALL, "Outgoing · 14m", "Key exchange review for PlayBook Bridge", "Yesterday, 3:15 PM"),
                CommLogEntry("l-3", CommChannel.MESSAGE, "BBM Read", "Confirmed meeting room B for security briefing", "Oct 14")
            )
        ),
        ContactItem(
            id = "c-2",
            fullName = "Benjamin Brooks",
            jobTitle = "Senior RF Hardware Architect",
            company = "NorthStar Silicon Labs",
            department = "Wireless & Antenna Engineering",
            mobilePhone = "+1 (416) 555-0192",
            workPhone = "+1 (416) 555-4410",
            email = "b.brooks@northstarsilicon.ca",
            bbmPin = "2B108E33",
            officeAddress = "180 Bloor St W, Floor 12, Toronto, ON",
            notes = "Co-designed dual-band Wi-Fi MIMO antenna layout for the 7-inch PlayBook bezel.",
            category = ContactCategory.WORK,
            isFavorite = false,
            avatarColor = Color(0xFF3A5A78),
            recentCommunications = listOf(
                CommLogEntry("l-4", CommChannel.CALL, "Incoming · 8m", "5GHz throughput test telemetry in chamber 3", "Oct 14"),
                CommLogEntry("l-5", CommChannel.EMAIL, "Outgoing", "Sent updated chassis CAD clearance sheet", "Oct 12")
            )
        ),
        ContactItem(
            id = "c-3",
            fullName = "Claire Beaumont",
            jobTitle = "Principal Architectural Designer",
            company = "Atelier North Studio",
            department = "Residential & Timber Design",
            mobilePhone = "+1 (514) 555-0167",
            workPhone = "+1 (514) 555-7390",
            email = "claire.beaumont@atelier-north.ca",
            bbmPin = "2C89D4A1",
            officeAddress = "412 Rue Saint-Pierre, Suite 302, Montreal, QC",
            notes = "Weekend Montreal trip coordinator. Prefers BBM or email during studio hours.",
            category = ContactCategory.PERSONAL,
            isFavorite = true,
            avatarColor = Color(0xFF237A57),
            recentCommunications = listOf(
                CommLogEntry("l-6", CommChannel.EMAIL, "Incoming", "Weekend Flight Itinerary & Hotel Confirmation", "Today, 9:28 AM"),
                CommLogEntry("l-7", CommChannel.MESSAGE, "BBM Read", "Dinner table confirmed at 8:15 PM", "Yesterday, 7:52 PM")
            )
        ),
        ContactItem(
            id = "c-4",
            fullName = "David Chen",
            jobTitle = "Principal Security Auditor",
            company = "RIM Enterprise Systems",
            department = "Platform Assurance",
            mobilePhone = "+1 (519) 555-0133",
            workPhone = "+1 (519) 555-8200 x298",
            email = "d.chen@rim-enterprise.com",
            bbmPin = "29D3B17E",
            officeAddress = "295 Phillip St, Building A, Suite 215, Waterloo, ON",
            notes = "Handles quarterly penetration tests, certificate pinning audits, and VPN profiles.",
            category = ContactCategory.WORK,
            isFavorite = false,
            avatarColor = Color(0xFF39557A),
            recentCommunications = listOf(
                CommLogEntry("l-8", CommChannel.EMAIL, "Incoming", "BES 10 Certificate Pinning Audit Complete", "Today, 8:54 AM"),
                CommLogEntry("l-9", CommChannel.MESSAGE, "BBM Delivered", "Thanks David, reviewing report before noon", "Today, 9:05 AM")
            )
        ),
        ContactItem(
            id = "c-5",
            fullName = "Daniel Mercer",
            jobTitle = "Master Machinist & Restorer",
            company = "Mercer Precision Workshop",
            department = "Custom Fabrication",
            mobilePhone = "+1 (519) 555-0188",
            workPhone = "+1 (519) 555-2211",
            email = "dan.mercer@qnxmail.net",
            bbmPin = "28F41C09",
            officeAddress = "84 King St S, Unit 5, Kitchener, ON",
            notes = "Brother. Restoring vintage espresso machinery and custom aluminum desk stands.",
            category = ContactCategory.PERSONAL,
            isFavorite = true,
            avatarColor = Color(0xFF2E6F5E),
            recentCommunications = listOf(
                CommLogEntry("l-10", CommChannel.EMAIL, "Incoming", "Classic Espresso Grinder Restored", "Oct 13"),
                CommLogEntry("l-11", CommChannel.CALL, "Outgoing · 22m", "Sunday afternoon plans & tools list", "Oct 11")
            )
        ),
        ContactItem(
            id = "c-6",
            fullName = "Elena Vance",
            jobTitle = "VP, Platform Engineering",
            company = "RIM Enterprise Systems",
            department = "QNX Tablet OS Division",
            mobilePhone = "+1 (519) 555-0148",
            workPhone = "+1 (519) 555-8200 x101",
            email = "e.vance@rim-enterprise.com",
            bbmPin = "2A00F8E4",
            officeAddress = "295 Phillip St, Executive Wing, Suite 500, Waterloo, ON",
            notes = "Executive sponsor for Tablet OS 2.1 release. Weekly 1:1 every Tuesday at 10:00 AM.",
            category = ContactCategory.WORK,
            isFavorite = true,
            avatarColor = Color(0xFF1F6E9C),
            recentCommunications = listOf(
                CommLogEntry("l-12", CommChannel.EMAIL, "Incoming", "PlayBook Tablet OS 2.1 QNX Release Sign-Off", "Today, 10:42 AM"),
                CommLogEntry("l-13", CommChannel.CALL, "Incoming · 19m", "60 FPS compositor readiness checkpoint", "Yesterday, 4:30 PM"),
                CommLogEntry("l-14", CommChannel.MESSAGE, "BBM Read", "Thermal soak passed across 18 units", "Yesterday, 4:02 PM")
            )
        ),
        ContactItem(
            id = "c-7",
            fullName = "Gabriel Morales",
            jobTitle = "Lead Embedded Kernel Engineer",
            company = "QNX Software Systems",
            department = "Neutrino Microkernel Core",
            mobilePhone = "+1 (613) 555-0174",
            workPhone = "+1 (613) 555-9040",
            email = "g.morales@qnx.com",
            bbmPin = "2C4410AB",
            officeAddress = "1001 Farrar Rd, Kanata, Ottawa, ON",
            notes = "Go-to engineer for IPC message passing latency and power-state suspend optimization.",
            category = ContactCategory.WORK,
            isFavorite = false,
            avatarColor = Color(0xFF5D4D7A),
            recentCommunications = listOf(
                CommLogEntry("l-15", CommChannel.EMAIL, "Outgoing", "Shared scheduler trace logs from build 2.1.0.1917", "Oct 13")
            )
        ),
        ContactItem(
            id = "c-8",
            fullName = "Hannah Okafor",
            jobTitle = "Acoustic Systems Lead",
            company = "RIM Enterprise Systems",
            department = "Audio & Multimedia Hardware",
            mobilePhone = "+1 (519) 555-0156",
            workPhone = "+1 (519) 555-8200 x355",
            email = "h.okafor@rim-enterprise.com",
            bbmPin = "2D09B882",
            officeAddress = "295 Phillip St, Acoustic Lab 2, Waterloo, ON",
            notes = "Oversees front-facing stereo speaker tuning and low-latency Bluetooth A2DP profiles.",
            category = ContactCategory.WORK,
            isFavorite = false,
            avatarColor = Color(0xFF7D4B66),
            recentCommunications = listOf(
                CommLogEntry("l-16", CommChannel.MESSAGE, "BBM Read", "Confirmed 11ms round-trip over Bluetooth A2DP", "Oct 12"),
                CommLogEntry("l-17", CommChannel.CALL, "Outgoing · 6m", "Stereo speaker chamber calibration check", "Oct 10")
            )
        ),
        ContactItem(
            id = "c-9",
            fullName = "Kenji Takahashi",
            jobTitle = "Display Optics Specialist",
            company = "Kyoto Glass & Photonics",
            department = "IPS Panel Integration",
            mobilePhone = "+81 90-5550-1823",
            workPhone = "+81 75-555-4410",
            email = "k.takahashi@kyotophotonics.jp",
            bbmPin = "2F913A07",
            officeAddress = "680 Karasuma-dori, Shimogyo Ward, Kyoto, Japan",
            notes = "Primary supplier contact for 1024x600 high-brightness matte/gloss display lamination.",
            category = ContactCategory.WORK,
            isFavorite = false,
            avatarColor = Color(0xFF2B607A),
            recentCommunications = listOf(
                CommLogEntry("l-18", CommChannel.EMAIL, "Incoming", "Anti-glare optical coating sample lot #44 shipped", "Oct 11")
            )
        ),
        ContactItem(
            id = "c-10",
            fullName = "Marcus Thorne",
            jobTitle = "Enterprise Solutions Architect",
            company = "RIM Enterprise Systems",
            department = "BlackBerry Bridge & Partner Ops",
            mobilePhone = "+1 (519) 555-0129",
            workPhone = "+1 (519) 555-8200 x244",
            email = "m.thorne@rim-enterprise.com",
            bbmPin = "29C4E10B",
            officeAddress = "295 Phillip St, Building C, Suite 118, Waterloo, ON",
            notes = "Runs executive customer briefings and live PlayBook + Z30 Bridge pairing demos.",
            category = ContactCategory.WORK,
            isFavorite = true,
            avatarColor = Color(0xFF9A541C),
            recentCommunications = listOf(
                CommLogEntry("l-19", CommChannel.MESSAGE, "BBM Incoming", "Moved Bridge demo to Boardroom B on floor 4", "Today, 10:15 AM"),
                CommLogEntry("l-20", CommChannel.CALL, "Outgoing · 11m", "HDMI output matrix check with Facilities", "Yesterday, 11:20 AM")
            )
        ),
        ContactItem(
            id = "c-11",
            fullName = "Nadia Kowalski",
            jobTitle = "Staff Human Interface Designer",
            company = "RIM Enterprise Systems",
            department = "Tablet OS Visual Design",
            mobilePhone = "+1 (519) 555-0161",
            workPhone = "+1 (519) 555-8200 x319",
            email = "n.kowalski@rim-enterprise.com",
            bbmPin = "2C119F04",
            officeAddress = "295 Phillip St, Design Studio 3, Waterloo, ON",
            notes = "Owns the PlayBook dark slate palette, specular 1dp bevel rules, and icon specifications.",
            category = ContactCategory.WORK,
            isFavorite = true,
            avatarColor = Color(0xFF3E6985),
            recentCommunications = listOf(
                CommLogEntry("l-21", CommChannel.MESSAGE, "BBM Group", "Verified #00A8E8 contrast on #12151A detail pane", "Yesterday"),
                CommLogEntry("l-22", CommChannel.EMAIL, "Outgoing", "Split-pane typography hierarchy review", "Oct 12")
            )
        ),
        ContactItem(
            id = "c-12",
            fullName = "Robert Gallagher",
            jobTitle = "Managing Director, Hardware Finance",
            company = "Meridian Capital Partners",
            department = "Supply Chain & BOM Strategy",
            mobilePhone = "+1 (416) 555-0145",
            workPhone = "+1 (416) 555-6800",
            email = "r.gallagher@meridian-capital.com",
            bbmPin = "2E72C190",
            officeAddress = "100 King St W, Suite 3800, Toronto, ON",
            notes = "Steering committee member for Q4 hardware procurement and SKU margin modeling.",
            category = ContactCategory.WORK,
            isFavorite = false,
            avatarColor = Color(0xFF3E5C6E),
            recentCommunications = listOf(
                CommLogEntry("l-23", CommChannel.EMAIL, "Incoming", "Q4 Hardware Procurement & Forecast Deck", "Oct 14"),
                CommLogEntry("l-24", CommChannel.CALL, "Missed", "Follow-up on 64GB Wi-Fi BOM estimate", "Oct 13")
            )
        ),
        ContactItem(
            id = "c-13",
            fullName = "Sophia Lindqvist",
            jobTitle = "Head of Industrial Metallurgy",
            company = "Nordic Industrial Design AB",
            department = "Enclosure & CNC Finishing",
            mobilePhone = "+46 70-555-0199",
            workPhone = "+46 8-555-8820",
            email = "s.lindqvist@nordic-industrial.se",
            bbmPin = "2B55A812",
            officeAddress = "Sveavägen 44, 111 34 Stockholm, Sweden",
            notes = "Machined anodized titanium and slate-graphite bezel prototypes with 18° chamfer.",
            category = ContactCategory.WORK,
            isFavorite = true,
            avatarColor = Color(0xFF4C4F78),
            recentCommunications = listOf(
                CommLogEntry("l-25", CommChannel.EMAIL, "Incoming", "CNC Brushed Aluminum Bezel Samples Shipped", "Yesterday"),
                CommLogEntry("l-26", CommChannel.CALL, "Incoming · 16m", "Anodizing tolerance & soft-touch rear grip match", "Oct 11")
            )
        ),
        ContactItem(
            id = "c-14",
            fullName = "Victor Alvarez",
            jobTitle = "Private Aviation Concierge",
            company = "Executive Wings Toronto",
            department = "Charter & Logistics",
            mobilePhone = "+1 (905) 555-0177",
            workPhone = "+1 (905) 555-3100",
            email = "v.alvarez@execwings.ca",
            bbmPin = "2A980E55",
            officeAddress = "2450 Derry Rd E, Hangar 7, Mississauga, ON",
            notes = "24/7 dispatch for executive roadshows between Waterloo, Ottawa, and New York.",
            category = ContactCategory.PERSONAL,
            isFavorite = false,
            avatarColor = Color(0xFF6B5335),
            recentCommunications = listOf(
                CommLogEntry("l-27", CommChannel.CALL, "Outgoing · 4m", "Confirmed Ottawa shuttle window for Nov 2", "Oct 10")
            )
        )
    )
}
