package com.examcountdown.app

import android.os.Bundle
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.ComponentActivity
import androidx.core.view.WindowCompat
import androidx.compose.ui.platform.LocalView
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.NavHostController
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.examcountdown.app.data.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val Indigo = Color(0xFF5B5BD6)
private val Page = Color(0xFFEEF0FD)
private val Navy = Color(0xFF1E1E4B)
private val Muted = Color(0xFF7B7B9C)
private val PaletteArgb = listOf(
    0xFFE5484D.toInt(),
    0xFF5B5BD6.toInt(),
    0xFF30A46C.toInt(),
    0xFFF08A24.toInt(),
    0xFFB455D0.toInt()
)
private val ArabicText = mapOf(
    "Home" to "الرئيسية",
    "Subjects" to "المواد",
    "Plan" to "الخطة",
    "Progress" to "التقدم",
    "Settings" to "الإعدادات",
    "Notifications" to "الإشعارات",
    "Upcoming exams" to "الامتحانات القادمة",
    "Today's progress" to "تقدم اليوم",
    "Today's tasks" to "مهام اليوم",
    "No subjects yet" to "لا توجد مواد بعد",
    "+ Add subject" to "+ إضافة مادة",
    "Add subject" to "إضافة مادة",
    "Subjects" to "المواد",
    "Details" to "التفاصيل",
    "Edit" to "تعديل",
    "Delete" to "حذف",
    "Home" to "الرئيسية",
    "No study tasks for this day." to "لا توجد مهام دراسية لهذا اليوم.",
    "Re-plan now" to "إعادة التخطيط الآن",
    "Overall completion" to "الإنجاز الإجمالي",
    "Hours studied, last 7 days" to "ساعات الدراسة خلال آخر ٧ أيام",
    "By subject" to "حسب المادة",
    "Daily study hours" to "ساعات الدراسة اليومية",
    "Rest days" to "أيام الراحة",
    "Daily reminder time" to "وقت التذكير اليومي",
    "Exam alerts" to "تنبيهات الامتحانات",
    "Language" to "اللغة",
    "Theme" to "المظهر",
    "English" to "الإنجليزية",
    "Arabic" to "العربية",
    "Import schedule" to "استيراد الجدول",
    "Review imported schedule" to "مراجعة الجدول المستورد",
    "Parse and review" to "تحليل ومراجعة",
    "Complete study task?" to "إكمال المهمة الدراسية؟",
    "Actual hours (optional)" to "الساعات الفعلية (اختياري)",
    "Mark done" to "تحديد كمكتملة",
    "Cancel" to "إلغاء",
    "Save" to "حفظ",
    "Save topic" to "حفظ الموضوع",
    "Edit topic" to "تعديل الموضوع",
    "Edit topic details" to "تعديل تفاصيل الموضوع",
    "Missed tasks" to "المهام الفائتة",
    "Reschedule" to "إعادة الجدولة",
    "See today's plan" to "عرض خطة اليوم",
    "Notifications are enabled" to "الإشعارات مفعلة",
    "Open subjects" to "فتح المواد",
    "Skip" to "تخطي",
    "Back" to "رجوع",
    "Next" to "التالي",
    "Get started" to "ابدأ",
    "No tasks planned for today. Add a subject or re-plan from the Plan tab." to "لا توجد مهام لليوم. أضف مادة أو أعد التخطيط من تبويب الخطة.",
    "AI summary (optional)" to "ملخص ذكي (اختياري)",
    "Revision questions" to "أسئلة المراجعة",
    "Offline access" to "متاح دون اتصال",
    "Add a subject with its exam date to see your countdown and a study plan." to "أضف مادة وتاريخ امتحانها لمشاهدة العد التنازلي وخطة الدراسة.",
    "Saved on this device for offline viewing" to "محفوظ على هذا الجهاز للمشاهدة دون اتصال",
    "Everything else in the app works without internet." to "تعمل بقية ميزات التطبيق دون إنترنت.",
    "Past days are never changed. Only future tasks are re-planned." to "لا تتغير الأيام السابقة. يعاد تخطيط المهام المستقبلية فقط.",
    "Choose CSV, TXT, XLSX, PDF, or an image. Local OCR supports Latin text only and may miss timetable structure; AI vision is separate and requires a secure server. Review results before importing." to "اختر CSV أو TXT أو XLSX أو PDF أو صورة. يتعرف OCR المحلي على النص اللاتيني فقط وقد لا يكتشف بنية الجدول؛ تحليل الرؤية بالذكاء الاصطناعي منفصل ويتطلب خادمًا آمنًا. راجع النتائج قبل الاستيراد.",
    "Take photo" to "التقاط صورة",
    "From gallery" to "من المعرض",
    "From files" to "من الملفات",
    "Enter a positive number, or leave blank." to "أدخل رقمًا موجبًا أو اترك الحقل فارغًا.",
    "Could not parse schedule" to "تعذر تحليل الجدول",
    "No valid future exams and topics were detected. You can still add a row below." to "لم يتم العثور على امتحانات مستقبلية وموضوعات صالحة. يمكنك إضافة صف يدويًا.",
    "Use a future date and at least one topic with positive hours." to "استخدم تاريخًا مستقبليًا وموضوعًا واحدًا على الأقل بساعات موجبة.",
    "Correct every imported subject and topic before importing." to "صحح جميع المواد والموضوعات قبل الاستيراد.",
    "No valid entries to import." to "لا توجد بيانات صالحة للاستيراد.",
    "Could not read this file." to "تعذرت قراءة هذا الملف.",
    "Couldn't reach the AI service. Check your connection, then open a topic to try again." to "تعذر الاتصال بخدمة الذكاء الاصطناعي. تحقق من الاتصال ثم افتح موضوعًا للمحاولة مرة أخرى.",
    "No tasks planned for today. Add a subject or re-plan from the Plan tab." to "لا توجد مهام لليوم. أضف مادة أو أعد التخطيط من تبويب الخطة.",
    "Add a subject with its exam date to see your countdown and a study plan." to "أضف مادة وتاريخ امتحانها لمشاهدة العد التنازلي وخطة الدراسة.",
    "Past days are never changed. Only future tasks are re-planned." to "لا تتغير الأيام الماضية. يعاد تخطيط المهام القادمة فقط.",
    "Everything else in the app works without internet." to "تعمل بقية ميزات التطبيق دون اتصال بالإنترنت.",
    "Subjects and topics" to "المواد والموضوعات",
    "Subject name" to "اسم المادة",
    "Topic title" to "عنوان الموضوع",
    "Estimated hours" to "الساعات المقدرة",
    "Your subjects and countdowns will appear here." to "ستظهر المواد والعد التنازلي هنا.",
    "e.g. Database Systems" to "مثال: أنظمة قواعد البيانات",
    "Color" to "اللون",
    "Topics and estimated hours" to "الموضوعات والساعات المقدرة",
    "Save and generate plan" to "حفظ وإنشاء الخطة",
    "Save completion" to "حفظ الإنجاز",
    "Mark as done" to "تحديد كمكتمل",
    "View plan →" to "عرض الخطة ←",
    "View missed tasks" to "عرض المهام الفائتة",
    "Change file" to "تغيير الملف",
    "Choose schedule file" to "اختر ملف الجدول",
    "Exam date YYYY-MM-DD" to "تاريخ الامتحان YYYY-MM-DD",
    "Subject not found" to "لم يتم العثور على المادة",
    "Topic not found" to "لم يتم العثور على الموضوع",
    "No missed tasks" to "لا توجد مهام فائتة",
    "Review topic" to "مراجعة الموضوع",
    "Task rescheduled to the next available study day." to "تمت إعادة جدولة المهمة إلى يوم الدراسة المتاح التالي.",
    "No available study time before this exam." to "لا يوجد وقت دراسة متاح قبل هذا الامتحان.",
    "Tap to set reminder time" to "اضغط لضبط وقت التذكير",
    "System" to "النظام",
    "LIGHT" to "فاتح",
    "DARK" to "داكن",
    "Color" to "اللون",
    "Difficulty" to "الصعوبة",
    "days until exam" to "يومًا حتى الامتحان",
    "Days left" to "الأيام المتبقية",
    "Topics" to "الموضوعات",
    "OK" to "حسنًا",
    "Topic" to "الموضوع",
    "Add topic" to "إضافة موضوع",
    "Delete topic" to "حذف الموضوع",
    "Remove subject" to "إزالة المادة",
    "My study speed" to "سرعة دراستي",
    "Next" to "التالي",
    "Get started" to "ابدأ",
    "Choose schedule file" to "اختر ملف الجدول",
    "Notifications" to "الإشعارات",
    "AI summary" to "ملخص ذكي",
    "Import from file" to "استيراد من ملف",
    "Save and generate plan" to "حفظ وإنشاء الخطة",
    "Working…" to "جارٍ العمل…",
    "Summarize and create questions" to "لخص وأنشئ أسئلة",
    "Try again" to "حاول مجددًا",
    "Summary" to "الملخص",
    "Saved summaries are available from their topic pages when offline." to "الملخصات المحفوظة متاحة من صفحات الموضوعات دون اتصال.",
    "Tap to open the app" to "اضغط لفتح التطبيق",
    "Exam date YYYY-MM-DD" to "تاريخ الامتحان YYYY-MM-DD",
    "Topics, one per line: title, hours" to "الموضوعات، موضوع في كل سطر: العنوان، الساعات",
    "Add subject manually" to "إضافة مادة يدويًا",
    "Import and generate study plans" to "استيراد وإنشاء خطط الدراسة",
    "Importing…" to "جارٍ الاستيراد…",
    "Correct subject, future date and positive topic hours before importing." to "صحح اسم المادة والتاريخ المستقبلي وساعات الموضوع الموجبة قبل الاستيراد.",
    "Add topic" to "إضافة موضوع",
    "Remove topic" to "إزالة الموضوع",
    "Remove subject" to "إزالة المادة",
    "Delete topic?" to "حذف الموضوع؟",
    "Its associated study-task history will also be deleted. This cannot be undone." to "سيتم حذف سجل المهام المرتبط به. لا يمكن التراجع عن ذلك.",
    "Enter a title and positive hour estimate." to "أدخل عنوانًا وتقدير ساعات موجبًا.",
    "This topic no longer exists." to "هذا الموضوع لم يعد موجودًا.",
    "Daily study reminder" to "تذكير الدراسة اليومي",
    "3 days and 1 day before each exam" to "قبل كل امتحان بثلاثة أيام ويوم واحد",
    "Manage in Android settings" to "الإدارة من إعدادات أندرويد",
    "Open notification settings" to "فتح إعدادات الإشعارات",
    "Allow notifications" to "السماح بالإشعارات",
    "No valid entries to import." to "لا توجد بيانات صالحة للاستيراد.",
    "This cannot be undone." to "لا يمكن التراجع عن هذا الإجراء.",
    "Show onboarding" to "عرض التعريف الأولي",
    "Know your exam dates" to "تابع مواعيد امتحاناتك",
    "A plan that adjusts itself" to "خطة تتكيف تلقائيًا",
    "Set your study routine" to "اضبط روتين دراستك",
    "Add subjects and exam dates to see a countdown." to "أضف المواد ومواعيد الامتحانات لمتابعة العد التنازلي.",
    "Your schedule uses study time, difficulty and rest days." to "تستخدم الخطة وقت الدراسة ومستوى الصعوبة وأيام الراحة.",
    "Choose daily study time, rest days, reminder time and language. You can update these later." to "اختر وقت الدراسة اليومي وأيام الراحة والتذكير واللغة. يمكنك تعديلها لاحقًا.",
    "Review imported schedule" to "مراجعة الجدول المستورد",
    "Exam alerts (3 days, 1 day)" to "تنبيهات الامتحان (قبل ٣ أيام ويوم)",
    "Notifications are off. Enable them to receive study reminders and exam alerts." to "الإشعارات متوقفة. فعّلها لاستلام تذكيرات الدراسة وتنبيهات الامتحانات.",
    "Notifications are enabled" to "الإشعارات مفعلة",
    "Offline access" to "متاح دون اتصال",
    "Import from file" to "استيراد من ملف",
    "Difficulty" to "الصعوبة",
    "Remove topic" to "إزالة الموضوع",
    "No tasks planned for today. Add a subject or re-plan from the Plan tab." to "لا توجد مهام لليوم. أضف مادة أو أعد التخطيط من تبويب الخطة.",
    "Your plan was adjusted. Pending work from past days is marked as missed." to "تم تحديث خطتك. تم وضع مهام الأيام الماضية كمهام فائتة.",
    "Daily reminder time" to "وقت التذكير اليومي",
    "Hours" to "الساعات",
    "Pending" to "قيد الانتظار",
    "Done" to "مكتمل",
    "Study plan" to "خطة الدراسة",
    "Pending work from past days" to "مهام الأيام الماضية",
    "Schedule" to "الجدول",
    "Decrease" to "تقليل",
    "Increase" to "زيادة",
    "Sun" to "الأحد",
    "Mon" to "الاثنين",
    "Tue" to "الثلاثاء",
    "Wed" to "الأربعاء",
    "Thu" to "الخميس",
    "Fri" to "الجمعة",
    "Sat" to "السبت",
    "AM" to "ص",
    "PM" to "م",
    "Exam alerts (3 days, 1 day)" to "تنبيهات الامتحان (قبل ٣ أيام ويوم)",
    "Notifications are off. Enable them to receive study reminders and exam alerts." to "الإشعارات متوقفة. فعّلها لاستلام تذكيرات الدراسة وتنبيهات الامتحانات.",
    "Choose a schedule file" to "اختر ملف الجدول",
    "Importing…" to "جارٍ الاستيراد…",
    "Import and generate study plans" to "استيراد وإنشاء خطط الدراسة",
    "Correct subject, future date and positive topic hours before importing." to "صحح المادة والتاريخ المستقبلي وساعات الموضوع الموجبة قبل الاستيراد.",
    "Topics, one per line: title, hours" to "الموضوعات، واحد في كل سطر: العنوان، الساعات",
    "Enter a title and positive hour estimate." to "أدخل عنوانًا وتقدير ساعات موجبًا.",
    "Delete subject and all its topics…" to "حذف المادة وجميع موضوعاتها…",
    "Manage in Android settings" to "الإدارة من إعدادات أندرويد",
    "Open notification settings" to "فتح إعدادات الإشعارات",
    "Allow notifications" to "السماح بالإشعارات",
    "Reminder runs when today has pending study tasks." to "يعمل التذكير عندما توجد مهام دراسة معلقة اليوم.",
    "3 days and 1 day before each exam" to "قبل كل امتحان بثلاثة أيام ويوم واحد",
    "No available study time before this exam." to "لا يوجد وقت دراسة متاح قبل هذا الامتحان.",
    "Review topic" to "مراجعة الموضوع",
    "AI summary (optional)" to "ملخص ذكي (اختياري)",
    "Save completion" to "حفظ الإنجاز",
    "Mark as done" to "تحديد كمكتمل",
    "No valid future exams and topics were detected. You can still add a row below." to "لم يتم العثور على امتحانات وموضوعات مستقبلية صالحة. يمكنك إضافة صف أدناه.",
    "Correct every imported subject and topic before importing." to "صحح جميع المواد والموضوعات قبل الاستيراد.",
    "No valid entries to import." to "لا توجد بيانات صالحة للاستيراد.",
    "Could not read this file." to "تعذرت قراءة الملف.",
    "Select a schedule file first." to "اختر ملف جدول أولًا.",
    "Could not parse schedule" to "تعذر تحليل الجدول.",
    "This topic no longer exists." to "هذا الموضوع لم يعد موجودًا.",
    "The associated study history will also be deleted. This cannot be undone." to "سيتم حذف سجل الدراسة المرتبط. لا يمكن التراجع.",
    "Study plan" to "خطة الدراسة"
)

