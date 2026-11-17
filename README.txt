1. Scarica spotify-app-remote-release-0.8.0.aar dall'SDK Android di Spotify
   (github.com/spotify/android-sdk) e mettilo in app/libs/
2. developer.spotify.com > Create app: redirect URI = gigadisco://callback,
   package = com.example.gigadisco + SHA1 della tua chiave (Android Studio > Gradle > signingReport),
   e abilita "Android SDK"
3. Incolla il Client ID in MainActivity.kt
4. Apri la cartella in Android Studio, installa. Serve l'app Spotify installata e un account Premium.
