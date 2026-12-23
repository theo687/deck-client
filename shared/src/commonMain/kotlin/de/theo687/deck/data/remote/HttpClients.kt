package de.theo687.deck.data.remote

import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpTimeout

/** Engine der Zielplattform: OkHttp auf Android, Darwin (NSURLSession) auf iOS. */
internal expect fun platformHttpClient(): HttpClient

/** Standard-Client für Deck-API und Login. Zeitlimits entsprechen dem bisherigen OkHttp-Verhalten, Downloads bleiben ohne Gesamtlimit. */
fun createDeckHttpClient(): HttpClient = platformHttpClient().config {
    install(HttpTimeout) {
        connectTimeoutMillis = 10_000
        socketTimeoutMillis = 30_000
    }
}