private fun isArabicLanguage(language: String?): Boolean =
    language == "ar" || (language == "system" && java.util.Locale.getDefault().language == "ar")

internal fun localized(value: String, arabic: Boolean): String {
    if (!arabic) return value
    ArabicText[value]?.let { return it }
    return when {
        value.startsWith("Welcome, ") -> value.replaceFirst("Welcome, ", "مرحبًا، ")
        value == "Welcome" -> "مرحبًا"
        value == "Class slots are saved, but study sessions are not assigned exact times and may overlap lectures." -> "تم حفظ أوقات المحاضرات، لكن جلسات الدراسة لا تُحدد بساعات دقيقة وقد تتعارض معها."
        value.startsWith("Scheduled for ") -> value.replaceFirst("Scheduled for ", "موعد التذكير: ")
        value.startsWith("Today: ") -> value.replaceFirst("Today: ", "مهام اليوم: ")
        value == "Your study plan is ready." -> "خطة الدراسة جاهزة."
        value == "Time for final revision." -> "حان وقت المراجعة النهائية."
        value == "Daily reminder time" -> "وقت التذكير اليومي"
        value == "Daily study reminder" -> "تذكير الدراسة اليومي"
        value == "Tap to set reminder time" -> "اضغط لضبط وقت التذكير"
        value == "Daily reminder is off" -> "التذكير اليومي متوقف"
        value == "Notify when there are pending tasks today." -> "أرسل تنبيهًا عند وجود مهام دراسة معلقة اليوم."
        value == "Study reminders" -> "تذكيرات الدراسة"
        value == "Settings" -> "الإعدادات"
        value == "Plan" -> "الخطة"
        value == "Progress" -> "التقدم"
        value == "Know your exam dates" -> "تابع مواعيد امتحاناتك"
        value == "A plan that adjusts itself" -> "خطة تتكيف تلقائيًا"
        value == "Set your study routine" -> "اضبط روتين دراستك"
        value == "Add subjects and exam dates to see a countdown." -> "أضف المواد ومواعيد الامتحانات لمتابعة العد التنازلي."
        value == "Your schedule uses study time, difficulty and rest days." -> "تستخدم الخطة وقت الدراسة ومستوى الصعوبة وأيام الراحة."
        value == "Choose daily study time, rest days, reminder time and language. You can update these later." -> "اختر وقت الدراسة اليومي وأيام الراحة والتذكير واللغة. يمكنك تعديلها لاحقًا."
        value.startsWith("Exam ") && value.contains(" · Difficulty ") -> value.replaceFirst(
            "Exam ",
            "الامتحان "
        ).replace(" · Difficulty ", " · الصعوبة ")

        value.startsWith("Difficulty · ") -> value.replaceFirst("Difficulty · ", "الصعوبة · ")
        value.startsWith("days left · ") -> value.replaceFirst("days left · ", "يومًا متبقيًا · ")
        value.endsWith(" h") && value.contains("Estimate ") -> value.replace(
            "Estimate ",
            "التقدير "
        ).replace(" h", " ساعة")

        value.startsWith("Today · ") -> value.replaceFirst("Today", "اليوم").replace(" h", " ساعة")
        value.matches(Regex("\\d+ of 3")) -> value.replace(" of ", " من ").replace("3", "٣")
        value.startsWith("Planned time: ") -> value.replaceFirst("Planned time: ", "الوقت المخطط: ")
            .replace(
                " hours. Add actual time to update your study estimate.",
                " ساعة. أدخل الوقت الفعلي لتحديث تقدير الدراسة."
            )

        value.startsWith("Total ") && value.endsWith(" h") -> value.replaceFirst(
            "Total ",
            "الإجمالي "
        ).replace(" h", " ساعة")

        value.startsWith("Learned from your completed topics ×") -> value.replaceFirst(
            "Learned from your completed topics ×",
            "تم التعلم من الموضوعات المكتملة ×"
        )

        value.startsWith("Reminder runs when today has pending study tasks.") -> "يعمل التذكير عندما توجد مهام دراسة معلقة اليوم."
        value.matches(Regex("\\d+ of \\d+ topics done · .+ h left")) -> value.replace(
            " of ",
            " من "
        ).replace(" topics done · ", " موضوعات مكتملة · ").replace(" h left", " ساعة متبقية")

        value.matches(Regex("\\d+ of \\d+ tasks · .+ of .+ hours")) -> value.replace(" of ", " من ")
            .replace(" tasks · ", " مهام · ").replace(" hours", " ساعة")

        value.matches(Regex("[A-Z]{3}")) -> mapOf(
            "MON" to "الاثنين",
            "TUE" to "الثلاثاء",
            "WED" to "الأربعاء",
            "THU" to "الخميس",
            "FRI" to "الجمعة",
            "SAT" to "السبت",
            "SUN" to "الأحد"
        )[value] ?: value

        value.startsWith("⚠ Not enough time for ") -> "⚠ لا يوجد وقت كافٍ لمادة ${
            value.removePrefix(
                "⚠ Not enough time for "
            ).substringBefore(".")
        }. زد ساعات الدراسة أو غيّر يوم الراحة."

        value.startsWith("Estimate ") && value.endsWith(" h") -> value.replaceFirst(
            "Estimate ",
            "التقدير "
        ).replace(" h", " ساعة")

        value.startsWith("Est. ") && value.contains(" · Actual ") -> value.replaceFirst(
            "Est. ",
            "المقدر "
        ).replace(" · Actual ", " · الفعلي ").replace(" h", " ساعة")

        value.startsWith("Est. ") && value.contains(" → plan ") -> value.replaceFirst(
            "Est. ",
            "المقدر "
        ).replace(" h → plan ", " ساعة → المخطط ").replace(" h ✨", " ساعة ✨")

        value.matches(Regex("\\d+ / 4,000 characters")) -> value.replace(" characters", " حرفًا")
        value == "Change file" -> "تغيير الملف"
        value == "Choose schedule file" -> "اختر ملف الجدول"
        value == "Importing…" -> "جارٍ الاستيراد…"
        value == "System" -> "النظام"
        value == "Light" -> "فاتح"
        value == "Dark" -> "داكن"
        value == "+ Add topic" -> "+ إضافة موضوع"
        value == "✨ Import from file" -> "✨ استيراد من ملف"
        value == "Paste chapter text here…" -> "الصق نص الفصل هنا…"
        value == "Its associated study-task history will also be deleted." -> "سيتم حذف سجل المهام الدراسية المرتبط به أيضًا."
        else -> value
    }
}

@Composable
private fun T(
    value: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontSize: androidx.compose.ui.unit.TextUnit = androidx.compose.ui.unit.TextUnit.Unspecified,
    fontWeight: FontWeight? = null
) {
    val direction = LocalLayoutDirection.current
    val rtl = direction == LayoutDirection.Rtl
    val inherited = LocalContentColor.current
    val resolvedColor = when {
        color == Color.Unspecified -> inherited
        color == Muted && inherited != MaterialTheme.colorScheme.onSurface -> inherited.copy(alpha = .76f)
        else -> color
    }
    Text(
        localizeDigits(localized(value, rtl), rtl),
        modifier = modifier,
        color = resolvedColor,
        fontSize = fontSize,
        fontWeight = fontWeight,
        textAlign = if (rtl) TextAlign.Right else TextAlign.Start
    )
}

internal fun localizeDigits(text: String, arabic: Boolean): String =
    if (arabic) text.map { if (it in '0'..'9') ('٠'.code + (it - '0')).toChar() else it }
        .joinToString("") else text

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun configureSystemBars(view: android.view.View, lightBackground: Boolean) {
    val window = view.context.findActivity()?.window ?: return
    window.statusBarColor = android.graphics.Color.TRANSPARENT
    window.navigationBarColor = android.graphics.Color.TRANSPARENT
    WindowCompat.getInsetsController(window, view).apply {
        isAppearanceLightStatusBars = lightBackground
        isAppearanceLightNavigationBars = lightBackground
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = true
            isAppearanceLightNavigationBars = true
        }
        setContent { ExamCountdownApp() }
    }
}

private val routes = listOf("home", "subjects", "plan", "progress", "settings")
private val routeLabels = listOf("Home", "Subjects", "Plan", "Progress", "Settings")
private val routeIcons = listOf(
    Icons.Default.Home,
    Icons.Default.MenuBook,
    Icons.Default.CalendarMonth,
    Icons.Default.BarChart,
    Icons.Default.Settings
)

@Composable
private fun ExamCountdownApp(vm: ExamViewModel = viewModel()) {
    val auth by vm.authentication.collectAsState()
    var recoveryCode by remember { mutableStateOf<String?>(null) }
    Box(Modifier.fillMaxSize()) {
        when (auth) {
            AuthenticationState.Loading -> Box(
                Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) { CircularProgressIndicator() }

            AuthenticationState.SignedOut -> AuthenticationScreen(
                vm,
                onRecoveryCode = { recoveryCode = it })

            is AuthenticationState.SignedIn -> AuthenticatedApp(vm)
        }
        recoveryCode?.let { code ->
            AlertDialog(
                onDismissRequest = {},
                title = { T("Save your recovery code") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        T("Keep this code somewhere private. It is the only way to reset your password for this offline account.")
                        SelectionContainer {
                            T(
                                code,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        val context = androidx.compose.ui.platform.LocalContext.current
                        OutlinedButton(onClick = {
                            val clipboard =
                                context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager; clipboard.setPrimaryClip(
                            android.content.ClipData.newPlainText(
                                "ExamCountdown recovery code",
                                code
                            )
                        )
                        }) { T("Copy code") }
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        recoveryCode = null; vm.confirmRecoverySaved()
                    }) { T("I saved this code") }
                }
            )
        }
    }
}

