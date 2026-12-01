package com.monkee.iservplan

import com.monkee.iservplan.data.JsInjector
import com.monkee.iservplan.data.PlanParser
import com.monkee.iservplan.model.LessonStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlanParserAndInjectorTest {

    @Test
    fun `buildFilterScript embeds escaped courses and flags without leaked Kotlin templates`() {
        val script = JsInjector.buildFilterScript(
            courses = listOf("ph", "E1", "M3", "d3", "s", "F\"test"),
            darkMode = true,
            hideNav = true
        )

        assertTrue(script.contains("\"ph\""))
        assertTrue(script.contains("\"E1\""))
        assertTrue(script.contains("\"F\\\"test\""))
        assertTrue(script.contains("darkMode: true"))
        assertTrue(script.contains("hideNav: true"))
        assertFalse(script.contains("\$coursesJson"))
        assertFalse(script.contains("\$darkFlag"))
        assertFalse(script.contains("\$hideNavFlag"))
    }

    @Test
    fun `parseFilterStats parses valid and invalid json safely`() {
        val stats = PlanParser.parseFilterStats(
            """{"total":11,"cancelled":4,"changed":5,"scanned":20,"date":"01.12.2026"}"""
        )
        assertEquals(11, stats.total)
        assertEquals(4, stats.cancelled)
        assertEquals(5, stats.changed)
        assertEquals(20, stats.scanned)
        assertEquals("01.12.2026", stats.date)

        val fallback = PlanParser.parseFilterStats("not-json")
        assertEquals(0, fallback.total)
        assertEquals("", fallback.date)
    }

    @Test
    fun `parseWeeklyLessons maps statuses and fields correctly`() {
        val json = """
            [
              {"day":"Montag","period":"1. Std","course":"F","room":"2.10","status":"NORMAL","info":"12 F 2.10"},
              {"day":"Dienstag","period":"3. Std","course":"ph","room":"1.03","status":"CANCELLED","info":"12 ph 1.03 Entfall"},
              {"day":"Mittwoch","period":"5. Std","course":"E1","room":"3.01","status":"SUBSTITUTION","info":"12 E1 Vertr."}
            ]
        """.trimIndent()

        val lessons = PlanParser.parseWeeklyLessons(json)
        assertEquals(3, lessons.size)
        assertEquals("Montag", lessons[0].day)
        assertEquals(LessonStatus.NORMAL, lessons[0].status)
        assertEquals("2.10", lessons[0].room)

        assertEquals(LessonStatus.CANCELLED, lessons[1].status)
        assertEquals("ph", lessons[1].course)

        assertEquals(LessonStatus.SUBSTITUTION, lessons[2].status)
    }

    @Test
    fun `parseDiscoveredCourses filters blanks and keeps order`() {
        val list = PlanParser.parseDiscoveredCourses("""["ph", " ", "M3", "E1"]""")
        assertEquals(listOf("ph", "M3", "E1"), list)
    }

    @Test
    fun `parseCourseSuggestions and filterCourseSuggestions rank Leistungsfach and teacher options`() {
        val json = """
            [
              {"subject":"m1","teacher":"Sc","rooms":"1.04"},
              {"subject":"M1","teacher":"Ab","rooms":"1.01"},
              {"subject":"M2","teacher":"Cd","rooms":"1.02"},
              {"subject":"M3","teacher":"Ef","rooms":"1.03"},
              {"subject":"s3","teacher":"Hr","rooms":"SH1"},
              {"subject":"s3","teacher":"Mr","rooms":"SH2"}
            ]
        """.trimIndent()

        val all = PlanParser.parseCourseSuggestions(json)
        assertEquals(6, all.size)
        assertTrue(all[1].isLeistungsfach)
        assertFalse(all[0].isLeistungsfach)

        val mResults = PlanParser.filterCourseSuggestions("M", all)
        assertEquals(listOf("M1 (Ab)", "M2 (Cd)", "M3 (Ef)", "m1 (Sc)"), mResults.map { it.id })

        val s3Results = PlanParser.filterCourseSuggestions("s3", all)
        assertEquals(listOf("s3 (Hr)", "s3 (Mr)"), s3Results.map { it.id })

        val mrResults = PlanParser.filterCourseSuggestions("Mr", all)
        assertEquals(listOf("s3 (Mr)"), mrResults.map { it.id })
    }

    @Test
    fun `resolvePeriodTime extracts DOM times and falls back to AMGS schedule`() {
        val fromDom = PlanParser.resolvePeriodTime("03 09:45 11:15")
        assertEquals("09:45", fromDom.startTime)
        assertEquals("11:15", fromDom.endTime)
        assertEquals("3. Std.", fromDom.periodLabel)

        val spanBlock = PlanParser.resolvePeriodTime("1-2 07:55 08:40")
        assertEquals("07:55", spanBlock.startTime)
        assertEquals("09:30", spanBlock.endTime)
        assertEquals("1.–2. Std.", spanBlock.periodLabel)

        val endTimeOnlyRescue = PlanParser.resolvePeriodTime("01 08:40")
        assertEquals("07:55", endTimeOnlyRescue.startTime)
        assertEquals("08:40", endTimeOnlyRescue.endTime)

        val fallbackSingle = PlanParser.resolvePeriodTime("5")
        assertEquals("11:30", fallbackSingle.startTime)
        assertEquals("12:15", fallbackSingle.endTime)
        assertEquals("5. Std.", fallbackSingle.periodLabel)

        val fallbackDouble = PlanParser.resolvePeriodTime("10 - 11")
        assertEquals("16:05", fallbackDouble.startTime)
        assertEquals("17:35", fallbackDouble.endTime)
        assertEquals("10.–11. Std.", fallbackDouble.periodLabel)
    }

    @Test
    fun `summarizeDayStart calculates delayed start when early lessons cancel`() {
        val lessons = listOf(
            com.monkee.iservplan.model.Lesson(
                day = "Montag",
                period = "01 07:55 08:40",
                course = "ph",
                subject = "ph",
                teacher = "",
                room = "1.03",
                status = LessonStatus.CANCELLED
            ),
            com.monkee.iservplan.model.Lesson(
                day = "Montag",
                period = "03 09:45 11:15",
                course = "E1",
                subject = "E1",
                teacher = "",
                room = "3.01",
                status = LessonStatus.NORMAL
            ),
            com.monkee.iservplan.model.Lesson(
                day = "Montag",
                period = "05 11:30 12:15",
                course = "M3",
                subject = "M3",
                teacher = "",
                room = "2.05",
                status = LessonStatus.NORMAL
            )
        )

        val summary = PlanParser.summarizeDayStart(lessons)
        assertEquals("09:45", summary?.startTime)
        assertEquals("E1", summary?.firstCourse)
        assertTrue(summary?.isDelayed == true)
        assertFalse(summary?.allCancelled == true)

        val allCancelledSummary = PlanParser.summarizeDayStart(
            lessons.map { it.copy(status = LessonStatus.CANCELLED) }
        )
        assertTrue(allCancelledSummary?.allCancelled == true)
    }

    @Test
    fun `buildAvailableDays preserves all weekdays and resolvePreferredDay picks today`() {
        val tuesdayMissingLessons = listOf(
            com.monkee.iservplan.model.Lesson("Montag", "01", "ph", "ph", "", "1.03", LessonStatus.NORMAL),
            com.monkee.iservplan.model.Lesson("Mittwoch", "03", "E1", "E1", "", "3.01", LessonStatus.NORMAL)
        )
        val days = PlanParser.buildAvailableDays(tuesdayMissingLessons)
        assertEquals(listOf("Montag", "Dienstag", "Mittwoch", "Donnerstag", "Freitag"), days)

        val tuesday = java.time.LocalDate.of(2026, 12, 1) // Tuesday
        assertEquals("Dienstag", PlanParser.resolvePreferredDay(days, today = tuesday))

        val saturday = java.time.LocalDate.of(2026, 12, 5) // Saturday -> next school day Montag
        assertEquals("Montag", PlanParser.resolvePreferredDay(days, today = saturday))

        val dateOnlyDays = listOf("01.12.2026", "02.12.2026")
        assertEquals("01.12.2026", PlanParser.resolvePreferredDay(dateOnlyDays, today = tuesday))
    }

    @Test
    fun `calculateNextWakeAlarm handles cancellations, lead time, and day rollovers`() {
        val mondayTuesday = listOf(
            com.monkee.iservplan.model.Lesson("Montag", "01 07:55 08:40", "ph", "ph", "", "1.03", LessonStatus.CANCELLED),
            com.monkee.iservplan.model.Lesson("Montag", "03 09:45 11:15", "E1", "E1", "", "2.11", LessonStatus.NORMAL),
            com.monkee.iservplan.model.Lesson("Dienstag", "01 07:55 08:40", "M3", "M3", "", "2.05", LessonStatus.NORMAL),
            com.monkee.iservplan.model.Lesson("Mittwoch", "01 07:55 08:40", "EK", "EK", "", "2.11", LessonStatus.CANCELLED)
        )

        // Monday 06:00 -> 1st period cancelled, starts 09:45 minus 90 min = 08:15
        val earlyMonday = java.time.LocalDateTime.of(2026, 11, 30, 6, 0)
        val monAlarm = PlanParser.calculateNextWakeAlarm(mondayTuesday, leadMinutes = 90, now = earlyMonday)
        assertEquals("08:15", monAlarm?.wakeTimeText)
        assertEquals("Montag", monAlarm?.dayName)
        assertEquals("09:45", monAlarm?.schoolStartTime)
        assertEquals("E1", monAlarm?.firstCourse)
        assertTrue(monAlarm?.isDelayedByCancellation == true)

        // Monday 20:00 -> past Monday wake, schedules Tuesday 07:55 - 90 min = 06:25
        val mondayNight = java.time.LocalDateTime.of(2026, 11, 30, 20, 0)
        val tueAlarm = PlanParser.calculateNextWakeAlarm(mondayTuesday, leadMinutes = 90, now = mondayNight)
        assertEquals("06:25", tueAlarm?.wakeTimeText)
        assertEquals("Dienstag", tueAlarm?.dayName)
        assertEquals("07:55", tueAlarm?.schoolStartTime)
        assertFalse(tueAlarm?.isDelayedByCancellation == true)

        // Tuesday evening -> Wednesday is fully cancelled, skips to next Monday!
        val tuesdayNight = java.time.LocalDateTime.of(2026, 12, 1, 20, 0)
        val skipWed = PlanParser.calculateNextWakeAlarm(mondayTuesday, leadMinutes = 90, now = tuesdayNight)
        assertEquals("Montag", skipWed?.dayName)
        assertEquals("08:15", skipWed?.wakeTimeText)

        // Round-trip serialization preserves fields cleanly
        val roundTripped = PlanParser.parseWeeklyLessons(PlanParser.lessonsToJson(mondayTuesday))
        assertEquals(mondayTuesday.size, roundTripped.size)
        assertEquals("03 09:45 11:15", roundTripped[1].period)
        assertEquals(LessonStatus.CANCELLED, roundTripped[0].status)
    }

    @Test
    fun `calculateNextEveningCheckEpochMillis picks tonight before check hour and tomorrow after`() {
        val zone = java.time.ZoneId.of("Europe/Berlin")
        val beforeTenPm = java.time.LocalDateTime.of(2026, 12, 1, 20, 50)
        val sameNight = java.time.Instant.ofEpochMilli(
            PlanParser.calculateNextEveningCheckEpochMillis(22, 0, now = beforeTenPm, zoneId = zone)
        ).atZone(zone).toLocalDateTime()
        assertEquals(java.time.LocalDateTime.of(2026, 12, 1, 22, 0), sameNight)

        val afterTenPm = java.time.LocalDateTime.of(2026, 12, 1, 22, 5)
        val nextNight = java.time.Instant.ofEpochMilli(
            PlanParser.calculateNextEveningCheckEpochMillis(22, 0, now = afterTenPm, zoneId = zone)
        ).atZone(zone).toLocalDateTime()
        assertEquals(java.time.LocalDateTime.of(2026, 12, 2, 22, 0), nextNight)
    }
}
