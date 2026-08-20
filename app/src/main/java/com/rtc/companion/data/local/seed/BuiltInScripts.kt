package com.rtc.companion.data.local.seed

import com.rtc.companion.data.local.entity.SocialScriptEntity

/**
 * Built-in [SocialScriptEntity]s seeded into the database on first creation.
 * These provide calm, step-by-step guidance for common anxiety-inducing situations
 * (Requirement 10.1). They are flagged [SocialScriptEntity.isBuiltIn] = true and are
 * not deletable through the caregiver UI.
 */
object BuiltInScripts {

    val all: List<SocialScriptEntity> = listOf(
        SocialScriptEntity(
            title = "Asking for help",
            isBuiltIn = true,
            steps = listOf(
                "Take one slow breath in and out.",
                "Find a calm adult or a person you trust.",
                "Wait until they are not busy, then say their name.",
                "Say: \"Can you help me, please?\"",
                "Tell them the one thing you need help with.",
                "Say \"thank you\" when they are done.",
            ),
        ),
        SocialScriptEntity(
            title = "Greeting someone",
            isBuiltIn = true,
            steps = listOf(
                "Look toward the person, or near their face.",
                "You can give a small wave.",
                "Say \"Hi\" or \"Hello\".",
                "If they ask how you are, you can say \"I'm okay, thank you.\"",
                "It is okay to keep it short.",
            ),
        ),
        SocialScriptEntity(
            title = "Joining a group",
            isBuiltIn = true,
            steps = listOf(
                "Stand near the group for a moment and watch.",
                "Wait for a pause in what they are doing.",
                "Say \"Hi, can I join you?\"",
                "If they say yes, find a spot and settle in.",
                "If it feels like too much, it is okay to step away and try later.",
            ),
        ),
        SocialScriptEntity(
            title = "When I feel overwhelmed",
            isBuiltIn = true,
            steps = listOf(
                "Notice the feeling. It will pass.",
                "Breathe in slowly for four counts.",
                "Breathe out slowly for four counts.",
                "Find a quieter spot if you can.",
                "Tell a trusted person \"I need a short break.\"",
                "Rest until your body feels calmer.",
            ),
        ),
        SocialScriptEntity(
            title = "Ending an activity",
            isBuiltIn = true,
            steps = listOf(
                "A change is coming soon. That is okay.",
                "Take one last look at what you are doing.",
                "Save or pause it if you need to.",
                "Say to yourself: \"I can come back to this later.\"",
                "Move gently to the next activity.",
            ),
        ),
    )
}
