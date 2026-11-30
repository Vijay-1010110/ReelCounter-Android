package com.reelcounter.app.domain.compliance

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayStoreDocumentsTest {

    @Test
    fun allLegalDocumentsHaveHttpsLinksAndSections() {
        LegalDocumentType.entries.forEach { type ->
            val doc = PlayStoreDocuments.getDocument(type)
            assertTrue("Document ${type.id} missing sections", doc.sections.isNotEmpty())
            assertTrue("Live URL must be HTTPS: ${doc.liveUrl}", doc.liveUrl.startsWith("https://"))
            assertTrue("GitHub URL must be HTTPS: ${doc.gitHubMirrorUrl}", doc.gitHubMirrorUrl.startsWith("https://"))
            doc.sections.forEach { section ->
                assertFalse("Empty heading in ${type.id}", section.heading.isBlank())
                assertFalse("Empty body in ${type.id}", section.body.isBlank())
            }
        }
    }

    @Test
    fun prominentDisclosuresContainClearPurposeAndNeverCollectedPromise() {
        ProminentDisclosureKind.entries.forEach { kind ->
            assertFalse(kind.badge.isBlank())
            assertFalse(kind.title.isBlank())
            assertFalse(kind.summary.isBlank())
            assertTrue(kind.bulletPoints.isNotEmpty())
            assertFalse(kind.neverCollected.isBlank())
            assertFalse(kind.confirmLabel.isBlank())
        }
    }
}
