package com.example

import com.example.update.UpdateChecker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateCheckerTest {

  @Test
  fun compareSemanticVersions_ordersVersionsCorrectly() {
    assertEquals(0, UpdateChecker.compareSemanticVersions("1.0.0", "1.0.0"))
    assertEquals(0, UpdateChecker.compareSemanticVersions("1.0.0", "v1.0.0"))
    assertTrue(UpdateChecker.compareSemanticVersions("1.0.0", "1.0.1") < 0)
    assertTrue(UpdateChecker.compareSemanticVersions("1.0.2", "1.0.10") < 0)
    assertTrue(UpdateChecker.compareSemanticVersions("1.0.9", "1.1.0") < 0)
    assertTrue(UpdateChecker.compareSemanticVersions("1.9.9", "2.0.0") < 0)
    assertTrue(UpdateChecker.compareSemanticVersions("2.0.0", "1.5.0") > 0)
  }

  @Test
  fun isValidGithubRepo_rejectsPlaceholdersAndInvalidSlugs() {
    assertTrue(UpdateChecker.isValidGithubRepo("ritamkumar/LiteKeys"))
    assertTrue(UpdateChecker.isValidGithubRepo("my-org/lite_keys.android"))
    assertFalse(UpdateChecker.isValidGithubRepo(""))
    assertFalse(UpdateChecker.isValidGithubRepo("OWNER/LiteKeys"))
    assertFalse(UpdateChecker.isValidGithubRepo("https://github.com/user/repo"))
    assertFalse(UpdateChecker.isValidGithubRepo("user/repo/extra"))
  }

  @Test
  fun validateGithubUrl_allowsOnlyHttpsGithubHost() {
    val fallback = "https://github.com/user/LiteKeys/releases/latest"
    assertEquals(
      "https://github.com/user/LiteKeys/releases/tag/v1.0.1",
      UpdateChecker.validateGithubUrl("https://github.com/user/LiteKeys/releases/tag/v1.0.1", fallback),
    )
    assertEquals(fallback, UpdateChecker.validateGithubUrl("http://github.com/user/LiteKeys", fallback))
    assertEquals(fallback, UpdateChecker.validateGithubUrl("https://evil.example.com/fake.apk", fallback))
    assertEquals(fallback, UpdateChecker.validateGithubUrl("javascript:alert(1)", fallback))
    assertEquals(fallback, UpdateChecker.validateGithubUrl("", fallback))
  }
}