@Composable
private fun AuthenticationScreen(vm: ExamViewModel, onRecoveryCode: (String) -> Unit) {
    val authView = LocalView.current
    DisposableEffect(authView) {
        configureSystemBars(authView, lightBackground = true)
        onDispose { }
    }
    var page by remember { mutableStateOf("login") }
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmation by remember { mutableStateOf("") }
    var recovery by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var showConfirmation by remember { mutableStateOf(false) }
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Indigo,
            background = Page,
            surface = Color.White,
            onBackground = Navy,
            onSurface = Navy
        )
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Page), contentAlignment = Alignment.Center
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .widthIn(max = 480.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    Modifier
                        .size(64.dp)
                        .background(Indigo, RoundedCornerShape(20.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Timer,
                        null,
                        tint = Color.White,
                        modifier = Modifier.size(34.dp)
                    )
                }
                T("ExamCountdown", fontSize = 27.sp, fontWeight = FontWeight.Bold)
                T(
                    when (page) {
                        "register" -> "Create your account"; "forgot" -> "Reset your password"; else -> "Welcome back"
                    }, color = Muted
                )
                Card {
                    if (page == "register") {
                        OutlinedTextField(
                            name,
                            { name = it; error = "" },
                            label = { T("Full name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    OutlinedTextField(
                        email,
                        { email = it; error = "" },
                        label = { T("Email address") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        modifier = Modifier.fillMaxWidth()
                    )
                    when (page) {
                        "forgot" -> {
                            OutlinedTextField(
                                recovery,
                                { recovery = it; error = "" },
                                label = { T("Recovery code") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                password,
                                { password = it; error = "" },
                                label = { T("New password") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                trailingIcon = {
                                    TextButton(onClick = {
                                        showPassword = !showPassword
                                    }) { T(if (showPassword) "Hide" else "Show") }
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                confirmation,
                                { confirmation = it; error = "" },
                                label = { T("Confirm new password") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                visualTransformation = if (showConfirmation) VisualTransformation.None else PasswordVisualTransformation(),
                                trailingIcon = {
                                    TextButton(onClick = {
                                        showConfirmation = !showConfirmation
                                    }) { T(if (showConfirmation) "Hide" else "Show") }
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        else -> {
                            OutlinedTextField(
                                password,
                                { password = it; error = "" },
                                label = { T("Password") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                trailingIcon = {
                                    TextButton(onClick = {
                                        showPassword = !showPassword
                                    }) { T(if (showPassword) "Hide" else "Show") }
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                            if (page == "register") OutlinedTextField(
                                confirmation,
                                { confirmation = it; error = "" },
                                label = { T("Confirm password") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                visualTransformation = if (showConfirmation) VisualTransformation.None else PasswordVisualTransformation(),
                                trailingIcon = {
                                    TextButton(onClick = {
                                        showConfirmation = !showConfirmation
                                    }) { T(if (showConfirmation) "Hide" else "Show") }
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    if (page == "login") TextButton(
                        onClick = { page = "forgot"; error = "" },
                        modifier = Modifier.align(Alignment.End)
                    ) { T("Forgot password?") }
                    if (error.isNotBlank()) T(error, color = MaterialTheme.colorScheme.error)
                    Button(onClick = {
                        busy = true; error = ""
                        when (page) {
                            "register" -> vm.register(
                                name,
                                email,
                                password,
                                confirmation,
                                { error = it; busy = false },
                                { onRecoveryCode(it) })

                            "forgot" -> vm.resetPassword(
                                email,
                                recovery,
                                password,
                                confirmation,
                                { error = it; busy = false },
                                {
                                    busy = false; page = "login"; password = ""; confirmation =
                                    ""; recovery = ""
                                })

                            else -> vm.signIn(
                                email,
                                password,
                                { error = it; busy = false },
                                { busy = false })
                        }
                    }, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                        if (busy) CircularProgressIndicator(
                            Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = Color.White
                        )
                        else T(
                            when (page) {
                                "register" -> "Create account"; "forgot" -> "Reset password"; else -> "Log in"
                            }
                        )
                    }
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        T(
                            when (page) {
                                "register" -> "Already have an account?"; "forgot" -> "Remember your password?"; else -> "New to ExamCountdown?"
                            }, color = Muted
                        )
                        TextButton(onClick = {
                            page = if (page == "login") "register" else "login"; error = ""
                        }) {
                            T(
                                when (page) {
                                    "register" -> "Log in"; "forgot" -> "Log in"; else -> "Register"
                                }
                            )
                        }
                    }
                }
                T(
                    "Your study data stays on this device and is kept separate for each account.",
                    color = Muted,
                    fontSize = 12.sp
                )
            }
        }
    }
}

@Composable
private fun AuthenticatedApp(vm: ExamViewModel) {
    val data by vm.dashboard.collectAsState()
    val nav = rememberNavController()
    LaunchedEffect(data?.preferences?.onboardingComplete, nav) {
        if (data != null && data?.preferences?.onboardingComplete == false && nav.currentDestination?.route != "onboarding") nav.navigate(
            "onboarding"
        )
    }
    val systemDark = androidx.compose.foundation.isSystemInDarkTheme()
    val dark = when (data?.preferences?.theme) {
        "LIGHT" -> false
        "DARK" -> true
        else -> systemDark
    }
    val arabic = isArabicLanguage(data?.preferences?.language)
    val view = LocalView.current
    DisposableEffect(view, dark) {
        configureSystemBars(view, lightBackground = !dark)
        onDispose { }
    }
    CompositionLocalProvider(LocalLayoutDirection provides if (arabic) LayoutDirection.Rtl else LayoutDirection.Ltr) {
        MaterialTheme(
            colorScheme = if (dark) darkColorScheme(
                primary = Color(0xFF9A9AFF),
                background = Color(0xFF141426),
                surface = Color(0xFF202036)
            ) else lightColorScheme(
                primary = Indigo,
                background = Page,
                surface = Color.White,
                onBackground = Navy,
                onSurface = Navy
            )
        ) {
            val backStack by nav.currentBackStackEntryAsState()
            val current = backStack?.destination?.route.orEmpty().substringBefore('/')
            Scaffold(containerColor = MaterialTheme.colorScheme.background, bottomBar = {
                if (current in routes) NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                    val navLabels = if (arabic) listOf(
                        "الرئيسية",
                        "المواد",
                        "الخطة",
                        "التقدم",
                        "الإعدادات"
                    ) else routeLabels
                    routes.forEachIndexed { i, route ->
                        NavigationBarItem(
                            selected = route == current,
                            onClick = {
                                if (route != current) nav.navigate(route) {
                                    popUpTo("home") {
                                        inclusive = false
                                    }; launchSingleTop = true
                                }
                            },
                            icon = { Icon(routeIcons[i], navLabels[i]) },
                            label = { T(navLabels[i], fontSize = 10.sp) })
                    }
                }
            }) { padding ->
                NavHost(
                    navController = nav,
                    startDestination = "home",
                    modifier = Modifier.padding(padding)
                ) {
                    composable("home") { HomeScreen(data, nav, vm) }
                    composable("subjects") { SubjectsScreen(data, nav, vm) }
                    composable("plan") { PlanScreen(data, nav, vm) }
                    composable("progress") { ProgressScreen(data) }
                    composable("settings") { SettingsScreen(data, vm) }
                    composable("addSubject") {
                        SubjectEditorScreen(
                            null,
                            vm
                        ) { nav.popBackStack() }
                    }
                    composable(
                        "subject/{id}",
                        arguments = listOf(navArgument("id") { type = NavType.LongType })
                    ) { entry ->
                        SubjectDetailScreen(
                            data,
                            entry.arguments?.getLong("id") ?: -1,
                            nav,
                            vm
                        )
                    }
                    composable(
                        "editSubject/{id}",
                        arguments = listOf(navArgument("id") { type = NavType.LongType })
                    ) { entry ->
                        val subject =
                            data?.subjects?.firstOrNull { it.id == entry.arguments?.getLong("id") }
                        SubjectEditorScreen(subject, vm) { nav.popBackStack() }
                    }
                    composable(
                        "topic/{id}",
                        arguments = listOf(navArgument("id") { type = NavType.LongType })
                    ) { entry ->
                        TopicScreen(
                            data,
                            entry.arguments?.getLong("id") ?: -1,
                            vm,
                            nav
                        ) { nav.popBackStack() }
                    }
                    composable(
                        "editTopic/{id}",
                        arguments = listOf(navArgument("id") { type = NavType.LongType })
                    ) { entry ->
                        TopicEditorScreen(
                            data,
                            entry.arguments?.getLong("id") ?: -1,
                            vm
                        ) { nav.popBackStack() }
                    }
                    composable("import") {
                        ImportScheduleScreen(
                            nav,
                            data?.preferences?.language.orEmpty()
                        )
                    }
                    composable("review") {
                        ImportReviewScreen(
                            nav,
                            vm,
                            data?.preferences?.language.orEmpty()
                        )
                    }
                    composable("missed") { MissedTasksScreen(data, nav, vm) }
                    composable("notifications") { NotificationInfoScreen(vm) }
                    composable("aiError") { AiErrorScreen(nav) }
                    composable("onboarding") {
                        OnboardingScreen(vm) {
                            nav.popBackStack(
                                "home",
                                false
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Screen(
    title: String? = null,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit
) {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Column(
        modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (title != null || actions !== {}) Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) { title?.let { T(it, fontSize = 27.sp, fontWeight = FontWeight.Bold) }; actions() }
        content()
    }
}

@Composable
private fun subjectSurface(argb: Int): Color =
    Color(com.examcountdown.app.domain.SubjectColorRules.resolve(argb))

@Composable
private fun Card(
    containerColor: Color = MaterialTheme.colorScheme.surface,
    content: @Composable ColumnScope.() -> Unit
) {
    val subjectCard = containerColor != MaterialTheme.colorScheme.surface
    val contentColor =
        if (subjectCard) contrastingTextColor(containerColor) else MaterialTheme.colorScheme.onSurface
    CompositionLocalProvider(LocalContentColor provides contentColor) {
        Column(
            Modifier
                .fillMaxWidth()
                .background(containerColor, RoundedCornerShape(16.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            content = content
        )
    }
}

private fun contrastingTextColor(background: Color): Color {
    fun linear(channel: Float): Double {
        val value = channel.toDouble()
        return if (value <= 0.04045) value / 12.92 else Math.pow((value + 0.055) / 1.055, 2.4)
    }

    val luminance =
        (0.2126 * linear(background.red) + 0.7152 * linear(background.green) + 0.0722 * linear(
            background.blue
        )).toFloat()
    val whiteContrast = 1.05f / (luminance + .05f)
    val blackContrast = (luminance + .05f) / .05f
    return if (whiteContrast >= blackContrast) Color.White else Color(0xFF171727)
}

@Composable
private fun Header(text: String, secondary: String? = null) {
    Column {
        T(
            text,
            fontSize = 27.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        ); secondary?.let { T(it, color = Muted, fontSize = 13.sp) }
    }
}

@Composable
private fun Section(text: String) {
    T(
        text,
        fontSize = 17.sp,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onBackground
    )
}

@Composable
private fun Bar(value: Float, color: Color = Indigo) {
    LinearProgressIndicator(
        progress = { value.coerceIn(0f, 1f) },
        modifier = Modifier
            .fillMaxWidth()
            .height(7.dp),
        color = color,
        trackColor = Color(0xFFE3E3F5)
    )
}

private fun fmt(
    day: Long,
    arabic: Boolean = java.util.Locale.getDefault().language == "ar"
): String {
    val date = LocalDate.ofEpochDay(day)
    if (!arabic) return date.format(
        DateTimeFormatter.ofPattern(
            "MMM d, yyyy",
            java.util.Locale.getDefault()
        )
    )
    val months = listOf(
        "يناير",
        "فبراير",
        "مارس",
        "أبريل",
        "مايو",
        "يونيو",
        "يوليو",
        "أغسطس",
        "سبتمبر",
        "أكتوبر",
        "نوفمبر",
        "ديسمبر"
    )
    return "${date.dayOfMonth} ${months[date.monthValue - 1]} ${date.year}"
}

private fun left(day: Long) = (day - LocalDate.now().toEpochDay()).coerceAtLeast(0)

@Composable
private fun HomeScreen(data: DashboardData?, nav: NavHostController, vm: ExamViewModel) = Screen {
    val auth by vm.authentication.collectAsState()
    val fullName = (auth as? AuthenticationState.SignedIn)?.user?.fullName?.trim().orEmpty()
    Header(
        if (fullName.isBlank()) localized(
            "Welcome",
            isArabicLanguage(data?.preferences?.language)
        ) else localized("Welcome, $fullName", isArabicLanguage(data?.preferences?.language))
    )
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End
    ) {
        IconButton(onClick = { nav.navigate("notifications") }) {
            Icon(
                Icons.Default.NotificationsNone,
                null,
                tint = Indigo
            )
        }
    }
    val subjects = data?.subjects.orEmpty();
    val topics = data?.topics.orEmpty();
    val tasks = data?.tasks.orEmpty().filter { it.dateEpochDay == LocalDate.now().toEpochDay() }
    if (subjects.isEmpty()) {
        Spacer(Modifier.height(24.dp)); T("📚", fontSize = 54.sp)
        T("No subjects yet", fontSize = 23.sp, fontWeight = FontWeight.Bold)
        T("Add a subject with its exam date to see your countdown and a study plan.", color = Muted)
        Button(
            onClick = { nav.navigate("addSubject") },
            modifier = Modifier.fillMaxWidth()
        ) { T("+ Add subject") }
        OutlinedButton(
            onClick = { nav.navigate("import") },
            modifier = Modifier.fillMaxWidth()
        ) { T("✨ Import from file") }
        return@Screen
    }
    Section(localized("Upcoming exams", isArabicLanguage(data?.preferences?.language)))
    Row(
        Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        subjects.take(5).forEach { s ->
            Card(containerColor = subjectSurface(s.colorArgb)) {
                T(
                    s.name,
                    fontWeight = FontWeight.SemiBold
                ); T(
                "${left(s.examEpochDay)}",
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                color = subjectAccentColor(s.colorArgb)
            ); T(
                "days left · ${fmt(s.examEpochDay, isArabicLanguage(data?.preferences?.language))}",
                color = Muted
            ); s.examTime?.takeIf(String::isNotBlank)
                ?.let { T("Exam time · $it", color = Muted, fontSize = 12.sp) }
            }
        }
    }
    Section(localized("Today's progress", isArabicLanguage(data?.preferences?.language)))
    val done = tasks.count { it.status == "DONE" };
    val totalH = tasks.sumOf { it.plannedHours };
    val doneH = tasks.filter { it.status == "DONE" }.sumOf { it.actualHours ?: it.plannedHours }
    Card {
        T(
            "${if (tasks.isEmpty()) 0 else done * 100 / tasks.size}%",
            color = Indigo,
            fontSize = 25.sp,
            fontWeight = FontWeight.Bold
        ); Bar(if (tasks.isEmpty()) 0f else done.toFloat() / tasks.size); T(
        "$done of ${tasks.size} tasks · ${
            "%.1f".format(
                doneH
            )
        } of ${"%.1f".format(totalH)} hours", color = Muted
    )
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Section(
            localized("Today's tasks", isArabicLanguage(data?.preferences?.language))
        ); TextButton(onClick = { nav.navigate("plan") }) { T("View plan →") }
    }
    if (tasks.isEmpty()) Card {
        T(
            "No tasks planned for today. Add a subject or re-plan from the Plan tab.",
            color = Muted
        )
    }
    tasks.forEach { task ->
        val topic = topics.firstOrNull { it.id == task.topicId };
        val subject = subjects.firstOrNull { it.id == task.subjectId }; TaskCard(
        task,
        topic?.title ?: "Study session",
        subject?.name.orEmpty(),
        { nav.navigate("topic/${task.topicId}") },
        { vm.setDone(task, null) },
        subject?.colorArgb
    )
    }
}

@Composable
private fun SubjectsScreen(data: DashboardData?, nav: NavHostController, vm: ExamViewModel) =
    Screen(localized("Subjects", isArabicLanguage(data?.preferences?.language))) {
        val subjects = data?.subjects.orEmpty();
        val topics = data?.topics.orEmpty()
        if (subjects.isEmpty()) {
            Card { T("Your subjects and countdowns will appear here.", color = Muted) }
        }
        subjects.forEach { s ->
            val all = topics.filter { it.subjectId == s.id };
            val finished =
                all.count { it.isDone }; Card(containerColor = subjectSurface(s.colorArgb)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(12.dp)
                        .background(subjectAccentColor(s.colorArgb), CircleShape)
                ); Spacer(Modifier.width(10.dp)); Column(Modifier.weight(1f)) {
                T(
                    s.name,
                    fontWeight = FontWeight.Bold
                ); T(
                "Exam ${
                    fmt(
                        s.examEpochDay,
                        isArabicLanguage(data?.preferences?.language)
                    )
                }${s.examTime?.let { " · $it" }.orEmpty()} · Difficulty ${s.difficulty}/5",
                color = Muted,
                fontSize = 12.sp
            )
            }; T("${if (all.isEmpty()) 0 else finished * 100 / all.size}%", color = Indigo)
            }
            Bar(
                if (all.isEmpty()) 0f else finished.toFloat() / all.size,
                subjectAccentColor(s.colorArgb)
            )
            Row {
                TextButton(onClick = { nav.navigate("subject/${s.id}") }) { T("Details") }; TextButton(
                onClick = { nav.navigate("editSubject/${s.id}") }) { T("Edit") }; TextButton(onClick = {
                vm.deleteSubject(
                    s.id
                )
            }) {
                T(
                    "Delete",
                    color = Color.Red
                )
            }
            }
        }
        }
        OutlinedButton(
            onClick = { nav.navigate("import") },
            modifier = Modifier.fillMaxWidth()
        ) { T("✨ Import from file") }
        Button(
            onClick = { nav.navigate("addSubject") },
            modifier = Modifier.fillMaxWidth()
        ) { T("+ Add subject") }
    }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SubjectEditorScreen(subject: SubjectEntity?, vm: ExamViewModel, onSaved: () -> Unit) {
    val data by vm.dashboard.collectAsState()
    var name by remember(subject?.id) { mutableStateOf(subject?.name.orEmpty()) }
    var date by remember(subject?.id) {
        mutableStateOf(subject?.let { LocalDate.ofEpochDay(it.examEpochDay) } ?: LocalDate.now()
            .plusDays(30))
    }
    var difficulty by remember(subject?.id) { mutableIntStateOf(subject?.difficulty ?: 3) }
    var examTime by remember(subject?.id) { mutableStateOf(subject?.examTime.orEmpty()) }
    var classSchedule by remember(subject?.id) { mutableStateOf(subject?.classSchedule.orEmpty()) }
    var additionalInfo by remember(subject?.id) { mutableStateOf(subject?.additionalInfo.orEmpty()) }
    var colorArgb by remember(subject?.id) {
        mutableIntStateOf(subject?.let {
            com.examcountdown.app.domain.SubjectColorRules.resolve(
                it.colorArgb
            )
        } ?: PaletteArgb[1])
    }
    val existingTopics =
        data?.topics.orEmpty().filter { it.subjectId == subject?.id }.sortedBy { it.orderIndex }
    var rows by remember(
        subject?.id,
        existingTopics
    ) {
        mutableStateOf(existingTopics.map { TopicDraft(it.id, it.title, it.estimatedHours) }
            .ifEmpty { listOf(TopicDraft(null, "", 2.0)) })
    }
    var error by remember { mutableStateOf("") };
    var showDate by remember { mutableStateOf(false) }
    Screen {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onSaved) {
                Icon(
                    Icons.Default.ArrowBack,
                    null
                )
            }; T(
            if (subject == null) "Add subject" else "Edit subject",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold
        )
        }
        OutlinedTextField(
            name,
            { name = it },
            label = { T("Subject name") },
            placeholder = { T("e.g. Database Systems") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        OutlinedButton(
            onClick = { showDate = true },
            modifier = Modifier.fillMaxWidth()
        ) { T("📅 ${fmt(date.toEpochDay(), isArabicLanguage(data?.preferences?.language))}") }
        OutlinedTextField(
            examTime,
            { examTime = it },
            label = { T("Exam time (optional)") },
            placeholder = { T("e.g. 9:30 AM") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        OutlinedTextField(
            classSchedule,
            { classSchedule = it },
            label = { T("Class schedule (optional)") },
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            additionalInfo,
            { additionalInfo = it },
            label = { T("Additional timetable information") },
            modifier = Modifier.fillMaxWidth()
        )
        Section("Difficulty · $difficulty/5")
        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            (1..5).forEach {
                FilterChip(
                    it == difficulty,
                    { difficulty = it },
                    label = { T("$it") })
            }
        }
        Section("Color")
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            PaletteArgb.forEach { paletteArgb ->
                val selected = colorArgb == paletteArgb
                Box(
                    Modifier
                        .size(32.dp)
                        .background(Color(paletteArgb), CircleShape)
                        .clickable { colorArgb = paletteArgb },
                    contentAlignment = Alignment.Center
                ) {
                    if (selected) Icon(Icons.Default.Check, null, tint = Color.White)
                }
            }
        }
        Section("Topics and estimated hours")
        rows.forEachIndexed { i, row ->
            Card {
                OutlinedTextField(
                    row.title,
                    { input ->
                        rows = rows.toMutableList().also { it[i] = row.copy(title = input) }
                    },
                    label = { T("Topic title") },
                    modifier = Modifier.fillMaxWidth()
                ); Row(verticalAlignment = Alignment.CenterVertically) {
                T(
                    "Estimated hours",
                    Modifier.weight(1f)
                ); SmallStepper(
                row.estimatedHours,
                { delta ->
                    rows = rows.toMutableList().also {
                        it[i] =
                            row.copy(estimatedHours = (row.estimatedHours + delta).coerceAtLeast(.5))
                    }
                })
            }; if (rows.size > 1) TextButton(onClick = {
                rows = rows.filterIndexed { ix, _ -> ix != i }
            }) { T("Remove topic", color = Color.Red) }
            }
        }
        OutlinedButton(
            onClick = { rows = rows + TopicDraft(null, "", 2.0) },
            modifier = Modifier.fillMaxWidth()
        ) { T("+ Add topic") }
        if (error.isNotBlank()) T(error, color = Color.Red)
        Button(onClick = {
            vm.saveSubject(
                subject?.id,
                name,
                date,
                difficulty,
                colorArgb,
                rows,
                examTime,
                classSchedule,
                additionalInfo,
                onError = { error = it },
                onSuccess = onSaved
            )
        }, modifier = Modifier.fillMaxWidth()) { T("Save and generate plan") }
        if (subject != null) TextButton(onClick = { vm.deleteSubject(subject.id); onSaved() }) {
            T(
                "Delete subject and all its topics…",
                color = Color.Red
            )
        }
    }
    if (showDate) {
        val state =
            rememberDatePickerState(initialSelectedDateMillis = date.toEpochDay() * 86_400_000); DatePickerDialog(
            onDismissRequest = { showDate = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let {
                        date = LocalDate.ofEpochDay(it / 86_400_000)
                    }; showDate = false
                }) { T("OK") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showDate = false
                }) { T("Cancel") }
            }) { DatePicker(state) }
    }
}

@Composable
private fun SmallStepper(value: Double, onChange: (Double) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = { onChange(-.5) }) {
            Icon(
                Icons.Default.Remove,
                "Decrease"
            )
        }; T("${"%.1f".format(value)} h"); IconButton(onClick = { onChange(.5) }) {
        Icon(
            Icons.Default.Add,
            "Increase"
        )
    }
    }
}

@Composable
private fun SubjectDetailScreen(
    data: DashboardData?,
    id: Long,
    nav: NavHostController,
    vm: ExamViewModel
) {
    val subject = data?.subjects?.firstOrNull { it.id == id };
    val topics = data?.topics.orEmpty().filter { it.subjectId == id }.sortedBy { it.orderIndex }
    if (subject == null) {
        Screen { T("Subject not found") }; return
    }
    Screen {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { nav.popBackStack() }) {
                Icon(
                    Icons.Default.ArrowBack,
                    null
                )
            }; T(
            subject.name,
            fontSize = 23.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f)
        ); IconButton(onClick = { nav.navigate("editSubject/$id") }) {
            Icon(
                Icons.Default.Edit,
                null
            )
        }
        }
        Card(containerColor = subjectSurface(subject.colorArgb)) {
            T(
                "${left(subject.examEpochDay)}",
                color = subjectAccentColor(subject.colorArgb),
                fontSize = 40.sp,
                fontWeight = FontWeight.Bold
            ); T("days until exam", color = Muted); T(
            "${
                fmt(
                    subject.examEpochDay,
                    isArabicLanguage(data?.preferences?.language)
                )
            } · Difficulty ${subject.difficulty}/5", color = Muted
        ); subject.examTime?.takeIf(String::isNotBlank)?.let {
            T(
                "Exam time · $it",
                color = Muted
            )
        }; subject.classSchedule?.takeIf(String::isNotBlank)
            ?.let { T("Class schedule · $it", color = Muted) }; subject.additionalInfo?.takeIf(
            String::isNotBlank
        )?.let { T(it, color = Muted) };
            val classSlots = data?.lectureSlots.orEmpty()
                .filter { it.subjectId == subject.id }; if (classSlots.isNotEmpty()) T(
            "Recurring class slots: ${
                classSlots.joinToString {
                    "${it.dayOfWeek} ${it.startMinute / 60}:${
                        "%02d".format(
                            it.startMinute % 60
                        )
                    }–${it.endMinute / 60 % 24}:${"%02d".format(it.endMinute % 60)}"
                }
            }", color = Muted
        );
            val done = topics.count { it.isDone }; Bar(
            if (topics.isEmpty()) 0f else done.toFloat() / topics.size,
            subjectAccentColor(subject.colorArgb)
        ); T(
            "$done of ${topics.size} topics done · ${
                "%.1f".format(topics.filterNot { it.isDone }.sumOf { it.estimatedHours })
            } h left"
        )
        }
        Section("Topics")
        topics.forEach { t ->
            Card {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        t.isDone,
                        onCheckedChange = { vm.saveTopic(t.copy(isDone = it)) }); Column(
                    Modifier
                        .weight(
                            1f
                        )
                        .clickable { nav.navigate("topic/${t.id}") }) {
                    T(
                        t.title,
                        fontWeight = FontWeight.SemiBold
                    ); T(
                    if (t.isDone) "Est. ${t.estimatedHours} h · Actual ${t.actualHours ?: t.estimatedHours} h" else "Est. ${t.estimatedHours} h → plan ${
                        "%.1f".format(
                            t.estimatedHours * (data?.preferences?.speedRatio ?: 1.0)
                        )
                    } h ✨", color = Muted, fontSize = 12.sp
                )
                }; IconButton(onClick = { nav.navigate("topic/${t.id}") }) {
                    Icon(
                        Icons.Default.Edit,
                        "Edit topic"
                    )
                }
                }
            }
        }
        T(
            "Plan times use your speed ratio (×${"%.2f".format(data?.preferences?.speedRatio ?: 1.0)}).",
            color = Muted
        )
    }
}

@Composable
private fun TaskCard(
    task: StudyTaskEntity,
    title: String,
    subject: String,
    onOpen: () -> Unit,
    onDone: () -> Unit,
    subjectColor: Int? = null
) {
    Card(containerColor = subjectColor?.let { subjectSurface(it) }
        ?: MaterialTheme.colorScheme.surface) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(
                task.status == "DONE",
                { if (it && task.status != "DONE") onDone() }); Column(
            Modifier
                .weight(1f)
                .clickable(onClick = onOpen)
        ) {
            T(
                title,
                fontWeight = FontWeight.SemiBold
            ); T("$subject · ${task.plannedHours} h", color = Muted, fontSize = 12.sp)
        }; if (task.status == "PENDING" || task.status == "RESCHEDULED") IconButton(onClick = onDone) {
            Icon(
                Icons.Default.CheckCircleOutline,
                "Mark task done",
                tint = Indigo
            )
        } else T("Done", color = Color(0xFF30A46C))
        }
    }
}

@Composable
private fun PlanScreen(data: DashboardData?, nav: NavHostController, vm: ExamViewModel) {
    val replanState by vm.replanState.collectAsState()
    var selected by remember { mutableLongStateOf(LocalDate.now().toEpochDay()) }
    var pendingCompletion by remember { mutableStateOf<StudyTaskEntity?>(null) }
    var confirmReplan by remember { mutableStateOf(false) }
    val tasks = data?.tasks.orEmpty().filter { it.dateEpochDay == selected };
    val subjects = data?.subjects.orEmpty();
    val topics = data?.topics.orEmpty()
    Screen(
        "Plan",
        actions = {
            T(
                fmt(selected, isArabicLanguage(data?.preferences?.language)),
                color = Muted,
                fontSize = 12.sp
            )
        }) {
        if (data?.lectureSlots?.isNotEmpty() == true) Card {
            T(
                "Class slots are saved, but study sessions are not assigned exact times and may overlap lectures.",
                color = Muted,
                fontSize = 12.sp
            )
        }
        Row(
            Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            (0..6).forEach { offset ->
                val d = LocalDate.now().plusDays(offset.toLong()); Surface(
                onClick = { selected = d.toEpochDay() },
                color = if (selected == d.toEpochDay()) Indigo else MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(
                    Modifier.padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    T(
                        d.dayOfWeek.name.take(3),
                        color = if (selected == d.toEpochDay()) Color.White else Muted
                    ); T(
                    "${d.dayOfMonth}",
                    color = if (selected == d.toEpochDay()) Color.White else Navy
                )
                }
            }
            }
        }
        val warnings = subjects.filter { s ->
            val openHours = topics.filter { it.subjectId == s.id && !it.isDone }
                .sumOf { it.estimatedHours * (data?.preferences?.speedRatio ?: 1.0) }
            val availableStudyDays =
                (LocalDate.now().toEpochDay() until (s.examEpochDay - 1)).count { epoch ->
                    val date = LocalDate.ofEpochDay(epoch);
                    val rest = data?.preferences?.restDays.orEmpty();
                    val day = if (date.dayOfWeek.value == 7) 0 else date.dayOfWeek.value
                    day !in rest
                }
            openHours > availableStudyDays * (data?.preferences?.dailyHours ?: 5.0)
        }
        warnings.forEach {
            Card {
                T(
                    "⚠ Not enough time for ${it.name}. Increase daily hours or move a rest day.",
                    color = Color(0xFF8A4B08)
                )
            }
        }
        if (tasks.isEmpty()) Card { T("No study tasks for this day.", color = Muted) }
        Section(
            "${
                if (selected == LocalDate.now().toEpochDay()) "Today" else LocalDate.ofEpochDay(
                    selected
                ).format(DateTimeFormatter.ofPattern("EEE, MMM d"))
            } · ${"%.1f".format(tasks.sumOf { it.plannedHours })} h"
        )
        tasks.forEach { t ->
            val topic = topics.firstOrNull { it.id == t.topicId };
            val subject = subjects.firstOrNull { it.id == t.subjectId }; TaskCard(
            t,
            topic?.title ?: "Study session",
            subject?.name.orEmpty(),
            { nav.navigate("topic/${t.topicId}") },
            { pendingCompletion = t },
            subject?.colorArgb
        )
        }
        if (selected < LocalDate.now()
                .toEpochDay()
        ) TextButton(onClick = { nav.navigate("missed") }) { T("View missed tasks") }
        replanState.message?.let { Card { T(it, color = Color(0xFF247A56)) } }
        replanState.error?.let { Card { T(it, color = MaterialTheme.colorScheme.error) } }
        OutlinedButton(
            onClick = { confirmReplan = true },
            enabled = !replanState.running,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (replanState.running) {
                CircularProgressIndicator(
                    Modifier.size(18.dp),
                    strokeWidth = 2.dp
                ); Spacer(Modifier.width(8.dp)); T("Updating plan…")
            } else T("Re-plan now")
        }
    }
    pendingCompletion?.let { task ->
        TaskCompletionDialog(
            task,
            onDismiss = { pendingCompletion = null },
            onConfirm = { actual -> pendingCompletion = null; vm.setDone(task, actual) })
    }
    if (confirmReplan) AlertDialog(
        onDismissRequest = { confirmReplan = false },
        title = { T("Re-plan study sessions?") },
        text = { T("Upcoming pending sessions will be recalculated using your ${data?.preferences?.dailyHours ?: 5.0} daily study hours and selected rest days. Completed and past sessions are preserved. Review the updated plan after applying.") },
        confirmButton = {
            TextButton(onClick = {
                confirmReplan = false; vm.replan()
            }) { T("Re-plan now") }
        },
        dismissButton = { TextButton(onClick = { confirmReplan = false }) { T("Cancel") } })
}

