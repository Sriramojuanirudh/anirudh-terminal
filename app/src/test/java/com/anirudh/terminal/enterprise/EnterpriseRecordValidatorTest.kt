package com.anirudh.terminal.enterprise

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class EnterpriseRecordValidatorTest {
    @Test fun acceptsValidRecord() {
        assertNull(EnterpriseRecordValidator.validate("Batch A-104", "Received 24 units."))
    }

    @Test fun rejectsShortTitle() {
        assertEquals(
            "Record title must contain 2 to 72 characters.",
            EnterpriseRecordValidator.validate(" ", "")
        )
    }

    @Test fun rejectsLongTitle() {
        assertEquals(
            "Record title must contain 2 to 72 characters.",
            EnterpriseRecordValidator.validate("x".repeat(73), "")
        )
    }

    @Test fun rejectsControlCharacterInTitle() {
        assertEquals(
            "Record title contains unsupported characters.",
            EnterpriseRecordValidator.validate("Batch\nA", "")
        )
    }

    @Test fun acceptsNewlinesInDetails() {
        assertNull(EnterpriseRecordValidator.validate("Inspection", "Line one\nLine two"))
    }

    @Test fun rejectsOversizedDetails() {
        assertEquals(
            "Details must be 500 characters or fewer.",
            EnterpriseRecordValidator.validate("Inspection", "x".repeat(501))
        )
    }

    @Test fun rejectsUnsupportedControlCharacterInDetails() {
        assertEquals(
            "Details contain unsupported control characters.",
            EnterpriseRecordValidator.validate("Inspection", "bad\u0001value")
        )
    }
}
