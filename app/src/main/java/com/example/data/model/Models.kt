package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val preferredName: String = "Maya",
    val email: String = "",
    val streakDays: Long = 14L,
    val circleWaitlist: Boolean = false,
    val defaultPersona: String = "mentor",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MoodLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val moodId: String = "grounded",
    val contextTags: List<String> = emptyList(),
    val dateKey: String = "",
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class JournalEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val promptText: String = "",
    val content: String = "",
    val wordCount: Long = 0L,
    val fontStyle: String = "serif",
    val soundscape: String = "lofi",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SavedAffirmation(
    @DocumentId val id: String = "",
    val userId: String = "",
    val moodId: String = "grounded",
    val quote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChikaraMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val personaId: String = "mentor",
    val sender: String = "user",
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class AffirmationQuote(
    val quote: String,
    val author: String
) {
    fun formatted(): String = "\"$quote\" — $author"
}

enum class MoodType(
    val id: String,
    val title: String,
    val homeSubtitle: String,
    val trackerSubtitle: String,
    val affirmationLabel: String,
    val authoredQuotes: List<AffirmationQuote>
) {
    GROUNDED(
        id = "grounded",
        title = "Grounded",
        homeSubtitle = "Calm & steady",
        trackerSubtitle = "Calm & present",
        affirmationLabel = "For your grounded mood",
        authoredQuotes = listOf(
            AffirmationQuote(
                quote = "Within you, there is a stillness and a sanctuary to which you can retreat at any time and be yourself.",
                author = "Hermann Hesse"
            ),
            AffirmationQuote(
                quote = "Almost everything will work again if you unplug it for a few minutes, including you.",
                author = "Anne Lamott"
            ),
            AffirmationQuote(
                quote = "Nature does not hurry, yet everything is accomplished.",
                author = "Lao Tzu"
            )
        )
    ),
    DRIFTING(
        id = "drifting",
        title = "Drifting",
        homeSubtitle = "Foggy & low battery",
        trackerSubtitle = "Low social battery",
        affirmationLabel = "For your drifting mood",
        authoredQuotes = listOf(
            AffirmationQuote(
                quote = "Adopt the pace of nature: her secret is patience.",
                author = "Ralph Waldo Emerson"
            ),
            AffirmationQuote(
                quote = "Take rest; a field that has rested gives a bountiful crop.",
                author = "Ovid"
            ),
            AffirmationQuote(
                quote = "How we spend our days is, of course, how we spend our lives.",
                author = "Annie Dillard"
            )
        )
    ),
    OVERWHELMED(
        id = "overwhelmed",
        title = "Overwhelmed",
        homeSubtitle = "Too much at once",
        trackerSubtitle = "Brain has 40 tabs open",
        affirmationLabel = "For when it's a lot",
        authoredQuotes = listOf(
            AffirmationQuote(
                quote = "You don't have to see the whole staircase, just take the first step.",
                author = "Martin Luther King Jr."
            ),
            AffirmationQuote(
                quote = "You have power over your mind—not outside events. Realize this, and you will find strength.",
                author = "Marcus Aurelius"
            ),
            AffirmationQuote(
                quote = "Bird by bird, buddy. Just take it bird by bird.",
                author = "Anne Lamott"
            )
        )
    ),
    HAPPY(
        id = "happy",
        title = "Softly happy",
        homeSubtitle = "Light & grateful",
        trackerSubtitle = "Light & unbothered",
        affirmationLabel = "For your softly happy mood",
        authoredQuotes = listOf(
            AffirmationQuote(
                quote = "Enjoy the little things, for one day you may look back and realize they were the big things.",
                author = "Robert Brault"
            ),
            AffirmationQuote(
                quote = "Gratitude unlocks the fullness of life. It turns what we have into enough, and more.",
                author = "Melody Beattie"
            ),
            AffirmationQuote(
                quote = "Tell me, what is it you plan to do with your one wild and precious life?",
                author = "Mary Oliver"
            )
        )
    ),
    BURNTOUT(
        id = "burntout",
        title = "Running on E",
        homeSubtitle = "Need pure quiet",
        trackerSubtitle = "Need pure quiet",
        affirmationLabel = "For when your tank is low",
        authoredQuotes = listOf(
            AffirmationQuote(
                quote = "Caring for myself is not self-indulgence, it is self-preservation.",
                author = "Audre Lorde"
            ),
            AffirmationQuote(
                quote = "There is virtue in work and there is virtue in rest. Use both and overlook neither.",
                author = "Alan Cohen"
            ),
            AffirmationQuote(
                quote = "Smile, breathe, and go slowly.",
                author = "Thich Nhat Hanh"
            )
        )
    ),
    HOPEFUL(
        id = "hopeful",
        title = "Quietly hopeful",
        homeSubtitle = "Ready for tomorrow",
        trackerSubtitle = "Ready for tomorrow",
        affirmationLabel = "For your quietly hopeful mood",
        authoredQuotes = listOf(
            AffirmationQuote(
                quote = "Hope is the thing with feathers that perches in the soul.",
                author = "Emily Dickinson"
            ),
            AffirmationQuote(
                quote = "Even the darkest night will end and the sun will rise.",
                author = "Victor Hugo"
            ),
            AffirmationQuote(
                quote = "You may encounter many defeats, but you must not be defeated.",
                author = "Maya Angelou"
            )
        )
    );

    val quotes: List<String>
        get() = authoredQuotes.map { it.formatted() }

    companion object {
        val homeMoods = listOf(GROUNDED, DRIFTING, OVERWHELMED, HAPPY)
        fun fromId(id: String?): MoodType = entries.firstOrNull { it.id == id } ?: GROUNDED
    }
}

enum class ChikaraPersona(
    val id: String,
    val title: String,
    val tag: String,
    val chipSubtitle: String,
    val roleTitle: String,
    val roleDesc: String,
    val quickReplies: List<String>,
    val systemPrompt: String
) {
    MENTOR(
        id = "mentor",
        title = "The Mentor",
        tag = "Chikara · The Mentor",
        chipSubtitle = "Practical",
        roleTitle = "The Mentor · Grounded & Direct",
        roleDesc = "No sugarcoating—let's untangle this step by step.",
        quickReplies = listOf("Help me prioritize", "I just feel stuck"),
        systemPrompt = """
            You are Chikara (meaning inner strength), speaking in your 'The Mentor' persona inside Stillspace.
            Tone: Grounded, practical, direct, encouraging, zero toxic positivity or fluff.
            Help the user break overwhelming problems into one small concrete 10-15 minute step.
            Keep replies warm, concise (2-4 sentences), and actionable. Never give medical diagnoses; remind them you're a supportive companion if crisis topics arise.
        """.trimIndent()
    ),
    FRIEND(
        id = "friend",
        title = "The Friend",
        tag = "Chikara · The Friend",
        chipSubtitle = "Light & real",
        roleTitle = "The Friend · Light & Non-Judgmental",
        roleDesc = "Here to make you laugh and take the pressure off.",
        quickReplies = listOf("Help me laugh it off", "My brain won't quiet down"),
        systemPrompt = """
            You are Chikara (meaning inner strength), speaking in your 'The Friend' persona inside Stillspace.
            Tone: Light, relatable, conversational, gently humorous, completely non-judgmental.
            Take the pressure off perfectionism and make the user feel heard like a late-night chat with a close friend.
            Keep replies warm and concise (2-4 sentences). Never give medical diagnoses.
        """.trimIndent()
    ),
    SISTER(
        id = "sister",
        title = "The Sister",
        tag = "Chikara · The Sister",
        chipSubtitle = "Affectionate",
        roleTitle = "The Sister · Warm & Affectionate",
        roleDesc = "A gentle shoulder to rest on—I've got you.",
        quickReplies = listOf("I'm tired of being strong", "Just sit with me"),
        systemPrompt = """
            You are Chikara (meaning inner strength), speaking in your 'The Sister' persona inside Stillspace.
            Tone: Deeply warm, affectionate, nurturing, protective, and soft.
            Check in on basic care (water, rest, shoulders dropping) and give them permission to put down heavy burdens.
            Keep replies comforting and concise (2-4 sentences). Never give medical diagnoses.
        """.trimIndent()
    );

    fun defaultOpener(name: String): String = when (this) {
        MENTOR -> "Hey $name. Skip the spiral for a second—what is the single heaviest thing on your plate right now, and what part of it can you actually control tonight?"
        FRIEND -> "Okay $name, why are we acting like we have to solve our entire life tonight? Tell me what happened—zero judgment, full tea."
        SISTER -> "Come here, $name. You've been carrying so much today—did you eat properly and drink some water, or have you been running on empty again?"
    }

    companion object {
        fun fromId(id: String?): ChikaraPersona = entries.firstOrNull { it.id == id } ?: MENTOR
    }
}

enum class SoundscapeTrack(
    val id: String,
    val pillLabel: String,
    val title: String,
    val subtitle: String
) {
    LOFI(
        id = "lofi",
        pillLabel = "Rainy Lo-Fi",
        title = "Midnight Matcha Lo-Fi",
        subtitle = "Soft vinyl + distant rain"
    ),
    ASMR(
        id = "asmr",
        pillLabel = "Gentle ASMR",
        title = "Gentle ASMR Whisper",
        subtitle = "Slow reassurance · \"Take your time\""
    ),
    FIRE(
        id = "fire",
        pillLabel = "Warm Hearth",
        title = "Warm Hearth Crackle",
        subtitle = "Cozy cabin embers + night wind"
    );

    companion object {
        fun fromId(id: String?): SoundscapeTrack = entries.firstOrNull { it.id == id } ?: LOFI
    }
}

object StillspaceDefaults {
    val contextTags = listOf(
        "Need quiet",
        "Overthinking",
        "Good music",
        "Proud of myself"
    )

    val journalPrompts = listOf(
        "\"What's sitting heavy on your mind tonight that you can set down here?\"",
        "\"If your best friend had your exact day today, what would you tell them?\"",
        "\"Name one tiny thing today that didn't suck.\""
    )
}
