package com.actify.app.ude

import android.content.pm.ApplicationInfo

object AppClassifier {
    fun classify(label: String, pkg: String, systemCategory: Int? = null): String {
        val fromSystem = when (systemCategory) {
            ApplicationInfo.CATEGORY_GAME -> "Games"
            ApplicationInfo.CATEGORY_AUDIO -> "Music"
            ApplicationInfo.CATEGORY_VIDEO -> "Video"
            ApplicationInfo.CATEGORY_IMAGE -> "Photography"
            ApplicationInfo.CATEGORY_SOCIAL -> "Social"
            ApplicationInfo.CATEGORY_NEWS -> "News"
            ApplicationInfo.CATEGORY_MAPS -> "Navigation"
            ApplicationInfo.CATEGORY_PRODUCTIVITY -> "Productivity"
            ApplicationInfo.CATEGORY_ACCESSIBILITY -> "Accessibility"
            else -> null
        }
        if (fromSystem != null) return fromSystem
        val p = pkg.lowercase()
        val s = (label + " " + pkg).lowercase()
        // Package identity is more reliable than a display name containing generic words.
        val exact = when {
            p.startsWith("com.spotify.") || p.contains("soundcloud") || p.contains("deezer") || p.contains("audiomack") || p.contains("music") -> "Music"
            p.contains("youtube") || p.contains("netflix") || p.contains("twitch") || p.contains("primevideo") || p.contains("disney") || p.contains("crunchyroll") -> "Video"
            p.contains("instagram") || p.contains("facebook") || p.contains("snapchat") || p.contains("reddit") || p.contains("tiktok") || p.contains("twitter") -> "Social"
            p.contains("discord") || p.contains("whatsapp") || p.contains("telegram") || p.contains("messenger") || p.contains("signal") -> "Communication"
            p.contains("chrome") || p.contains("firefox") || p.contains("brave") || p.contains("opera") || p.contains("browser") -> "Browsing"
            p.contains("minecraft") || p.contains("roblox") || p.contains("pubg") || p.contains("freefire") || p.contains("mobilelegends") || p.contains("supercell") || p.contains("chess") || p.contains("steam") || p.contains("epicgames") -> "Games"
            p.contains("notion") || p.contains("docs") || p.contains("sheets") || p.contains("office") || p.contains("keep") || p.contains("todo") || p.contains("calendar") || p.contains("slack") -> "Productivity"
            else -> null
        }
        if (exact != null) return exact
        return when {
            listOf("game", "gaming", "minecraft", "chess", "roblox", "pubg", "free fire", "clash", "legends").any(s::contains) -> "Games"
            listOf("video", "streaming", "player").any(s::contains) -> "Video"
            listOf("music", "audio", "podcast").any(s::contains) -> "Music"
            listOf("social", "community").any(s::contains) -> "Social"
            listOf("chat", "message", "call").any(s::contains) -> "Communication"
            listOf("document", "spreadsheet", "office", "notes", "calendar").any(s::contains) -> "Productivity"
            listOf("browser", "web").any(s::contains) -> "Browsing"
            else -> "Other"
        }
    }
}
