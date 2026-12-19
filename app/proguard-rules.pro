# DTOs der Deck-API werden per kotlinx.serialization (Reflection-frei) gelesen; Namen für Fehlersuche erhalten.
-keepattributes *Annotation*, InnerClasses, Signature
-keepclassmembers class de.theo687.deck.data.remote.** { *; }