@Composable
private fun TaskCompletionDialog(
    task: StudyTaskEntity,
    onDismiss: () -> Unit,
    onConfirm: (Double?) -> Unit
) {
    var actual by remember(task.id) { mutableStateOf("") };
    var invalid by remember(task.id) { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { T("Complete study task?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                T("Planned time: ${task.plannedHours} hours. Add actual time to update your study estimate."); OutlinedTextField(
                actual,
                { actual = it; invalid = false },
                label = { T("Actual hours (optional)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                isError = invalid,
                singleLine = true
            ); if (invalid) T(
                "Enter a positive number, or leave blank.",
                color = MaterialTheme.colorScheme.error
            )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val parsed =
                    actual.toDoubleOrNull(); if (actual.isNotBlank() && (parsed == null || parsed <= 0 || !parsed.isFinite())) invalid =
                true else onConfirm(parsed)
            }) { T("Mark done") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { T("Cancel") } })
}

@Composable
private fun ProgressScreen(data: DashboardData?) {
    val subjects = data?.subjects.orEmpty();
    val topics = data?.topics.orEmpty();
    val tasks = data?.tasks.orEmpty();
    val done = topics.count { it.isDone };
    val percent = if (topics.isEmpty()) 0 else done * 100 / topics.size
    Screen(localized("Progress", isArabicLanguage(data?.preferences?.language))) {
        Card {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(88.dp)
                        .background(Color(0xFFEAEAF8), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    T(
                        "$percent%",
                        color = Indigo,
                        fontSize = 25.sp,
                        fontWeight = FontWeight.Bold
                    )
                }; Spacer(Modifier.width(18.dp)); Column {
                T(
                    "Overall completion",
                    fontWeight = FontWeight.Bold
                ); T(
                "$done of ${topics.size} topics done",
                color = Muted
            ); T("🔥 ${streak(tasks)}-day streak", color = Indigo)
            }
            }
        }
        Card {
            T("Hours studied, last 7 days", fontWeight = FontWeight.Bold);
            val week = (6 downTo 0).map { LocalDate.now().minusDays(it.toLong()) };
            val totals = week.map { date ->
                tasks.filter { it.dateEpochDay == date.toEpochDay() && it.status == "DONE" }
                    .sumOf { it.actualHours ?: it.plannedHours }
            };
            val max = (totals.maxOrNull() ?: 0.0).coerceAtLeast(1.0); Row(
            Modifier
                .fillMaxWidth()
                .height(140.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.Bottom
        ) {
            totals.forEachIndexed { i, amount ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        Modifier
                            .width(20.dp)
                            .height((amount / max * 95).dp.coerceAtLeast(4.dp))
                            .background(Indigo, RoundedCornerShape(6.dp))
                    ); T(week[i].dayOfWeek.name.take(1), color = Muted)
                }
            }
        }; T("Total ${"%.1f".format(totals.sum())} h", color = Muted)
        }
        Section("By subject"); subjects.forEach { s ->
        val all = topics.filter { it.subjectId == s.id };
        val finished = all.count { it.isDone }; Card(containerColor = subjectSurface(s.colorArgb)) {
        Row {
            T(
                s.name,
                Modifier.weight(1f),
                fontWeight = FontWeight.SemiBold
            ); T("${if (all.isEmpty()) 0 else finished * 100 / all.size}%")
        }; Bar(
        if (all.isEmpty()) 0f else finished.toFloat() / all.size,
        subjectAccentColor(s.colorArgb)
    )
    }
    }
    }
}

