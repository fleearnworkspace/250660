package com.example.domain.logic

import com.squareup.moshi.JsonClass
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

@JsonClass(generateAdapter = true)
data class QuizQuestion(
    val id: Int,
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val category: String
)

@JsonClass(generateAdapter = true)
data class DailyQuizState(
    val uid: String = "",
    val dateKey: String = "",
    val answeredCount: Int = 0,
    val correctCount: Int = 0,
    val lockedWrong: Boolean = false,
    val rewardClaimed: Boolean = false,
    val lastAttemptAtMs: Long = 0L
)

object QuizBank {
    const val DAILY_QUESTION_LIMIT = 5
    const val DAILY_REWARD_BDT = 0.50 // 50 Poisha
    private const val ANCHOR_DATE_KEY = "2026-11-27"
    private const val MS_PER_DAY = 86_400_000L

    private fun parseUtcEpochDay(dateKey: String): Long {
        return try {
            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
                isLenient = false
            }
            val millis = fmt.parse(dateKey)?.time ?: return 0L
            millis / MS_PER_DAY
        } catch (_: Exception) {
            0L
        }
    }

    /**
     * Unlocks 5 sequential questions per day identically for all users:
     * Day 0: Q1..Q5, Day 1: Q6..Q10, ..., Day 9: Q46..Q50, Day 10: loops back to Q1..Q5.
     */
    fun dailyQuestionsForDate(dateKey: String): List<QuizQuestion> {
        val totalBatches = (questions.size / DAILY_QUESTION_LIMIT).coerceAtLeast(1)
        val anchorDay = parseUtcEpochDay(ANCHOR_DATE_KEY)
        val currentDay = parseUtcEpochDay(dateKey)
        val dayIndex = (((currentDay - anchorDay) % totalBatches) + totalBatches).toInt() % totalBatches
        val startIdx = dayIndex * DAILY_QUESTION_LIMIT
        return questions.subList(startIdx, (startIdx + DAILY_QUESTION_LIMIT).coerceAtMost(questions.size))
    }

    val questions: List<QuizQuestion> = listOf(
        // Day 1 (Q1 - Q5)
        QuizQuestion(1, "বাংলাদেশের রাজধানী শহরের নাম কী?", listOf("চট্টগ্রাম", "ঢাকা", "সিলেট", "রাজশাহী"), 1, "বাংলাদেশ"),
        QuizQuestion(2, "বাংলাদেশের জাতীয় ফুল কোনটি?", listOf("গোলাপ", "শাপলা", "পদ্ম", "জবা"), 1, "বাংলাদেশ"),
        QuizQuestion(3, "বিশ্বের দীর্ঘতম প্রাকৃতিক সমুদ্রসৈকত কোনটি?", listOf("কুয়াকাটা", "কক্সবাজার", "সেন্টমার্টিন", "পতেঙ্গা"), 1, "বাংলাদেশ"),
        QuizQuestion(4, "বাংলাদেশের জাতীয় সংগীতের রচয়িতা কে?", listOf("কাজী নজরুল ইসলাম", "রবীন্দ্রনাথ ঠাকুর", "জসীমউদ্দীন", "সুকান্ত ভট্টাচার্য"), 1, "বাংলাদেশ"),
        QuizQuestion(5, "বাংলাদেশের জাতীয় পাখি কোনটি?", listOf("শালিক", "দোয়েল", "মাছরাঙা", "ময়না"), 1, "বাংলাদেশ"),

        // Day 2 (Q6 - Q10)
        QuizQuestion(6, "বাংলাদেশ কত সালে স্বাধীনতা অর্জন করে?", listOf("১৯৪৭", "১৯৫২", "১৯৭১", "১৯৭৫"), 2, "ইতিহাস"),
        QuizQuestion(7, "আন্তর্জাতিক মাতৃভাষা দিবস কবে পালিত হয়?", listOf("২৬ মার্চ", "২১ ফেব্রুয়ারি", "১৬ ডিসেম্বর", "১৪ এপ্রিল"), 1, "ইতিহাস"),
        QuizQuestion(8, "বাংলাদেশের দীর্ঘতম নদী কোনটি?", listOf("সুরমা", "মেঘনা", "বুড়িগঙ্গা", "গোমতী"), 1, "ভূগোল"),
        QuizQuestion(9, "সুন্দরবন বাংলাদেশের কোন বিভাগে প্রধানত অবস্থিত?", listOf("সিলেট", "খুলনা", "রংপুর", "ময়মনসিংহ"), 1, "ভূগোল"),
        QuizQuestion(10, "বাংলাদেশের মোট কয়টি বিভাগ রয়েছে?", listOf("৭টি", "৮টি", "৯টি", "১০টি"), 1, "বাংলাদেশ"),

        // Day 3 (Q11 - Q15)
        QuizQuestion(11, "পানির রাসায়নিক সংকেত কী?", listOf("O2", "H2O", "CO2", "NaCl"), 1, "বিজ্ঞান"),
        QuizQuestion(12, "সূর্যের সবচেয়ে কাছের গ্রহ কোনটি?", listOf("শুক্র", "বুধ", "মঙ্গল", "পৃথিবী"), 1, "বিজ্ঞান"),
        QuizQuestion(13, "মানবদেহে মোট কয়টি হাড় থাকে?", listOf("১৯৬টি", "২০৬টি", "২১৬টি", "২২৬টি"), 1, "বিজ্ঞান"),
        QuizQuestion(14, "কোন ভিটামিন সূর্যের আলো থেকে পাওয়া যায়?", listOf("ভিটামিন এ", "ভিটামিন সি", "ভিটামিন ডি", "ভিটামিন কে"), 2, "বিজ্ঞান"),
        QuizQuestion(15, "পৃথিবীর বায়ুমণ্ডলে সবচেয়ে বেশি কোন গ্যাস রয়েছে?", listOf("অক্সিজেন", "নাইট্রোজেন", "কার্বন ডাই অক্সাইড", "আর্গন"), 1, "বিজ্ঞান"),

        // Day 4 (Q16 - Q20)
        QuizQuestion(16, "সৌরজগতের সবচেয়ে বড় গ্রহ কোনটি?", listOf("শনি", "মঙ্গল", "বৃহস্পতি", "নেপচুন"), 2, "বিজ্ঞান"),
        QuizQuestion(17, "কোন গ্রহকে 'লাল গ্রহ' বলা হয়?", listOf("শুক্র", "মঙ্গল", "বুধ", "ইউরেনাস"), 1, "বিজ্ঞান"),
        QuizQuestion(18, "স্বাভাবিক চাপে পানি কত ডিগ্রি সেলসিয়াসে ফুটে?", listOf("৯০° সেলসিয়াস", "১০০° সেলসিয়াস", "১১০° সেলসিয়াস", "১২০° সেলসিয়াস"), 1, "বিজ্ঞান"),
        QuizQuestion(19, "মানবদেহের সবচেয়ে বড় অঙ্গ কোনটি?", listOf("ত্বক", "যকৃত", "মস্তিষ্ক", "হৃৎপিণ্ড"), 0, "বিজ্ঞান"),
        QuizQuestion(20, "প্রকৃতির সবচেয়ে কঠিন প্রাকৃতিক পদার্থ কোনটি?", listOf("সোনা", "লোহা", "হীরা", "রুপা"), 2, "বিজ্ঞান"),

        // Day 5 (Q21 - Q25)
        QuizQuestion(21, "CPU এর পূর্ণরূপ কী?", listOf("Central Processing Unit", "Computer Personal Unit", "Central Power Utility", "Core Program Unit"), 0, "প্রযুক্তি"),
        QuizQuestion(22, "১ বাইট সমান কত বিট?", listOf("৮ বিট", "৪ বিট", "১৬ বিট", "৩২ বিট"), 0, "প্রযুক্তি"),
        QuizQuestion(23, "ইন্টারনেটে নিরাপদ ওয়েব ঠিকানা কোন প্রোটোকল ব্যবহার করে?", listOf("HTTPS", "FTP", "SMTP", "POP3"), 0, "প্রযুক্তি"),
        QuizQuestion(24, "অ্যান্ড্রয়েড অ্যাপ প্যাকেজের ফাইল এক্সটেনশন কোনটি?", listOf(".exe", ".apk", ".pdf", ".mp3"), 1, "প্রযুক্তি"),
        QuizQuestion(25, "HTML মূলত কী তৈরিতে ব্যবহৃত হয়?", listOf("ওয়েব পেজের কাঠামো", "ভিডিও এডিটিং", "অডিও রেকর্ডিং", "প্রিন্টার ড্রাইভার"), 0, "প্রযুক্তি"),

        // Day 6 (Q26 - Q30)
        QuizQuestion(26, "RAM এর পূর্ণরূপ কী?", listOf("Read Access Memory", "Random Access Memory", "Run All Memory", "Rapid Action Memory"), 1, "প্রযুক্তি"),
        QuizQuestion(27, "১ কিলোবাইট সমান কত বাইট (বাইনারি)?", listOf("৫১২ বাইট", "১০০০ বাইট", "১০২৪ বাইট", "২০৪৮ বাইট"), 2, "প্রযুক্তি"),
        QuizQuestion(28, "কম্পিউটারে কপি করার কীবোর্ড শর্টকাট কোনটি?", listOf("Ctrl + V", "Ctrl + C", "Ctrl + X", "Ctrl + Z"), 1, "প্রযুক্তি"),
        QuizQuestion(29, "PDF এর পূর্ণরূপ কী?", listOf("Portable Document Format", "Public Data File", "Personal Digital Form", "Printed Document File"), 0, "প্রযুক্তি"),
        QuizQuestion(30, "বিশ্বব্যাপী জনপ্রিয় সার্চ ইঞ্জিন গুগলের মূল কোম্পানি কোনটি?", listOf("Meta", "Microsoft", "Alphabet", "Apple"), 2, "প্রযুক্তি"),

        // Day 7 (Q31 - Q35)
        QuizQuestion(31, "পৃথিবীর বৃহত্তম মহাদেশ কোনটি?", listOf("আফ্রিকা", "ইউরোপ", "এশিয়া", "উত্তর আমেরিকা"), 2, "ভূগোল"),
        QuizQuestion(32, "বিশ্বের গভীরতম ও বৃহত্তম মহাসাগর কোনটি?", listOf("ভারত মহাসাগর", "প্রশান্ত মহাসাগর", "আটলান্টিক মহাসাগর", "সুমেরু মহাসাগর"), 1, "ভূগোল"),
        QuizQuestion(33, "পৃথিবীর সর্বোচ্চ পর্বতশৃঙ্গ কোনটি?", listOf("কাঞ্চনজঙ্ঘা", "মাউন্ট এভারেস্ট", "কে-টু", "তাজিংডং"), 1, "ভূগোল"),
        QuizQuestion(34, "মিশরের রাজধানী কোন শহর?", listOf("আলেকজান্দ্রিয়া", "কায়রো", "রিয়াদ", "দোহা"), 1, "ভূগোল"),
        QuizQuestion(35, "জাপানের মুদ্রার নাম কী?", listOf("ইউয়ান", "ইয়েন", "ওন", "ডলার"), 1, "সাধারণ জ্ঞান"),

        // Day 8 (Q36 - Q40)
        QuizQuestion(36, "একটি ত্রিভুজের তিন কোণের সমষ্টি কত ডিগ্রি?", listOf("৯০°", "১৮০°", "২৭০°", "৩৬০°"), 1, "গণিত"),
        QuizQuestion(37, "সর্বনিম্ন মৌলিক সংখ্যা কোনটি?", listOf("১", "২", "৩", "৫"), 1, "গণিত"),
        QuizQuestion(38, "১ ঘণ্টায় কত সেকেন্ড থাকে?", listOf("৩৬০০ সেকেন্ড", "১৮০০ সেকেন্ড", "৬০০ সেকেন্ড", "৭২০০ সেকেন্ড"), 0, "গণিত"),
        QuizQuestion(39, "১২ এর বর্গমূল ও ১৫ × ৪ এর যোগফল: (১২ × ১২) কত?", listOf("১২০", "১৪৪", "১৫৬", "১৬৮"), 1, "গণিত"),
        QuizQuestion(40, "একটি বৃত্তের পরিধি নির্ণয়ের সূত্র কোনটি?", listOf("πr²", "2πr", "4πr", "πd²"), 1, "গণিত"),

        // Day 9 (Q41 - Q45)
        QuizQuestion(41, "বাংলা সাহিত্যের বিদ্রোহী কবি কাকে বলা হয়?", listOf("কাজী নজরুল ইসলাম", "রবীন্দ্রনাথ ঠাকুর", "মাইকেল মধুসূদন দত্ত", "জীবনানন্দ দাশ"), 0, "সাহিত্য"),
        QuizQuestion(42, "বাংলাদেশের জাতীয় ফল কোনটি?", listOf("কাঁঠাল", "আম", "লিচু", "কলা"), 0, "বাংলাদেশ"),
        QuizQuestion(43, "বাংলাদেশের জাতীয় মাছ কোনটি?", listOf("ইলিশ", "রুই", "কাতলা", "পাঙ্গাশ"), 0, "বাংলাদেশ"),
        QuizQuestion(44, "পদ্মা সেতুর দৈর্ঘ্য কত কিলোমিটার?", listOf("৬.১৫ কিমি", "৪.৮ কিমি", "৫.৫ কিমি", "৭.২ কিমি"), 0, "বাংলাদেশ"),
        QuizQuestion(45, "জাতীয় স্মৃতিসৌধ কোথায় অবস্থিত?", listOf("সাভার", "গাজীপুর", "নারায়ণগঞ্জ", "কুমিল্লা"), 0, "বাংলাদেশ"),

        // Day 10 (Q46 - Q50)
        QuizQuestion(46, "একটি ক্রিকেট দলের মাঠে মোট কতজন খেলোয়াড় খেলে?", listOf("৯ জন", "১১ জন", "১০ জন", "১২ জন"), 1, "খেলাধুলা"),
        QuizQuestion(47, "অলিম্পিক পতাকায় কয়টি বৃত্ত থাকে?", listOf("৫টি", "৪টি", "৬টি", "৭টি"), 0, "খেলাধুলা"),
        QuizQuestion(48, "বাংলাদেশের মুদ্রার নাম কী?", listOf("রুপি", "টাকা", "দিনার", "রিয়াল"), 1, "সাধারণ জ্ঞান"),
        QuizQuestion(49, "উদ্ভিদ সালোকসংশ্লেষণ প্রক্রিয়ায় কোন গ্যাস গ্রহণ করে?", listOf("কার্বন ডাই অক্সাইড", "অক্সিজেন", "হাইড্রোজেন", "নাইট্রোজেন"), 0, "বিজ্ঞান"),
        QuizQuestion(50, "১ বছরে সাধারণত কত দিন থাকে?", listOf("৩৬৫ দিন", "৩৬০ দিন", "৩৫৫ দিন", "৩৬৮ দিন"), 0, "সাধারণ জ্ঞান")
    )
}
