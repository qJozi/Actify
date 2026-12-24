# Actify 1.0.5

- Added a persistent default gaming platform preference: PlayStation, Xbox, Nintendo, PC, Android, iOS, Steam Deck, and Medal.
- Discord Rich Presence now uses “Playing on [platform]” as the details line for apps classified as Games; non-game apps retain their actual category.
- Improved package-aware app classification so known media, social, communication, browser, productivity, and game apps are categorized by package identity before fuzzy label matching.
- Platform preference is stored in Android DataStore and restored in Settings.
- Platform icon image references are Flaticon CDN assets with graceful fallback behavior. Check each asset's Flaticon license/attribution requirements before public distribution.