private fun streak(tasks: List<StudyTaskEntity>): Int {
    val days =
        tasks.filter { it.status == "DONE" }.map { LocalDate.ofEpochDay(it.dateEpochDay) }.toSet();
    var d = if (LocalDate.now() in days) LocalDate.now() else LocalDate.now().minusDays(1);
    var count = 0; while (d in days) {
        count++; d = d.minusDays(1)
    }; return count
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsScreen(data: DashboardData?, vm: ExamViewModel) {
    val prefs = data?.preferences ?: AppPreferences()
    val authentication by vm.authentication.collectAsState()
    val signedInUser = (authentication as? AuthenticationState.SignedIn)?.user
    var plannedChange by remember { mutableStateOf<(() -> Unit)?>(null) }
    var changeDescription by remember { mutableStateOf("") }
    Screen(localized("Settings", isArabicLanguage(data?.preferences?.language))) {
        signedInUser?.let { user ->
            Card {
                Section("Account"); T(
                user.fullName,
                fontWeight = FontWeight.SemiBold
            ); T(user.email, color = Muted); OutlinedButton(
                onClick = { vm.signOut() },
                modifier = Modifier.fillMaxWidth()
            ) { T("Log out") }
            }
        }
        Card {
            Section("Daily study hours"); SmallStepper(
            prefs.dailyHours,
            { delta ->
                val next = (prefs.dailyHours + delta).coerceIn(.5, 16.0); changeDescription =
                "Daily capacity will change from ${prefs.dailyHours} to $next hours. Upcoming pending sessions may move or change; completed and past sessions stay as they are."; plannedChange =
                { vm.saveSettings { it.copy(dailyHours = next) } }
            })
        }
        Card {
            Section("Rest days"); Row(
            Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf(
                "Sun",
                "Mon",
                "Tue",
                "Wed",
                "Thu",
                "Fri",
                "Sat"
            ).forEachIndexed { index, label ->
                val javaDay = if (index == 0) 7 else index; FilterChip(
                javaDay in prefs.restDays,
                {
                    changeDescription =
                        "Changing rest days recalculates upcoming pending sessions with your ${prefs.dailyHours} hour daily limit. Completed and past sessions stay as they are."; plannedChange =
                    { vm.saveSettings { it.copy(restDays = if (javaDay in it.restDays) it.restDays - javaDay else it.restDays + javaDay) } }
                },
                label = { T(label) })
            }
        }
        }
        Card {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    T(
                        "Daily study reminder",
                        fontWeight = FontWeight.SemiBold
                    ); T(
                    "Notify when there are pending tasks today.",
                    color = Muted,
                    fontSize = 12.sp
                )
                }; Switch(
                prefs.dailyReminderEnabled,
                { enabled -> vm.saveSettings { it.copy(dailyReminderEnabled = enabled) } })
            }
        }
        var reminderDialog by remember { mutableStateOf(false) }
        Card {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable { reminderDialog = true },
                verticalAlignment = Alignment.CenterVertically
            ) {
                T(
                    "Daily reminder time",
                    Modifier.weight(1f)
                ); T(
                "${(prefs.reminderMinutes / 60 % 12).let { if (it == 0) 12 else it }}:${
                    "%02d".format(
                        prefs.reminderMinutes % 60
                    )
                } ${if (prefs.reminderMinutes >= 720) "PM" else "AM"}", color = Indigo
            )
            }; T("Tap to set reminder time", color = Muted, fontSize = 12.sp)
        }
        if (reminderDialog) {
            val time = rememberTimePickerState(
                initialHour = prefs.reminderMinutes / 60,
                initialMinute = prefs.reminderMinutes % 60
            ); AlertDialog(
                onDismissRequest = { reminderDialog = false },
                title = { T("Daily reminder time") },
                text = { TimePicker(time) },
                confirmButton = {
                    TextButton(onClick = {
                        vm.saveSettings { it.copy(reminderMinutes = time.hour * 60 + time.minute) }; reminderDialog =
                        false
                    }) { T("Save") }
                },
                dismissButton = {
                    TextButton(onClick = {
                        reminderDialog = false
                    }) { T("Cancel") }
                })
        }
        Card {
            Row(verticalAlignment = Alignment.CenterVertically) {
                T(
                    "Exam alerts (3 days, 1 day)",
                    Modifier.weight(1f)
                ); Switch(
                prefs.examAlerts,
                { vm.saveSettings { it.copy(examAlerts = !it.examAlerts) } })
            }
        }
        Card {
            Section("Language"); Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                "English" to "en",
                "العربية" to "ar",
                "System" to "system"
            ).forEach { (label, code) ->
                FilterChip(
                    prefs.language == code,
                    { vm.saveSettings { it.copy(language = code) } },
                    label = { T(label) })
            }
        }; T(
            if (prefs.language == "ar") "تم تفعيل اتجاه الكتابة من اليمين إلى اليسار." else "Language choice and right-to-left layout are saved on this device.",
            color = Muted,
            fontSize = 12.sp
        )
        }
        Card {
            Section("Theme"); Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                "LIGHT",
                "DARK",
                "SYSTEM"
            ).forEach {
                FilterChip(
                    prefs.theme == it,
                    { vm.saveSettings { p -> p.copy(theme = it) } },
                    label = { T(it.lowercase().replaceFirstChar(Char::uppercase)) })
            }
        }
        }
        Card {
            T(
                "My study speed",
                fontWeight = FontWeight.Bold
            ); T(
            "Learned from your completed topics ×${"%.2f".format(prefs.speedRatio)}",
            color = Muted
        )
        }
        Button(
            onClick = { vm.saveSettings { it.copy(onboardingComplete = false) } },
            modifier = Modifier.fillMaxWidth()
        ) { T("Show onboarding") }
    }
    plannedChange?.let { action ->
        AlertDialog(
            onDismissRequest = { plannedChange = null },
            title = { T("Update study plan?") },
            text = { T(changeDescription) },
            confirmButton = {
                TextButton(onClick = {
                    plannedChange = null; action()
                }) { T("Update plan") }
            },
            dismissButton = { TextButton(onClick = { plannedChange = null }) { T("Cancel") } })
    }
}

