package com.examcountdown.app.domain

object LectureSlotRules {
    fun isValid(slot: ParsedLectureSlot): Boolean =
        slot.dayOfWeek in 1..7 && slot.startMinute in 0..1439 && slot.endMinute in 1..1440 &&
                slot.startMinute < slot.endMinute && slot.title.isNotBlank()
}
