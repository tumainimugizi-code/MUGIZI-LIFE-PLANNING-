package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfileModel(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val preferredLanguage: String = "sw",
    val themeMode: String = "system",
    val soundEnabled: Boolean = true,
    val familyId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GoalModel(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val category: String = "PERSONAL",
    val targetDate: String = "2027-12-31",
    val progressPercent: Int = 0,
    val notes: String = "",
    val completed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    companion object {
        /** Enforces 1:1 consistency between progressPercent and completed matching firestore.rules. */
        fun normalizeStatus(progress: Int, completed: Boolean): Pair<Int, Boolean> {
            val clamped = progress.coerceIn(0, 100)
            return if (completed || clamped >= 100) {
                100 to true
            } else {
                clamped to false
            }
        }
    }
}

@Keep
@IgnoreExtraProperties
data class TaskModel(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val priority: String = "HIGH",
    val dayOfWeek: Int = 1,
    val scheduledDate: String = "",
    val scheduledTime: String = "09:00",
    val recurrence: String = "NONE",
    val category: String = "PERSONAL",
    val completed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ReminderModel(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val message: String = "",
    val scheduledDate: String = "",
    val hour: Int = 8,
    val minute: Int = 0,
    val repeatInterval: String = "DAILY",
    val soundEnabled: Boolean = true,
    val enabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TransactionModel(
    @DocumentId val id: String = "",
    val userId: String = "",
    val type: String = "EXPENSE",
    val category: String = "General",
    val title: String = "",
    val amountTsh: Long = 0L,
    val date: String = "",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BudgetModel(
    @DocumentId val id: String = "",
    val userId: String = "",
    val category: String = "",
    val monthlyLimitTsh: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class HealthLogModel(
    @DocumentId val id: String = "",
    val userId: String = "",
    val date: String = "",
    val waterGlasses: Int = 0,
    val sleepHours: Double = 7.0,
    val exerciseMinutes: Int = 0,
    val mealsCount: Int = 0,
    val mood: String = "GOOD",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BusinessEntryModel(
    @DocumentId val id: String = "",
    val userId: String = "",
    val itemName: String = "",
    val entryType: String = "SALE",
    val quantity: Int = 1,
    val amountTsh: Long = 0L,
    val customerOrNote: String = "",
    val date: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ProjectModel(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val projectType: String = "CONSTRUCTION",
    val location: String = "",
    val budgetTsh: Long = 0L,
    val spentTsh: Long = 0L,
    val progressPercent: Int = 0,
    val nextMilestone: String = "",
    val status: String = "ACTIVE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AiMessageModel(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fromUser: Boolean = true,
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FamilyGroupModel(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val name: String = "",
    val inviteCode: String = "",
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FamilyMemberModel(
    @DocumentId val id: String = "",
    val memberUid: String = "",
    val ownerId: String = "",
    val displayName: String = "",
    val role: String = "ADULT",
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
