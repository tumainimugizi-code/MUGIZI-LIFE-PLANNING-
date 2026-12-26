package com.example

import com.example.data.DateUtils
import com.example.data.GoalModel
import com.example.ui.i18n.AppStrings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MyLifeLogicTest {

    @Test
    fun goalNormalizeStatus_enforcesCompletionAndProgressConsistency() {
        assertEquals(0 to false, GoalModel.normalizeStatus(0, false))
        assertEquals(50 to false, GoalModel.normalizeStatus(50, false))
        assertEquals(99 to false, GoalModel.normalizeStatus(99, false))
        assertEquals(100 to true, GoalModel.normalizeStatus(100, false))
        assertEquals(100 to true, GoalModel.normalizeStatus(120, false))
        assertEquals(100 to true, GoalModel.normalizeStatus(35, true))
        assertEquals(100 to true, GoalModel.normalizeStatus(0, true))
        assertEquals(0 to false, GoalModel.normalizeStatus(-15, false))
    }

    @Test
    fun dateUtils_validatesIsoDateAndTime() {
        assertTrue(DateUtils.isValidIsoDate("2027-01-15"))
        assertTrue(DateUtils.isValidIsoDate("2026-12-31"))
        assertFalse(DateUtils.isValidIsoDate("2027/01/15"))
        assertFalse(DateUtils.isValidIsoDate("27-01-15"))
        assertFalse(DateUtils.isValidIsoDate(""))

        assertTrue(DateUtils.isValidTime("00:00"))
        assertTrue(DateUtils.isValidTime("09:30"))
        assertTrue(DateUtils.isValidTime("23:59"))
        assertFalse(DateUtils.isValidTime("24:00"))
        assertFalse(DateUtils.isValidTime("29:15"))
        assertFalse(DateUtils.isValidTime("9:30"))
        assertFalse(DateUtils.isValidTime("12:60"))
    }

    @Test
    fun dateUtils_formatsTanzanianShillings() {
        assertEquals("TSh 0", DateUtils.formatTsh(0L))
        assertEquals("TSh 25,000", DateUtils.formatTsh(25000L))
        assertEquals("TSh 1,250,000", DateUtils.formatTsh(1250000L))
    }

    @Test
    fun dateUtils_returnsValidDayOfWeekAndHeaders() {
        val dow = DateUtils.todayDayOfWeek()
        assertTrue(dow in 1..7)
        assertTrue(DateUtils.formattedHeaderDate("sw").isNotBlank())
        assertTrue(DateUtils.formattedHeaderDate("en").isNotBlank())
        assertTrue(DateUtils.isValidIsoDate(DateUtils.todayIso()))
    }

    @Test
    fun appStrings_supportsKiswahiliAndEnglish() {
        val sw = AppStrings(isSwahili = true)
        val en = AppStrings(isSwahili = false)
        assertEquals("Nyumbani", sw.navHome)
        assertEquals("Home", en.navHome)
        assertEquals("Ondoka", sw.signOut)
        assertEquals("Sign Out", en.signOut)
    }
}