@Composable
private fun TopicScreen(
    data: DashboardData?,
    id: Long,
    vm: ExamViewModel,
    nav: NavHostController,
    onBack: () -> Unit
) {
    val topic = data?.topics?.firstOrNull { it.id == id }
    var actual by remember(id) { mutableStateOf("") };
    var pasted by remember(id) { mutableStateOf("") }
    var aiError by remember(id) { mutableStateOf("") };
    var aiLoading by remember(id) { mutableStateOf(false) }
    if (topic == null) {
        Screen { T("Topic not found"); TextButton(onClick = onBack) { T("Back") } }; return
    }
    Screen {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.Default.ArrowBack,
                    null
                )
            }; T(topic.title, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        }
        Card {
            T(
                "${data.subjects.firstOrNull { it.id == topic.subjectId }?.name.orEmpty()} · Estimate ${topic.estimatedHours} h",
                color = Muted
            ); Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(
                topic.isDone,
                { vm.saveTopic(topic.copy(isDone = it)) }); T("Mark as done")
        }; OutlinedTextField(
            actual,
            { actual = it },
            label = { T("Actual hours (optional)") },
            modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
        ); Button(onClick = {
            val task = data.tasks.firstOrNull {
                it.topicId == id && it.status in setOf(
                    "PENDING",
                    "RESCHEDULED"
                )
            }; if (task != null) vm.setDone(task, actual.toDoubleOrNull()) else vm.saveTopic(
            topic.copy(
                isDone = true,
                actualHours = actual.toDoubleOrNull()
            )
        ); onBack()
        }, modifier = Modifier.fillMaxWidth()) { T("Save completion") }
        }
        OutlinedButton(
            onClick = { nav.navigate("editTopic/$id") },
            modifier = Modifier.fillMaxWidth()
        ) { T("Edit topic details") }
        Section("AI summary (optional)"); OutlinedTextField(
        pasted,
        { if (it.length <= 4000) pasted = it },
        placeholder = { T("Paste chapter text here…") },
        modifier = Modifier
            .fillMaxWidth()
            .height(150.dp)
    ); T("${pasted.length} / 4,000 characters", color = Muted)
        if (aiError.isNotBlank()) Card {
            T(
                "Couldn't reach the AI service. $aiError",
                color = Color(0xFF8A4B08)
            ); Button(onClick = {
            aiLoading = true; vm.requestSummary(
            id,
            pasted
        ) { result -> aiLoading = false; aiError = result.exceptionOrNull()?.message ?: "" }
        }, enabled = !aiLoading && pasted.isNotBlank()) { T("Try again") }
        }
        Button(
            onClick = {
                aiLoading = true; aiError = ""; vm.requestSummary(
                id,
                pasted
            ) { result -> aiLoading = false; aiError = result.exceptionOrNull()?.message ?: "" }
            },
            enabled = !aiLoading && pasted.isNotBlank(),
            modifier = Modifier.fillMaxWidth()
        ) { T(if (aiLoading) "Working…" else "Summarize and create questions") }
        topic.aiSummary?.let {
            Card {
                T(
                    "Summary",
                    fontWeight = FontWeight.Bold
                ); T(it); topic.aiQuestions?.let { q ->
                T(
                    "Revision questions",
                    fontWeight = FontWeight.Bold
                ); q.lines().forEachIndexed { index, question -> T("${index + 1}. $question") }
            }; T("Saved on this device for offline viewing", color = Muted, fontSize = 12.sp)
            }
        }
        T("Saved on this device for offline viewing", color = Muted)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OnboardingScreen(vm: ExamViewModel, finish: () -> Unit) {
    val data by vm.dashboard.collectAsState()
    val prefs = data?.preferences ?: AppPreferences()
    var page by remember { mutableIntStateOf(0) };
    var reminderDialog by remember { mutableStateOf(false) }
    var pendingSetupChange by remember { mutableStateOf<(() -> Unit)?>(null) }
    val titles =
        listOf("Know your exam dates", "A plan that adjusts itself", "Set your study routine")
    val bodies = listOf(
        "Add subjects and exam dates to see a countdown.",
        "Your schedule uses study time, difficulty and rest days.",
        "Choose daily study time, rest days, reminder time and language. You can update these later."
    )
    Screen {
        T("${page + 1} of 3", color = Muted)
        Text(listOf("⏳", "🗓", "📚")[page], fontSize = 60.sp)
        Header(titles[page], bodies[page])
        if (page == 2) Card {
            Section("Daily study hours")
            SmallStepper(
                prefs.dailyHours,
                { delta ->
                    val next = (prefs.dailyHours + delta).coerceIn(.5, 16.0); pendingSetupChange =
                    { vm.saveSettings { it.copy(dailyHours = next) } }
                })
            Section("Rest days")
            Row(Modifier.horizontalScroll(rememberScrollState())) {
                listOf(
                    "Sun",
                    "Mon",
                    "Tue",
                    "Wed",
                    "Thu",
                    "Fri",
                    "Sat"
                ).forEachIndexed { index, label ->
                    val day = if (index == 0) 7 else index; FilterChip(
                    day in prefs.restDays,
                    {
                        pendingSetupChange =
                            { vm.saveSettings { it.copy(restDays = if (day in it.restDays) it.restDays - day else it.restDays + day) } }
                    },
                    label = { T(label) })
                }
            }
            T(
                "Applying study hours or rest-day changes recalculates upcoming pending sessions. Completed and past sessions stay unchanged.",
                color = Muted,
                fontSize = 12.sp
            )
            OutlinedButton(onClick = { reminderDialog = true }) {
                T("Daily reminder time"); Spacer(
                Modifier.width(8.dp)
            ); T("${prefs.reminderMinutes / 60}:${"%02d".format(prefs.reminderMinutes % 60)}")
            }
            if (reminderDialog) {
                val time = rememberTimePickerState(
                    initialHour = prefs.reminderMinutes / 60,
                    initialMinute = prefs.reminderMinutes % 60
                ); AlertDialog(
                    onDismissRequest = { reminderDialog = false },
                    title = { T("Daily reminder time") },
                    text = { TimePicker(time) },
                    confirmButton = {
                        TextButton(onClick = {
                            vm.saveSettings {
                                it.copy(reminderMinutes = time.hour * 60 + time.minute)
                            }; reminderDialog = false
                        }) { T("Save") }
                    },
                    dismissButton = {
                        TextButton(onClick = {
                            reminderDialog = false
                        }) { T("Cancel") }
                    })
            }
            Row {
                FilterChip(
                    prefs.language == "en",
                    { vm.saveSettings { it.copy(language = "en") } },
                    label = { T("English") }); FilterChip(
                prefs.language == "ar",
                { vm.saveSettings { it.copy(language = "ar") } },
                label = { T("العربية") })
            }
        }
        Spacer(Modifier.weight(1f))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = { vm.saveSettings { it.copy(onboardingComplete = true) }; finish() }) {
                T(
                    "Skip"
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (page > 0) OutlinedButton(onClick = { page-- }) { T("Back") }
                Button(onClick = {
                    if (page < 2) page++ else {
                        vm.saveSettings { it.copy(onboardingComplete = true) }; finish()
                    }
                }) { T(if (page < 2) "Next" else "Get started") }
            }
        }
    }
    pendingSetupChange?.let { action ->
        AlertDialog(
            onDismissRequest = {
                pendingSetupChange = null
            },
            title = { T("Update study plan?") },
            text = { T("This setting change recalculates upcoming pending sessions using your selected study hours and rest days. Completed and past sessions stay unchanged.") },
            confirmButton = {
                TextButton(onClick = {
                    pendingSetupChange = null; action()
                }) { T("Update plan") }
            },
            dismissButton = { TextButton(onClick = { pendingSetupChange = null }) { T("Cancel") } })
    }
}

private const val IMPORT_PREFS = "exam_countdown_import"
private const val IMPORT_URI = "uri"
private const val IMPORT_NAME = "name"

private typealias ImportedSubject = com.examcountdown.app.domain.ParsedScheduleSubject

