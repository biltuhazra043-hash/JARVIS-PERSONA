# Jarvis AI - Personal Voice Assistant (Android)

Ek personal, self-hosted-brain-wala voice assistant jo tumhare Android phone par
"Hey Jarvis" wake word, deep male TTS voice, multiple AI providers (OpenRouter,
Ollama, ya koi bhi OpenAI-compatible API), Telegram bot, aur basic device
automation ke saath chalta hai.

## Features

- **Hey Jarvis wake word**: background me continuously sunta hai, wake phrase
  bolne par command leta hai (`voice/WakeWordService.kt`)
- **Deep male TTS voice**: on-device TextToSpeech engine, pitch/rate tuned
  for a deeper tone (`voice/TextToSpeechManager.kt`)
- **Default Assistant app**: Settings -> Digital assistant app me Jarvis
  select kar sakte ho, taaki assist gesture se bhi kaam kare
  (`voice/JarvisVoiceInteractionService.kt` + Session)
- **Multi-provider brain**: `ai/OpenRouterProvider.kt`,
  `ai/OllamaProvider.kt`, `ai/CustomOpenAiCompatProvider.kt` - ProviderManager
  is Settings screen se select hota hai, koi rebuild nahi chahiye model badalne
  ke liye. Naya provider add karna ho to bas `AiProvider` interface
  implement karo.
- **Memory ("brain")**: Room database me conversation history save hoti hai
  aur har naye message ke saath context ke taur par bheji jaati hai
  (`ai/JarvisBrain.kt`, `data/`)
- **Telegram bot**: apna bot token daalo, Jarvis wahi brain/memory use karke
  Telegram par bhi reply karega (`telegram/`)
- **Basic device automation**: app open karna, back/home/recents, volume,
  wifi/bluetooth/display settings kholna (`automation/`)

## Intentionally NOT included

SMS read/send, payment/UPI automation, aur WhatsApp auto-messaging jaanbujh kar
nahi banaye gaye hain - ye exact combination (SMS + Accessibility + payments)
banking-fraud malware ka common pattern hai, aur WhatsApp automation unke
Terms of Service ke against hai. Agar tumhe genuinely SMS-based OTP jaise
kaam chahiye, wo manually, per-case basis par socha jaana chahiye - is
project me generic/automatic nahi diya gaya.

## Setup

1. Project ko AndroidIDE / Android Studio me open karo, Gradle sync hone do.
2. Build karo (`Run -> assembleDebug` ya AndroidIDE me build button).
3. App install karke kholo, teeno tabs dikhenge: **Chat**, **Settings**,
   **Setup**.
4. **Settings** tab me:
   - Provider select karo (OpenRouter / Ollama / Custom)
   - OpenRouter ke liye [openrouter.ai/keys](https://openrouter.ai/keys) se
     API key lo
   - Ollama ke liye apne PC/server par `ollama serve` chalao aur uska LAN IP
     daalo (phone aur server same wifi par hone chahiye)
   - Telegram ke liye @BotFather se naya bot banao, token paste karo, apna
     chat id daalo (bot ko ek message bhejo, phir browser me
     `https://api.telegram.org/bot<token>/getUpdates` khol ke chat id dekho)
5. **Setup** tab me step-by-step buttons se wake-word listener aur Telegram
   bot start karo, Accessibility permission on karo, aur default assistant
   set karo.

## Build error aaye to

Agar Gradle build me error aaye, poora error log (build output) mujhe bhejo -
main usko diagnose karke fix kar dunga, jaisa humne Room/sqlite-jdbc wale
issue ke saath pehle kiya tha.
