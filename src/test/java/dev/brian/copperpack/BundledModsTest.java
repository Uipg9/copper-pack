package dev.brian.copperpack;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

class BundledModsTest {
	/** The bundled_mods list from gradle.properties, passed in by build.gradle. */
	private static List<String> gradleBundledMods() {
		String raw = System.getProperty("bundled_mods");
		assertNotNull(raw, "build.gradle must pass bundled_mods to the test JVM");
		return Arrays.stream(raw.split(",")).map(String::trim).toList();
	}

	private static String dependsBlock() throws IOException {
		String json;
		try (InputStream in = BundledModsTest.class.getResourceAsStream("/fabric.mod.json")) {
			assertNotNull(in, "fabric.mod.json missing from the test classpath");
			json = new String(in.readAllBytes(), StandardCharsets.UTF_8);
		}
		Matcher m = Pattern.compile("\"depends\"\\s*:\\s*\\{([^}]*)\\}").matcher(json);
		assertTrue(m.find(), "no \"depends\" block in fabric.mod.json");
		return m.group(1);
	}

	@Test
	void bundledModsMatchGradleProperties() {
		assertEquals(gradleBundledMods(),
			BundledMods.ALL.stream().map(BundledMods.Entry::modId).toList());
	}

	@Test
	void fabricModJsonDependsOnEveryBundledMod() throws IOException {
		String depends = dependsBlock();
		for (String mod : gradleBundledMods()) {
			assertTrue(depends.contains("\"" + mod + "\""),
				"fabric.mod.json depends is missing " + mod);
		}
	}

	@Test
	void modIdsAreUnique() {
		var ids = BundledMods.ALL.stream().map(BundledMods.Entry::modId).toList();
		assertEquals(ids.size(), new HashSet<>(ids).size());
	}

	@Test
	void eachMainItemLivesInItsOwnModNamespace() {
		for (var entry : BundledMods.ALL) {
			assertTrue(entry.mainItem().startsWith(entry.modId() + ":"),
				entry.mainItem() + " should be in namespace " + entry.modId());
		}
	}
}