@Composable
private fun ImportScheduleScreen(nav: NavHostController, accountKey: String) =
    Screen("Import schedule") {
        val context = androidx.compose.ui.platform.LocalContext.current
        var uriText by remember { mutableStateOf("") };
        var fileName by remember { mutableStateOf("") };
        var bytes by remember { mutableLongStateOf(0L) };
        var error by remember { mutableStateOf("") }
        val picker =
            rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
                if (uri != null) {
                    var name = uri.lastPathSegment?.substringAfterLast('/') ?: "schedule";
                    var size = -1L
                    val mimeType = context.contentResolver.getType(uri).orEmpty()
                    context.contentResolver.query(
                        uri,
                        arrayOf(
                            android.provider.OpenableColumns.DISPLAY_NAME,
                            android.provider.OpenableColumns.SIZE
                        ),
                        null,
                        null,
                        null
                    )?.use { c ->
                        if (c.moveToFirst()) {
                            c.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                                .takeIf { it >= 0 }?.let {
                                    name = c.getString(it) ?: name
                                }; c.getColumnIndex(android.provider.OpenableColumns.SIZE)
                                .takeIf { it >= 0 && !c.isNull(it) }?.let { size = c.getLong(it) }
                        }
                    }
                    if (size <= 0) runCatching {
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            val buffer = ByteArray(16 * 1024);
                            var total = 0L
                            while (true) {
                                val read =
                                    input.read(buffer); if (read < 0) break; total += read; if (total > 10L * 1024 * 1024) break
                            }
                            size = total
                        }
                    }
                    val supported =
                        com.examcountdown.app.domain.ImportFileRules.isSupported(mimeType, name)
                    if (!supported) error =
                        "Unsupported file type. Choose CSV, TXT, XLSX, PDF, or an image." else if (!com.examcountdown.app.domain.ImportFileRules.isAllowedSize(
                            size
                        )
                    ) error = "The file is empty, unreadable, or larger than 10 MB." else {
                        runCatching {
                            context.contentResolver.takePersistableUriPermission(
                                uri,
                                android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                            )
                        }; uriText = uri.toString(); fileName = name; bytes = size; error = ""
                    }
                }
            }
        T(
            "Choose CSV, TXT, XLSX, PDF, or an image. Local OCR supports Latin text only and may miss timetable structure; AI vision is separate and requires a secure server. Review results before importing.",
            color = Muted
        )
        OutlinedButton(
            onClick = {
                picker.launch(
                    arrayOf(
                        "text/csv",
                        "text/plain",
                        "application/pdf",
                        "image/*",
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                    )
                )
            },
            modifier = Modifier.fillMaxWidth()
        ) { T(if (fileName.isBlank()) "Choose schedule file" else "Change file") }
        if (fileName.isNotBlank()) Card {
            T(
                fileName,
                fontWeight = FontWeight.SemiBold
            ); T("${(bytes / 1024.0).formatOne()} KB", color = Muted)
        }
        if (error.isNotBlank()) T(error, color = MaterialTheme.colorScheme.error)
        Button(
            onClick = {
                context.getSharedPreferences(importPrefsName(accountKey), 0).edit()
                    .putString(IMPORT_URI, uriText).putString(IMPORT_NAME, fileName)
                    .apply(); nav.navigate("review")
            },
            enabled = uriText.isNotBlank(),
            modifier = Modifier.fillMaxWidth()
        ) { T("Parse and review") }
    }

