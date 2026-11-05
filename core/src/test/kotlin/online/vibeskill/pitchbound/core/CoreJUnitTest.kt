package online.vibeskill.pitchbound.core

import org.junit.jupiter.api.DynamicTest
import org.junit.jupiter.api.TestFactory

/** Runs every test in [CoreTests] under JUnit 5 (`./gradlew :core:test`). */
class CoreJUnitTest {
    @TestFactory
    fun core(): List<DynamicTest> = CoreTests.all.map { (name, fn) -> DynamicTest.dynamicTest(name) { fn() } }
}
