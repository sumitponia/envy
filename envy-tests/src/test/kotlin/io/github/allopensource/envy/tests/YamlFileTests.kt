package io.github.allopensource.envy.tests

import io.github.allopensource.envy.Envy
import io.github.allopensource.envy.EnvyLoaderException
import io.github.allopensource.envy.EnvyValues
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import kotlin.test.assertNull
import kotlin.test.assertTrue

class YamlFileTests {

    @Test
    fun `default load reads application yaml and ignores application yml`() {
        assertTrue(EnvyValues.read("yamlOnlyString") == "from-yaml")
        assertNull(EnvyValues.read("ymlOnlyString"))

        val config = Envy.load<ConfigFromApplicationYaml>()
        assertTrue(config == Envy.load<ConfigFromApplicationYaml>())
        assertTrue(config == Envy.load<ConfigFromApplicationYaml>(""))
        assertTrue(config == Envy.load<ConfigFromApplicationYaml>("   "))
        assertTrue(config.yamlOnlyString == "from-yaml")
        assertTrue(config.yamlOverriddenByEnv == "from-env")
        assertTrue(config.yamlBeatsDefault == "from-yaml")
        assertTrue(config.defaultWhenMissingFromYaml == "from-default")
        assertTrue(config.yamlNullKey == "from-default")
        assertNull(config.yamlNullableMissing)
        assertTrue(config.yamlInt == 8080)
        assertTrue(config.yamlQuoted == "hello: # world")
        assertTrue(config.yamlEmpty == "")
    }

    @Test
    fun `explicit file is selected trimmed and cached separately from the default file`() {
        val named = Envy.load<ConfigFromNamedYaml>("service.yaml")
        assertTrue(named == Envy.load<ConfigFromNamedYaml>("  /service.yaml  "))
        assertTrue(named.namedYamlString == "from-service")
        assertTrue(named.namedYamlOverriddenByEnv == "from-env")
        assertTrue(named.namedYamlMissing == "from-default")

        val fromApplication = Envy.load<ConfigFromMissingNamedYaml>()
        val fromService = Envy.load<ConfigFromMissingNamedYaml>("service.yaml")
        assertTrue(fromApplication.yamlOnlyString == "from-yaml")
        assertTrue(fromService.yamlOnlyString == "from-default")
        assertTrue(fromApplication != fromService)
    }

    @Test
    fun `explicit file name is used exactly`() {
        assertTrue(Envy.load<YamlFileScenario>("only-explicit.yml").scenarioValue == "from-yml-only")
        assertNotFound("only-explicit.yaml")

        assertTrue(Envy.load<YamlFileScenario>("paired.yaml").scenarioValue == "from-paired-yaml")
        assertTrue(Envy.load<YamlFileScenario>("paired.yml").scenarioValue == "from-paired-yml")
        assertTrue(Envy.load<YamlFileScenario>("dir/scenario.yaml").scenarioValue == "from-dir")
    }

    @Test
    fun `explicit file supplies typed scalars and lists`() {
        val config = Envy.load<YamlFileScenario>("scalars.yaml")
        assertTrue(config == Envy.load<YamlFileScenario>("scalars.yaml"))
        assertTrue(config.scenarioValue == "single: quoted")
        assertTrue(config.scenarioDefaulted == "from-file")
        assertTrue(config.scenarioInt == 7)
        assertTrue(config.scenarioFlag == true)
        assertTrue(config.scenarioEnum == YamlLevel.HIGH)
        assertTrue(config.scenarioList == listOf("a", "b"))
        assertNull(EnvyValues.read("scenarioValue"))
    }

    @Test
    fun `null and empty yaml scalars are absent`() {
        val config = Envy.load<YamlFileScenario>("nulls.yaml")
        assertNull(config.scenarioValue)
        assertTrue(config.scenarioDefaulted == "from-default")
        assertNull(config.scenarioInt)
        assertNull(config.scenarioFlag)
        assertNull(config.scenarioEnum)
        assertNull(config.scenarioList)
    }

    @Test
    fun `empty explicit file is present and supplies no values`() {
        val config = Envy.load<YamlFileScenario>("empty-explicit.yaml")
        assertTrue(config == Envy.load<YamlFileScenario>("empty-explicit.yaml"))
        assertNull(config.scenarioValue)
        assertTrue(config.scenarioDefaulted == "from-default")

        val missingValue = assertThrows<EnvyLoaderException> {
            Envy.load<YamlRequiredScenario>("empty-explicit.yaml")
        }
        assertTrue(!messages(missingValue).contains("was not found"))
    }

    @Test
    fun `flow mapping is a flat document`() {
        assertTrue(Envy.load<YamlFileScenario>("flow.yaml").scenarioValue == "from-flow")
    }

    @Test
    fun `missing explicit file fails on every load`() {
        assertNotFound("missing-config.yaml")
        assertNotFound("/missing-config.yaml")
        val again = assertThrows<EnvyLoaderException> {
            EnvyValues.read("scenarioValue", "missing-config.yaml")
        }
        assertTrue(messages(again).contains("Classpath resource \"missing-config.yaml\" was not found"))
    }

    @Test
    fun `invalid explicit files are rejected`() {
        assertInvalid("invalid-syntax.yaml", "Invalid invalid-syntax.yaml")
        assertInvalid("multiple-documents.yaml", "multiple documents are not supported")
        assertInvalid("root-list.yaml", "expected a flat mapping of scalars")
        assertInvalid("root-scalar.yaml", "expected a flat mapping of scalars")
        assertInvalid("nested.yaml", "only scalar values are supported")
        assertInvalid("list-value.yaml", "only scalar values are supported")
        assertInvalid("multiline.yaml", "multiline scalars are not supported")
        assertInvalid("folded.yaml", "multiline scalars are not supported")
        assertInvalid("duplicate-keys.yaml", "duplicate")
        assertInvalid("bad-int.yaml", "nope")
        assertInvalid("bad-enum.yaml", "NOPE")
    }

    private fun assertNotFound(file: String) {
        val error = assertThrows<EnvyLoaderException> { Envy.load<YamlFileScenario>(file) }
        assertTrue(messages(error).contains("was not found"))
        assertTrue(messages(error).contains(file.trim().removePrefix("/")))
    }

    private fun assertInvalid(file: String, detail: String) {
        val error = assertThrows<EnvyLoaderException> { Envy.load<YamlFileScenario>(file) }
        val text = messages(error)
        assertTrue(text.contains(detail), text)
        assertTrue(!text.contains("was not found"), text)
    }

    private fun messages(error: Throwable): String {
        val parts = mutableListOf<String>()
        var current: Throwable? = error
        while (current != null) {
            current.message?.let { parts.add(it) }
            current = current.cause
        }
        return parts.joinToString("\n")
    }
}