@Composable
private fun ImportReviewScreen(nav: NavHostController, vm: ExamViewModel, accountKey: String) =
    Screen("Review imported schedule") {
        val context = androidx.compose.ui.platform.LocalContext.current;
        val prefs =
            remember(accountKey) { context.getSharedPreferences(importPrefsName(accountKey), 0) }
        val uri = remember { prefs.getString(IMPORT_URI, null)?.let(android.net.Uri::parse) };
        val name = remember { prefs.getString(IMPORT_NAME, "Schedule").orEmpty() }
        val mimeType = remember(uri) { uri?.let { context.contentResolver.getType(it) }.orEmpty() }
        var exam by remember(uri) { mutableStateOf(LocalDate.now().plusDays(30).toString()) }
        var rows by remember(uri) { mutableStateOf<List<ImportedSubject>>(emptyList()) };
        var error by remember(uri) { mutableStateOf("") };
        var saveError by remember { mutableStateOf("") };
        var busy by remember { mutableStateOf(false) }
        var aiError by remember(uri) { mutableStateOf("") };
        var aiBusy by remember(uri) { mutableStateOf(false) }
        val scope = rememberCoroutineScope()
        LaunchedEffect(uri) {
            if (uri == null) error = "Select a schedule file first." else {
                busy = true
                val read = runCatching {
                    withContext(Dispatchers.IO) {
                        val type = context.contentResolver.getType(uri).orEmpty()
                        val isText = type == "text/plain" || type == "text/csv" || name.endsWith(
                            ".txt",
                            true
                        ) || name.endsWith(".csv", true)
                        val isXlsx =
                            type == "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet" || name.endsWith(
                                ".xlsx",
                                true
                            )
                        val content = when {
                            isText -> context.contentResolver.openInputStream(uri)
                                ?.use(com.examcountdown.app.domain.ScheduleImportFileReader::readUtf8)
                                ?: error("Could not read text file.")

                            isXlsx -> context.contentResolver.openInputStream(uri)?.use { input ->
                                com.examcountdown.app.domain.ScheduleXlsxParser.readText(
                                    com.examcountdown.app.domain.ScheduleImportFileReader.readBounded(
                                        input
                                    ).inputStream()
                                )
                            } ?: error("Could not read spreadsheet.")

                            type == "application/pdf" || name.endsWith(
                                ".pdf",
                                true
                            ) || type.startsWith("image/") || listOf(
                                ".png",
                                ".jpg",
                                ".jpeg",
                                ".webp",
                                ".bmp"
                            ).any {
                                name.endsWith(
                                    it,
                                    true
                                )
                            } -> com.examcountdown.app.domain.ScheduleOcr.readText(
                                context.contentResolver,
                                uri,
                                type
                            )

                            else -> error("Unsupported file type. Choose CSV, TXT, XLSX, PDF, or an image.")
                        }
                        require(content.isNotBlank()) { "No readable text was found. Try a clearer file or use AI analysis." }
                        com.examcountdown.app.domain.ScheduleFileParser.parse(
                            content,
                            LocalDate.now()
                        )
                    }
                }
                rows =
                    read.getOrElse { error = it.message ?: "Could not parse schedule"; emptyList() }
                if (rows.isEmpty() && error.isBlank()) error =
                    "No valid future exams and topics were detected. You can still add a row below."
                busy = false
            }
        }
        T("File: $name", color = Muted)
        if (uri != null && (mimeType == "application/pdf" || mimeType.startsWith("image/") || name.endsWith(
                ".pdf",
                true
            ) || typeForImport(mimeType, name) == "image")
        ) {
            T(
                "AI analysis sends this file to your configured secure backend. You can review and edit the returned data before saving.",
                color = Muted,
                fontSize = 12.sp
            )
            OutlinedButton(onClick = {
                aiBusy = true; aiError = ""
                scope.launch {
                    runCatching { vm.analyzeSchedule(uri, name, mimeType) }
                        .onSuccess {
                            rows = it; error =
                            "AI analysis found ${it.size} subject(s). Review every value before importing."
                        }
                        .onFailure { aiError = it.message ?: "AI analysis failed." }
                    aiBusy = false
                }
            }, enabled = !busy && !aiBusy, modifier = Modifier.fillMaxWidth()) {
                if (aiBusy) CircularProgressIndicator(
                    Modifier.size(18.dp),
                    strokeWidth = 2.dp
                ) else T("Analyze with AI")
            }
            if (aiError.isNotBlank()) T(aiError, color = MaterialTheme.colorScheme.error)
        }
        if (busy) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        var editRows by remember(uri) { mutableStateOf<List<ImportedSubject>>(emptyList()) }
        var reviewInputs by remember(uri) { mutableStateOf<Map<String, String>>(emptyMap()) }
        LaunchedEffect(rows) { editRows = rows; reviewInputs = emptyMap() }
        editRows.forEachIndexed { index, subject ->
            val subjectName = subject.name;
            val dateKey = "$index:date";
            val dateText = reviewInputs[dateKey] ?: subject.examDate.toString();
            val topicRows = subject.topics
            Card {
                OutlinedTextField(
                    subjectName,
                    { v ->
                        editRows =
                            editRows.toMutableList().also { it[index] = subject.copy(name = v) }
                    },
                    label = { T("Subject name") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    dateText,
                    { v ->
                        reviewInputs = reviewInputs + (dateKey to v); runCatching {
                        LocalDate.parse(
                            v
                        )
                    }.getOrNull()?.let { date ->
                        editRows = editRows.toMutableList()
                            .also { it[index] = subject.copy(examDate = date) }
                    }
                    },
                    label = { T("Exam date YYYY-MM-DD") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    subject.examTime.orEmpty(),
                    { v ->
                        editRows = editRows.toMutableList().also {
                            it[index] = subject.copy(examTime = v.takeIf(String::isNotBlank))
                        }
                    },
                    label = { T("Exam time (optional)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                OutlinedTextField(
                    subject.classSchedule.orEmpty(),
                    { v ->
                        editRows = editRows.toMutableList().also {
                            it[index] = subject.copy(classSchedule = v.takeIf(String::isNotBlank))
                        }
                    },
                    label = { T("Class schedule (optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
                val slotsKey = "$index:lectureSlots";
                val slotsText = reviewInputs[slotsKey] ?: formatLectureSlots(subject.lectureSlots)
                OutlinedTextField(
                    slotsText,
                    { v ->
                        reviewInputs = reviewInputs + (slotsKey to v)
                        parseLectureSlots(v)?.let { slots ->
                            editRows = editRows.toMutableList()
                                .also { it[index] = subject.copy(lectureSlots = slots) }
                        }
                    },
                    label = { T("Recurring class slots (optional)") },
                    supportingText = { T("One per line: weekday number 1–7, start HH:mm, end HH:mm, title") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2
                )
                OutlinedTextField(
                    subject.additionalInfo.orEmpty(),
                    { v ->
                        editRows = editRows.toMutableList().also {
                            it[index] = subject.copy(additionalInfo = v.takeIf(String::isNotBlank))
                        }
                    },
                    label = { T("Additional timetable information") },
                    modifier = Modifier.fillMaxWidth()
                )
                topicRows.forEachIndexed { ti, topic ->
                    val titleKey = "$index:$ti:title";
                    val hoursKey = "$index:$ti:hours"
                    val titleInput = reviewInputs[titleKey] ?: topic.first;
                    val hoursInput = reviewInputs[hoursKey] ?: topic.second.toString()
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            titleInput,
                            { v ->
                                reviewInputs = reviewInputs + (titleKey to v);
                                val changed = topicRows.toMutableList()
                                    .also { it[ti] = v to topic.second }; editRows =
                                editRows.toMutableList()
                                    .also { it[index] = subject.copy(topics = changed) }
                            },
                            label = { T("Topic") },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            hoursInput,
                            { v ->
                                reviewInputs = reviewInputs + (hoursKey to v); v.toDoubleOrNull()
                                ?.takeIf { it > 0 && it.isFinite() }?.let { h ->
                                    val changed = topicRows.toMutableList()
                                        .also { it[ti] = topic.first to h }; editRows =
                                    editRows.toMutableList()
                                        .also { it[index] = subject.copy(topics = changed) }
                                }
                            },
                            label = { T("Hours") },
                            modifier = Modifier.width(90.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                        )
                        IconButton(onClick = {
                            editRows = editRows.toMutableList().also {
                                it[index] =
                                    subject.copy(topics = topicRows.filterIndexed { i, _ -> i != ti })
                            }; reviewInputs = emptyMap()
                        }) { Icon(Icons.Default.Delete, "Remove topic") }
                    }
                }
                TextButton(onClick = {
                    editRows = editRows.toMutableList().also {
                        it[index] = subject.copy(topics = topicRows + ("" to 2.0))
                    }; reviewInputs = emptyMap()
                }) { T("Add topic") }
                TextButton(onClick = {
                    editRows = editRows.filterIndexed { i, _ -> i != index }; reviewInputs =
                    emptyMap()
                }) { T("Remove subject", color = MaterialTheme.colorScheme.error) }
                val parsedDate = runCatching { LocalDate.parse(dateText) }.getOrNull()
                val hoursValid = topicRows.indices.all { ti ->
                    (reviewInputs["$index:$ti:hours"]
                        ?: topicRows[ti].second.toString()).toDoubleOrNull()
                        ?.let { it > 0 && it.isFinite() } == true
                }
                val rowValid =
                    subjectName.isNotBlank() && parsedDate != null && parsedDate.isAfter(LocalDate.now()) && topicRows.isNotEmpty() && hoursValid && topicRows.all { it.first.isNotBlank() && it.second > 0 && it.second.isFinite() }
                if (!rowValid) T(
                    "Correct subject, future date and positive topic hours before importing.",
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
        Section("Add subject manually")
        var manualName by remember(uri) { mutableStateOf("") };
        var manualTopics by remember(uri) { mutableStateOf("") }
        var manualTime by remember(uri) { mutableStateOf("") };
        var manualClass by remember(uri) { mutableStateOf("") };
        var manualInfo by remember(uri) { mutableStateOf("") }
        OutlinedTextField(
            manualName,
            { manualName = it },
            label = { T("Subject name") },
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            exam,
            { exam = it },
            label = { T("Exam date YYYY-MM-DD") },
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            manualTime,
            { manualTime = it },
            label = { T("Exam time (optional)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        OutlinedTextField(
            manualClass,
            { manualClass = it },
            label = { T("Class schedule (optional)") },
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            manualInfo,
            { manualInfo = it },
            label = { T("Additional timetable information") },
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            manualTopics,
            { manualTopics = it },
            label = { T("Topics, one per line: title, hours") },
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp)
        )
        if (error.isNotBlank()) T(error, color = MaterialTheme.colorScheme.error)
        if (saveError.isNotBlank()) T(saveError, color = MaterialTheme.colorScheme.error)
        Button(
            onClick = {
                val all = editRows.toMutableList()
                val invalidReviewInput = reviewInputs.any { (key, value) ->
                    key.endsWith(":date") && runCatching {
                        LocalDate.parse(value).isAfter(LocalDate.now())
                    }.getOrDefault(false).not() ||
                            key.endsWith(":hours") && value.toDoubleOrNull()
                        ?.let { it > 0 && it.isFinite() } != true ||
                            key.endsWith(":lectureSlots") && parseLectureSlots(value) == null
                }
                val invalidRow = invalidReviewInput || all.any {
                    it.name.isBlank() || !it.examDate.isAfter(LocalDate.now()) || it.topics.isEmpty() || it.topics.any { topic -> topic.first.isBlank() || topic.second <= 0 || !topic.second.isFinite() }
                }
                if (invalidRow) {
                    saveError =
                        "Correct every imported subject and topic before importing."; return@Button
                }
                if (manualName.isNotBlank()) {
                    val day = runCatching { LocalDate.parse(exam) }.getOrNull();
                    val topics = manualTopics.lines().mapNotNull { line ->
                        val p = line.split(',');
                        val h = p.lastOrNull()?.trim()?.toDoubleOrNull();
                        val title = p.dropLast(1).joinToString(",")
                            .trim(); if (title.isNotBlank() && h != null && h > 0 && h.isFinite()) title to h else null
                    }; if (day == null || !day.isAfter(LocalDate.now()) || topics.isEmpty()) {
                        saveError =
                            "Use a future date and at least one topic with positive hours."; return@Button
                    }; all += ImportedSubject(
                        manualName.trim(),
                        day,
                        topics,
                        manualTime.takeIf(String::isNotBlank),
                        manualClass.takeIf(String::isNotBlank),
                        manualInfo.takeIf(String::isNotBlank)
                    )
                }
                if (all.isEmpty()) {
                    saveError = "No valid entries to import."; return@Button
                }
                busy = true
                vm.importSchedules(
                    all,
                    { saveError = it; busy = false },
                    {
                        prefs.edit().remove(IMPORT_URI).remove(IMPORT_NAME)
                            .apply(); android.widget.Toast.makeText(
                        context,
                        "Timetable imported and study plan updated.",
                        android.widget.Toast.LENGTH_LONG
                    ).show(); nav.navigate("subjects") { popUpTo("home") }
                    })
            },
            enabled = !busy,
            modifier = Modifier.fillMaxWidth()
        ) { T(if (busy) "Importing…" else "Import and generate study plans") }
    }

private fun importPrefsName(accountKey: String) =
    if (accountKey == "primary") IMPORT_PREFS else "${IMPORT_PREFS}_$accountKey"

private fun formatLectureSlots(slots: List<com.examcountdown.app.domain.ParsedLectureSlot>): String =
    slots.joinToString("\n") { slot ->
        val start = formatMinuteOfDay(slot.startMinute)
        val end = formatMinuteOfDay(slot.endMinute)
        "${slot.dayOfWeek},$start,$end,${slot.title}"
    }

private fun parseLectureSlots(text: String): List<com.examcountdown.app.domain.ParsedLectureSlot>? {
    if (text.isBlank()) return emptyList()
    val parsed = mutableListOf<com.examcountdown.app.domain.ParsedLectureSlot>()
    for (row in text.lineSequence().map(String::trim).filter(String::isNotEmpty)) {
        val fields = row.split(',', limit = 4)
        val day = fields.getOrNull(0)?.trim()?.toIntOrNull()
        val start = fields.getOrNull(1)?.trim()
            ?.let { runCatching { java.time.LocalTime.parse(it) }.getOrNull() }
        val endText = fields.getOrNull(2)?.trim()
        val endMinute = if (endText == "24:00") 1440 else endText?.let {
            runCatching {
                java.time.LocalTime.parse(it)
            }.getOrNull()?.let { time -> time.hour * 60 + time.minute }
        }
        if (fields.size < 3 || day == null || day !in 1..7 || start == null || endMinute == null || start.hour * 60 + start.minute >= endMinute) return null
        parsed += com.examcountdown.app.domain.ParsedLectureSlot(
            day,
            start.hour * 60 + start.minute,
            endMinute,
            fields.getOrNull(3)?.trim()?.ifBlank { "Class" } ?: "Class")
    }
    return parsed
}

private fun formatMinuteOfDay(minute: Int): String =
    if (minute == 1440) "24:00" else "%02d:%02d".format(minute / 60, minute % 60)

private fun typeForImport(mime: String?, name: String): String = when {
    mime?.startsWith("image/") == true || listOf(
        ".png",
        ".jpg",
        ".jpeg",
        ".webp",
        ".bmp"
    ).any { name.endsWith(it, true) } -> "image"

    else -> "other"
}

private fun subjectAccentColor(argb: Int) =
    Color(com.examcountdown.app.domain.SubjectColorRules.resolve(argb))

private fun Double.formatOne(): String = String.format(java.util.Locale.getDefault(), "%.1f", this)

@Composable
private fun TopicEditorScreen(
    data: DashboardData?,
    id: Long,
    vm: ExamViewModel,
    onBack: () -> Unit
) {
    val topic = data?.topics?.firstOrNull { it.id == id }
    var title by remember(id) { mutableStateOf(topic?.title.orEmpty()) };
    var hours by remember(id) { mutableStateOf(topic?.estimatedHours?.toString().orEmpty()) };
    var error by remember(id) { mutableStateOf("") };
    var confirmDelete by remember { mutableStateOf(false) }
    if (topic == null) {
        Screen("Edit topic") { T("This topic no longer exists."); TextButton(onClick = onBack) { T("Back") } }; return
    }
    Screen("Edit topic") {
        OutlinedTextField(
            title,
            { title = it },
            label = { T("Topic title") },
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            hours,
            { hours = it },
            label = { T("Estimated hours") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.fillMaxWidth()
        )
        if (error.isNotBlank()) T(error, color = MaterialTheme.colorScheme.error)
        Button(onClick = {
            val parsed =
                hours.toDoubleOrNull(); if (title.isBlank() || parsed == null || parsed <= 0 || !parsed.isFinite()) error =
            "Enter a title and positive hour estimate." else {
            vm.saveTopic(topic.copy(title = title.trim(), estimatedHours = parsed)); onBack()
        }
        }, modifier = Modifier.fillMaxWidth()) { T("Save topic") }
        TextButton(onClick = { confirmDelete = true }) {
            T(
                "Delete topic",
                color = MaterialTheme.colorScheme.error
            )
        }
    }
    if (confirmDelete) AlertDialog(
        onDismissRequest = { confirmDelete = false },
        title = { T("Delete topic?") },
        text = { T("Its associated study-task history will also be deleted.") },
        confirmButton = {
            TextButton(onClick = {
                vm.deleteTopic(topic); confirmDelete = false; onBack()
            }) { T("Delete") }
        },
        dismissButton = { TextButton(onClick = { confirmDelete = false }) { T("Cancel") } })
}

@Composable
private fun MissedTasksScreen(data: DashboardData?, nav: NavHostController, vm: ExamViewModel) =
    Screen {
        var rescheduleMessage by remember { mutableStateOf("") }
        Header("Missed tasks")
        Card {
            T(
                "Your plan was adjusted. Pending work from past days is marked as missed.",
                color = Color(0xFF8A4B08)
            )
        }
        data?.tasks.orEmpty()
            .filter { it.dateEpochDay < LocalDate.now().toEpochDay() && it.status == "MISSED" }
            .forEach { t ->
                Card {
                    T(
                        "${
                            fmt(
                                t.dateEpochDay,
                                isArabicLanguage(data?.preferences?.language)
                            )
                        } · ${data?.topics?.firstOrNull { it.id == t.topicId }?.title.orEmpty()}"
                    ); AssistChip(
                    onClick = { nav.navigate("topic/${t.topicId}") },
                    label = { T("Review topic") }); TextButton(onClick = {
                    vm.rescheduleMissed(t.id) { moved ->
                        rescheduleMessage =
                            if (moved) "Task rescheduled to the next available study day." else "No available study time before this exam."
                    }
                }) { T("Reschedule") }
                }
            }
        if (rescheduleMessage.isNotBlank()) T(rescheduleMessage, color = Muted)
        if (data?.tasks.orEmpty()
                .none { it.dateEpochDay < LocalDate.now().toEpochDay() && it.status == "MISSED" }
        ) T("No missed tasks", color = Muted)
        T("Past days are never changed. Only future tasks are re-planned.", color = Muted)
        Button(
            onClick = { nav.navigate("plan") },
            modifier = Modifier.fillMaxWidth()
        ) { T("See today's plan") }
    }

@Composable
private fun NotificationInfoScreen(vm: ExamViewModel) = Screen("Notifications") {
    val context = androidx.compose.ui.platform.LocalContext.current
    val enabled =
        androidx.core.app.NotificationManagerCompat.from(context).areNotificationsEnabled()
    val prefs by vm.dashboard.collectAsState()
    var granted by remember { mutableStateOf(enabled) }
    val permission =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
            granted =
                androidx.core.app.NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    val owner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(owner, context) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) granted =
                androidx.core.app.NotificationManagerCompat.from(context).areNotificationsEnabled()
        }; owner.lifecycle.addObserver(observer); onDispose {
        owner.lifecycle.removeObserver(
            observer
        )
    }
    }
    if (!granted) Card {
        T(
            "Notifications are off. Enable them to receive study reminders and exam alerts.",
            color = Color(0xFF8A4B08)
        ); Button(onClick = {
        if (android.os.Build.VERSION.SDK_INT >= 33 && androidx.core.content.ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) permission.launch(android.Manifest.permission.POST_NOTIFICATIONS) else runCatching {
            context.startActivity(
                android.content.Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, context.packageName)
            )
        }
    }) { T(if (android.os.Build.VERSION.SDK_INT >= 33) "Allow notifications" else "Open notification settings") }
    }
    else Card {
        T(
            "Notifications are enabled",
            color = Color(0xFF30A46C)
        ); TextButton(onClick = {
        runCatching {
            context.startActivity(
                android.content.Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, context.packageName)
            )
        }
    }) { T("Manage in Android settings") }
    }
    prefs?.let { d ->
        Card {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    T(
                        "Daily study reminder",
                        fontWeight = FontWeight.Bold
                    ); T(
                    if (d.preferences.dailyReminderEnabled) "Scheduled for ${d.preferences.reminderMinutes / 60}:${
                        "%02d".format(
                            d.preferences.reminderMinutes % 60
                        )
                    }" else "Daily reminder is off", color = Muted
                ); T("Notify when there are pending tasks today.", color = Muted, fontSize = 12.sp)
                }; Switch(
                d.preferences.dailyReminderEnabled,
                { value -> vm.saveSettings { it.copy(dailyReminderEnabled = value) } })
            }
        }
        Card {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    T(
                        "Exam alerts"
                    ); T("3 days and 1 day before each exam", color = Muted, fontSize = 12.sp)
                }; Switch(
                d.preferences.examAlerts,
                { value -> vm.saveSettings { it.copy(examAlerts = value) } })
            }
        }
    }
}

@Composable
private fun AiErrorScreen(nav: NavHostController) = Screen("AI summary") {
    Card {
        T(
            "Couldn't reach the AI service. Check your connection, then open a topic to try again.",
            color = Color(0xFF8A4B08)
        ); Button(onClick = { nav.navigate("subjects") }) { T("Open subjects") }
    }
    Card {
        T(
            "Saved summaries are available from their topic pages when offline.",
            fontWeight = FontWeight.Bold
        ); T("Offline access", color = Color(0xFF30A46C))
    }
    T("Everything else in the app works without internet.", color = Muted)
}
