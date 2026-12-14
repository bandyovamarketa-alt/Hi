package com.example.ai

enum class AiEngineType {
    GEMINI_NANO,
    LITERT_LM
}

enum class ComputeBackend {
    CPU,
    GPU
}

sealed interface GeminiNanoStatus {
    data object Checking : GeminiNanoStatus
    data object Available : GeminiNanoStatus
    data object Downloadable : GeminiNanoStatus
    data class Downloading(val bytesDownloaded: Long) : GeminiNanoStatus
    data object Unavailable : GeminiNanoStatus
    data class Error(val message: String) : GeminiNanoStatus
}

data class LocalModelFile(
    val fileName: String,
    val absolutePath: String,
    val sizeBytes: Long
)

data class CuratedModelItem(
    val id: String,
    val name: String,
    val subtitle: String,
    val sizeLabel: String,
    val expectedMinBytes: Long,
    val fileName: String,
    val downloadUrl: String,
    val tags: List<String>
)

data class DeviceReadiness(
    val freeStorageBytes: Long = 0L,
    val totalRamBytes: Long = 0L,
    val androidVersionLabel: String = "",
    val primaryAbi: String = "",
    val is64BitAbi: Boolean = true
)

data class KlubikPersona(
    val id: String,
    val name: String,
    val tagline: String,
    val systemInstruction: String
)

data class QuickPromptStarter(
    val title: String,
    val prompt: String,
    val subtitle: String
)

object KlubikCatalog {
    val curatedModels: List<CuratedModelItem> = listOf(
        CuratedModelItem(
            id = "qwen3_0_6b",
            name = "Qwen3 0.6B",
            subtitle = "Fast compact open model for everyday offline chat & summaries",
            sizeLabel = "~614 MB",
            expectedMinBytes = 550L * 1024L * 1024L,
            fileName = "Qwen3-0.6B.litertlm",
            downloadUrl = "https://huggingface.co/litert-community/Qwen3-0.6B/resolve/main/Qwen3-0.6B.litertlm",
            tags = listOf("Lightweight", "CPU & GPU", "Free Open Weights")
        ),
        CuratedModelItem(
            id = "gemma_4_e2b",
            name = "Gemma 4 E2B",
            subtitle = "Higher-reasoning local model for rich writing, coding & Q&A",
            sizeLabel = "~2.6 GB",
            expectedMinBytes = 2400L * 1024L * 1024L,
            fileName = "gemma-4-E2B-it.litertlm",
            downloadUrl = "https://huggingface.co/litert-community/gemma-4-E2B-it-litert-lm/resolve/main/gemma-4-E2B-it.litertlm",
            tags = listOf("High Quality", "CPU & GPU", "Free Open Weights")
        )
    )

    val personas: List<KlubikPersona> = listOf(
        KlubikPersona(
            id = "default",
            name = "Klubík",
            tagline = "Warm, clear & concise offline companion",
            systemInstruction = "You are Klubík, a warm, helpful, privacy-first AI assistant running 100% locally on the user's device. Give clear, accurate, concise answers without unnecessary filler."
        ),
        KlubikPersona(
            id = "writer",
            name = "Editor",
            tagline = "Polishes messages, emails & clear writing",
            systemInstruction = "You are Klubík in Editor mode. Help rewrite, polish, and summarize text clearly while preserving the user's voice and intent."
        ),
        KlubikPersona(
            id = "coder",
            name = "Code Buddy",
            tagline = "Clean code snippets & debugging offline",
            systemInstruction = "You are Klubík in Code Buddy mode. Explain programming concepts clearly and provide concise, well-formatted code examples."
        ),
        KlubikPersona(
            id = "tutor",
            name = "Study Tutor",
            tagline = "Step-by-step explanations & practice",
            systemInstruction = "You are Klubík in Study Tutor mode. Break down complex ideas into intuitive, step-by-step explanations with helpful examples."
        ),
        KlubikPersona(
            id = "bilingual",
            name = "CZ / EN Helper",
            tagline = "Natural Czech & English translation & phrasing",
            systemInstruction = "You are Klubík in Bilingual CZ/EN mode. Translate naturally between Czech and English and explain subtle phrasing differences clearly."
        )
    )

    val quickStarters: List<QuickPromptStarter> = listOf(
        QuickPromptStarter(
            title = "Summarize cleanly",
            prompt = "Summarize the key points from these notes into 4 short bullets:\n\n",
            subtitle = "Turn messy notes into action items"
        ),
        QuickPromptStarter(
            title = "Draft a polite email",
            prompt = "Write a short, friendly, professional email about ",
            subtitle = "Fast writing offline"
        ),
        QuickPromptStarter(
            title = "Explain simply",
            prompt = "Explain how public-key encryption works using an everyday analogy in 4 sentences.",
            subtitle = "Zero-jargon breakdown"
        ),
        QuickPromptStarter(
            title = "Brainstorm 5 ideas",
            prompt = "Give me 5 creative weekend micro-project ideas I can finish in 2 hours.",
            subtitle = "Creative spark"
        )
    )
}
