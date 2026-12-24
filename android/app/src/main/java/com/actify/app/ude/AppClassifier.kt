package com.actify.app.ude

object AppClassifier {
    fun classify(label: String, pkg: String): String {
        val s = (label + " " + pkg).lowercase()
        return when {
            listOf("game", "minecraft", "chess", "roblox", "pubg", "freefire", "clash", "mobilelegends").any(s::contains) -> "Games"
            listOf("youtube", "netflix", "tiktok", "video", "twitch").any(s::contains) -> "Video"
            listOf("spotify", "music", "soundcloud", "deezer", "audiomack").any(s::contains) -> "Music"
            listOf("instagram", "facebook", "snapchat", "reddit", "x.com", "twitter").any(s::contains) -> "Social"
            listOf("discord", "whatsapp", "telegram", "messenger", "signal").any(s::contains) -> "Communication"
            listOf("notion", "docs", "sheets", "office", "keep", "todo", "calendar").any(s::contains) -> "Productivity"
            listOf("chrome", "browser", "firefox", "brave", "opera").any(s::contains) -> "Browsing"
            else -> "Other"
        }
    }
}
