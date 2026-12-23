package de.theo687.deck.data.auth

/** Sicherer Speicher für das App-Passwort: Android Keystore bzw. iOS-Schlüsselbund. */
interface CredentialStorage {
    fun load(): Credentials?
    fun save(credentials: Credentials)
    fun clear()
}
