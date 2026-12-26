package com.example.ui.i18n

data class AppStrings(
    val isSwahili: Boolean
) {
    private fun t(sw: String, en: String): String = if (isSwahili) sw else en

    val appTitle get() = "MY LIFE 2027"
    val languageLabel get() = t("Kiswahili", "English")
    val switchLangShort get() = t("SW", "EN")
    val accountLabel get() = t("Akaunti Iliyoundwa", "Signed-in Account")
    val signOut get() = t("Ondoka", "Sign Out")
    val dismiss get() = t("Funga", "Dismiss")
    val syncErrorTitle get() = t("Hitilafu ya Usawazishaji", "Sync Error")
    val loadingData get() = t("Inapakia data yako...", "Loading your records...")
    val noHealthLogsYet get() = t("Bado hakuna kumbukumbu za afya. Tumia vitufe hapo juu kurekodi za leo.", "No health logs yet. Use the controls above to record today's wellness.")
    val cloudSyncTitle get() = t("Hali ya Wingu (Firestore)", "Cloud Sync (Firestore)")
    val verifyCloudSyncBtn get() = t("Thibitisha Wingu", "Verify Cloud Sync")
    val checkingCloud get() = t("Inakagua seva ya Firestore...", "Checking Firestore server...")
    val cloudVerified get() = t("Imethibitishwa kwenye seva", "Verified on server")
    val cloudNotVerified get() = t("Haijathibitishwa", "Not verified")
    val uidLabel get() = t("UID ya Mtumiaji", "User UID")
    val databaseIdLabel get() = t("Database ID", "Database ID")
    val profileDocLabel get() = t("Wasifu", "Profile")
    val yesLabel get() = t("Ndiyo", "Yes")
    val noLabel get() = t("Hapana", "No")
    val cloudSyncHint get() = t(
        "Kwenye paneli ya Database, chagua hifadhidata iliyoorodheshwa hapo juu (si 'default').",
        "In the Database panel, select the database ID shown above (not '(default)')."
    )

    // Bottom Navigation
    val navHome get() = t("Nyumbani", "Home")
    val navPlan get() = t("Mpango", "Plan")
    val navFinance get() = t("Fedha", "Finance")
    val navLife get() = t("Maisha", "Life")
    val navAi get() = t("Msaidizi AI", "AI Coach")

    // Plan sub-tabs
    val tabTasks get() = t("Kazi", "Tasks")
    val tabGoals get() = t("Malengo", "Goals")
    val tabReminders get() = t("Vikumbusho", "Reminders")

    // Life Hub sub-tabs
    val tabHealth get() = t("Afya", "Health")
    val tabBusiness get() = t("Biashara", "Business")
    val tabProjects get() = t("Miradi", "Projects")
    val tabFamily get() = t("Familia", "Family")
    val tabReports get() = t("Ripoti", "Reports")

    // Greetings & Dashboard
    val greeting get() = t("Habari za leo", "Good day")
    val heroSubtitle get() = t("Simamia maisha yako yote sehemu moja", "Manage your entire life in one place")
    val todayPriorities get() = t("Vipaumbele vya Leo", "Today's Priorities")
    val activeGoals get() = t("Malengo Yanayoendelea", "Active Goals")
    val upcomingReminders get() = t("Vikumbusho Vijavyo", "Upcoming Reminders")
    val lifeStats get() = t("Takwimu za Maisha", "Personal Statistics")
    val quickModules get() = t("Sehemu za Haraka", "Quick Access")
    val overallProgress get() = t("Maendeleo ya Jumla", "Overall Progress")
    val netBalance get() = t("Salio la Fedha", "Net Balance")
    val waterToday get() = t("Maji Leo", "Water Today")
    val tasksDone get() = t("Kazi Zilizokamilika", "Tasks Completed")
    val seeAll get() = t("Zote", "See All")

    // Common CRUD
    val add get() = t("Ongeza", "Add")
    val save get() = t("Hifadhi", "Save")
    val cancel get() = t("Ghairi", "Cancel")
    val delete get() = t("Futa", "Delete")
    val edit get() = t("Hariri", "Edit")
    val done get() = t("Imekamilika", "Done")
    val active get() = t("Inaendelea", "Active")
    val emptyList get() = t("Bado hakuna kumbukumbu. Gusa '+' kuanza.", "No records yet. Tap '+' to add one.")
    val titleLabel get() = t("Kichwa", "Title")
    val notesLabel get() = t("Maelezo", "Notes")
    val amountTshLabel get() = t("Kiasi (TSh)", "Amount (TSh)")
    val categoryLabel get() = t("Aina / Kundi", "Category")
    val progressLabel get() = t("Maendeleo (%)", "Progress (%)")
    val settingsTitle get() = t("Mipangilio", "Settings")
    val themeMode get() = t("Mwonekano (Light/Dark)", "Appearance")
    val themeSystem get() = t("Mfumo", "System")
    val themeLight get() = t("Mwanga", "Light")
    val themeDark get() = t("Giza", "Dark")
    val languageSetting get() = t("Lugha ya Programu", "App Language")
    val soundSetting get() = t("Sauti ya Vikumbusho", "Reminder Sound")

    // Planner / Tasks
    val addTask get() = t("Kazi Mpya", "New Task")
    val dailySchedule get() = t("Ratiba ya Leo", "Daily View")
    val weeklySchedule get() = t("Ratiba ya Wiki", "Weekly View")
    val priorityHigh get() = t("Juu", "High")
    val priorityMedium get() = t("Wastani", "Medium")
    val priorityLow get() = t("Chini", "Low")
    val repeatNone get() = t("Mara Moja", "Once")
    val repeatDaily get() = t("Kila Siku", "Daily")
    val repeatWeekly get() = t("Kila Wiki", "Weekly")

    // Goals
    val addGoal get() = t("Lengo Jipya", "New Goal")
    val editGoal get() = t("Hariri Lengo", "Edit Goal")
    val targetDateLabel get() = t("Tarehe ya Mwisho (YYYY-MM-DD)", "Target Date (YYYY-MM-DD)")

    // Reminders
    val addReminder get() = t("Kikumbusho Kipya", "New Reminder")
    val testNotification get() = t("Jaribu Sauti & Arifa", "Test Sound & Alert")
    val allowNotifications get() = t("Ruhusu Arifa", "Enable Notifications")
    val notifEnabledMsg get() = t("Arifa zimeruhusiwa!", "Notifications enabled!")
    val notifHint get() = t(
        "Vikumbusho hutumia arifa za Android pamoja na sauti na mtetemo.",
        "Reminders use native Android notifications with sound and vibration."
    )

    // Finance
    val financeTitle get() = t("Fedha Zangu (TSh)", "Personal Finance (TSh)")
    val income get() = t("Mapato", "Income")
    val expense get() = t("Matumizi", "Expenses")
    val saving get() = t("Akiba", "Savings")
    val debt get() = t("Madeni", "Debts")
    val budgets get() = t("Bajeti ya Mwezi", "Monthly Budgets")
    val addTransaction get() = t("Rekodi ya Fedha", "New Entry")
    val addBudget get() = t("Bajeti Mpya", "New Budget")
    val recentTransactions get() = t("Miamala ya Hivi Karibuni", "Recent Transactions")

    // Health
    val healthTitle get() = t("Afya na Ustawi", "Health & Wellness")
    val waterLabel get() = t("Maji (glasi)", "Water (glasses)")
    val sleepLabel get() = t("Usingizi (saa)", "Sleep (hours)")
    val exerciseLabel get() = t("Mazoezi (dak)", "Exercise (min)")
    val mealsLabel get() = t("Milo leo", "Meals today")
    val moodLabel get() = t("Hali ya Leo", "Mood Today")

    // Business
    val bizTitle get() = t("Biashara ya Vifaa vya Elimu", "Educational Materials Business")
    val bizSales get() = t("Jumla ya Mauzo", "Total Sales")
    val bizExpenses get() = t("Gharama", "Expenses")
    val bizProfit get() = t("Faida Halisi", "Net Profit")
    val addBizEntry get() = t("Rekodi ya Biashara", "New Business Entry")
    val saleType get() = t("Mauzo", "Sale")
    val inventoryType get() = t("Stoo", "Inventory")

    // Projects
    val projectsTitle get() = t("Miradi Binafsi", "Personal Projects")
    val addProject get() = t("Mradi Mpya", "New Project")
    val constructionType get() = t("Ujenzi wa Nyumba", "House Construction")
    val landType get() = t("Kiwanja / Ardhi", "Land / Plot")
    val otherType get() = t("Mradi Mwingine", "Other Project")
    val spentVsBudget get() = t("Matumizi / Bajeti", "Spent / Budget")

    // Family
    val familyTitle get() = t("Familia & Akaunti za Wingu", "Family & Cloud Accounts")
    val familySubtitle get() = t(
        "Kila mwanafamilia huingia kwa akaunti yake ya Google na data yake binafsi hubaki imelindwa kwa faragha.",
        "Each family member signs in with their own Google account and keeps their private life data strictly isolated."
    )
    val createFamilyGroup get() = t("Unda Kundi la Familia", "Create Family Group")
    val familyGroupNameLabel get() = t("Jina la Familia", "Family Group Name")
    val inviteCodeLabel get() = t("Namba ya Mwaliko", "Invite Code")
    val familyMembersTitle get() = t("Wanafamilia", "Family Members")
    val noFamilyYet get() = t("Bado hujaunda kundi la familia. Gusa '+' kuanza.", "No family group yet. Tap '+' to create one.")
    val familyJoinNote get() = t(
        "Kumbuka: Kujiunga na familia kupitia namba ya mwaliko kutoka akaunti nyingine kunahitaji huduma ya ziada ya seva (Cloud Function) kwa usalama.",
        "Note: Joining an existing group by invite code from another Google account requires a server-side lookup (Cloud Function) to protect privacy."
    )
    val privateCloudBadge get() = t("Faragha (Wingu)", "Private (Cloud)")

    // Reports
    val reportsTitle get() = t("Ripoti za Maendeleo", "Progress Reports")
    val reportDaily get() = t("Leo", "Daily")
    val reportWeekly get() = t("Wiki", "Weekly")
    val reportMonthly get() = t("Mwezi", "Monthly")

    // AI Assistant
    val aiTitle get() = t("Msaidizi wa AI", "AI Life Assistant")
    val aiSubtitle get() = t(
        "Anachambua data halisi uliyoingiza pekee — habuni kumbukumbu.",
        "Analyses only your real entered records — never invents data."
    )
    val aiPlaceholder get() = t("Uliza kuhusu malengo, fedha, afya au ratiba yako...", "Ask about your goals, finances, health or schedule...")
    val aiSend get() = t("Tuma", "Send")
    val aiClear get() = t("Safisha", "Clear")
    val aiQuick1 get() = t("Kazi ambazo hazijakamilika", "Unfinished tasks")
    val aiQuick2 get() = t("Vipaumbele vya leo", "Today's priorities")
    val aiQuick3 get() = t("Chambua fedha (TSh)", "Analyze finances (TSh)")
    val aiQuick4 get() = t("Mapitio ya malengo & afya", "Goals & health review")
    val aiPrompt1 get() = t(
        "Orodhesha kazi zangu ambazo hazijakamilika kutoka kwenye data yangu, na unishauri nianze na ipi leo.",
        "List my unfinished tasks from my recorded data and advise which one I should tackle first today."
    )
    val aiPrompt2 get() = t(
        "Nipendekezee vipaumbele 3 vya leo kulingana na kazi, vikumbusho, malengo, biashara na miradi yangu halisi.",
        "Suggest my top 3 priorities for today based strictly on my actual tasks, reminders, goals, business and projects."
    )
    val aiPrompt3 get() = t(
        "Fanya uchambuzi wa fedha zangu kwa TSh (mapato, matumizi, akiba, madeni na bajeti) na unipe ushauri wa kiutendaji.",
        "Analyze my finances in TSh (income, expenses, savings, debts and budgets) and give practical advice."
    )
    val aiPrompt4 get() = t(
        "Kagua maendeleo ya malengo yangu, hali yangu ya afya na miradi yangu. Usibuni takwimu yoyote isiyokuwepo.",
        "Review my goals progress, health logs and projects. Do not invent any missing data."
    )

    fun dayShort(dayOfWeek: Int): String = if (isSwahili) {
        when (dayOfWeek) {
            1 -> "Jtt"
            2 -> "Jmn"
            3 -> "Jmt"
            4 -> "Alh"
            5 -> "Ijm"
            6 -> "Jms"
            else -> "Jmp"
        }
    } else {
        when (dayOfWeek) {
            1 -> "Mon"
            2 -> "Tue"
            3 -> "Wed"
            4 -> "Thu"
            5 -> "Fri"
            6 -> "Sat"
            else -> "Sun"
        }
    }
}
