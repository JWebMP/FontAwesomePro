package com.jwebmp.plugins.fontawesome5pro.tests;

import com.jwebmp.core.Page;
import com.jwebmp.core.base.angular.client.annotations.typescript.TsDependency;
import com.jwebmp.core.plugins.PluginInformation;
import com.jwebmp.plugins.fontawesome5.config.FontAwesome5PageConfigurator;
import com.jwebmp.plugins.fontawesome5.options.IconFamily;
import com.jwebmp.plugins.fontawesome5.options.IconVariant;
import com.jwebmp.plugins.fontawesome5pro.FontAwesome5ProPageConfigurator;
import com.jwebmp.plugins.fontawesome5pro.IFontAwesomeFamilyIcon;
import com.jwebmp.plugins.fontawesome5pro.implementations.FontAwesomeNpmrcConfigurator;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Keeps the Pro family enums and the package selection in step with the Font Awesome release. {@code scripts/icon-catalog.json}
 * is the catalog the enums are generated from ({@code scripts/generate-icon-enums.py}, from api.fontawesome.com). The
 * {@code @fortawesome/*pro*} and Pro+ packages need a Font Awesome Pro token, so they cannot be downloaded and compared
 * here; the test therefore pins the catalog, enum, version and package naming against each other.
 */
class ProCatalogAndConfiguratorTest {

    private static String version;
    /** family -> style -> names. */
    private static final Map<String, Map<String, Set<String>>> families = new LinkedHashMap<>();

    private Set<IconFamily> originalFamilies;
    private boolean originalAll;
    private String originalKit;
    private String originalFreeKit;
    private String originalKey;

    @BeforeAll
    static void loadCatalog() {
        List<String> lines;
        try {
            lines = Files.readAllLines(Path.of("scripts", "icon-catalog.json"), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        // json.dumps(indent=2): version at 2 spaces, family at 4, style at 6, names at 8
        Pattern versionLine = Pattern.compile("^ {2}\"version\": \"([^\"]+)\",$");
        Pattern familyLine = Pattern.compile("^ {4}\"([a-z-]+)\": \\{$");
        Pattern styleLine = Pattern.compile("^ {6}\"([a-z]+)\": \\[$");
        Pattern nameLine = Pattern.compile("^ {8}\"([^\"]+)\",?$");
        Map<String, Set<String>> family = null;
        Set<String> style = null;
        for (String line : lines) {
            Matcher m;
            if ((m = versionLine.matcher(line)).matches()) {
                version = m.group(1);
            } else if ((m = familyLine.matcher(line)).matches()) {
                family = new LinkedHashMap<>();
                families.put(m.group(1), family);
            } else if (family != null && (m = styleLine.matcher(line)).matches()) {
                style = new LinkedHashSet<>();
                family.put(m.group(1), style);
            } else if (style != null && (m = nameLine.matcher(line)).matches()) {
                style.add(m.group(1));
            }
        }
        assertNotNull(version);
        assertEquals(24, families.size(), "the 24 Pro and Pro+ families of the release");
    }

    @BeforeEach
    void remember() {
        originalFamilies = EnumSet.noneOf(IconFamily.class);
        originalFamilies.addAll(FontAwesome5ProPageConfigurator.getEnabledFamilies().isEmpty()
                ? Set.of()
                : FontAwesome5ProPageConfigurator.getEnabledFamilies());
        originalAll = FontAwesome5ProPageConfigurator.isEnableAllProVariants();
        originalKit = FontAwesome5ProPageConfigurator.getKitCode();
        originalFreeKit = FontAwesome5PageConfigurator.getKitCode();
        originalKey = FontAwesome5ProPageConfigurator.getProKey();
        FontAwesome5ProPageConfigurator.setKitCode("");
        FontAwesome5ProPageConfigurator.setEnableAllProVariants(false);
        FontAwesome5ProPageConfigurator.setProKey(null);
        for (IconFamily family : IconFamily.values()) {
            FontAwesome5ProPageConfigurator.disableFamily(family);
        }
    }

    @AfterEach
    void restore() {
        for (IconFamily family : IconFamily.values()) {
            FontAwesome5ProPageConfigurator.disableFamily(family);
        }
        originalFamilies.forEach(FontAwesome5ProPageConfigurator::enableFamily);
        FontAwesome5ProPageConfigurator.setEnableAllProVariants(originalAll);
        FontAwesome5ProPageConfigurator.setKitCode(originalKit);
        FontAwesome5PageConfigurator.setKitCode(originalFreeKit);
        FontAwesome5ProPageConfigurator.setProKey(originalKey);
    }

    private static List<String> proDependencies() {
        Page<?> page = new Page<>();
        new FontAwesome5ProPageConfigurator().configureAngular(page);
        return page.getBody().getConfigurations(TsDependency.class, false).stream()
                .filter(d -> d.value().startsWith("@fortawesome/"))
                .map(d -> d.value() + " " + d.version())
                .sorted()
                .toList();
    }

    private static String enumName(String family) {
        StringBuilder title = new StringBuilder();
        for (String part : family.split("-")) {
            title.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
        }
        return "com.jwebmp.plugins.fontawesome5pro.FontAwesome" + title + "Icons";
    }

    private static IconFamily iconFamily(String family) {
        StringBuilder name = new StringBuilder();
        for (String part : family.split("-")) {
            if (name.length() > 0) {
                name.append('_');
            }
            name.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
        }
        return IconFamily.valueOf(name.toString());
    }

    private static IconVariant variant(String style) {
        return IconVariant.valueOf(Character.toUpperCase(style.charAt(0)) + style.substring(1));
    }

    @Test
    void everyFamilyEnumEqualsItsCatalogAndKeepsItsFamilyAndStyles() throws Exception {
        for (var entry : families.entrySet()) {
            Class<?> type = Class.forName(enumName(entry.getKey()));
            assertTrue(type.isEnum() && IFontAwesomeFamilyIcon.class.isAssignableFrom(type), type.getName());
            Set<String> expected = entry.getValue().values().iterator().next();
            for (Set<String> other : entry.getValue().values()) {
                assertEquals(expected, other, entry.getKey() + ": styles must share one membership");
            }
            Set<String> actual = new LinkedHashSet<>();
            for (Object constant : type.getEnumConstants()) {
                IFontAwesomeFamilyIcon icon = (IFontAwesomeFamilyIcon) constant;
                assertTrue(actual.add(icon.name().replace("$", "").replace('_', '-')), icon.name());
                assertEquals(iconFamily(entry.getKey()), icon.getFamily(), icon.name());
                Set<IconVariant> styles = new TreeSet<>();
                entry.getValue().keySet().forEach(s -> styles.add(variant(s)));
                assertEquals(styles, new TreeSet<>(icon.getSupportedVariants()), type.getSimpleName() + "." + icon.name());
            }
            Set<String> notInCatalog = new LinkedHashSet<>(actual);
            notInCatalog.removeAll(expected);
            Set<String> notInEnum = new LinkedHashSet<>(expected);
            notInEnum.removeAll(actual);
            assertTrue(notInCatalog.isEmpty(), type.getSimpleName() + " constants absent from the catalog: " + notInCatalog);
            assertTrue(notInEnum.isEmpty(), type.getSimpleName() + " catalog icons without a constant (regenerate): " + notInEnum);
        }
    }

    @Test
    void pluginAndPackageVersionsAreTheCatalogRelease() {
        assertEquals(version, FontAwesome5ProPageConfigurator.class.getAnnotation(PluginInformation.class).pluginVersion());
        FontAwesome5ProPageConfigurator.enableFamily(IconFamily.Classic);
        assertEquals(List.of("@fortawesome/pro-solid-svg-icons ^" + version), proDependencies());
    }

    @Test
    void eachEnabledFamilyContributesItsOwnPackageNamedAfterTheCatalogStyle() {
        // Pro+ packages are named <family>-<style>-svg-icons after the single style of the family
        List<String> mismatches = new ArrayList<>();
        for (var entry : families.entrySet()) {
            Map<String, Set<String>> styles = entry.getValue();
            if (styles.size() != 1) {
                continue;
            }
            IconFamily family = iconFamily(entry.getKey());
            for (IconFamily other : IconFamily.values()) {
                FontAwesome5ProPageConfigurator.disableFamily(other);
            }
            FontAwesome5ProPageConfigurator.enableFamily(family);
            List<String> deps = proDependencies();
            String expected = "@fortawesome/" + entry.getKey() + "-" + styles.keySet().iterator().next() + "-svg-icons ^" + version;
            if (!deps.equals(List.of(expected))) {
                mismatches.add(family + ": " + deps + " but expected " + expected);
            }
        }
        assertTrue(mismatches.isEmpty(), mismatches.toString());
    }

    @Test
    void nothingIsAddedWhenNoFamilyIsEnabled() {
        assertEquals(List.of(), proDependencies());
    }

    @Test
    void enablingAllProVariantsAddsEveryWeightOfTheClassicAndSharpFamilies() {
        FontAwesome5ProPageConfigurator.setEnableAllProVariants(true);
        assertTrue(FontAwesome5ProPageConfigurator.isEnableAllProVariants());
        List<String> deps = proDependencies();
        for (String weight : List.of("solid", "regular", "light", "thin")) {
            assertTrue(deps.contains("@fortawesome/pro-" + weight + "-svg-icons ^" + version), deps.toString());
            assertTrue(deps.contains("@fortawesome/sharp-" + weight + "-svg-icons ^" + version), deps.toString());
        }
        assertTrue(deps.contains("@fortawesome/pro-duotone-svg-icons ^" + version), deps.toString());
        assertTrue(deps.contains("@fortawesome/sharp-duotone-solid-svg-icons ^" + version), deps.toString());
        assertEquals(10, deps.size(), deps.toString());
    }

    @Test
    void kitModeInjectsTheKitScriptAndSkipsTheNpmPackagesOfBothConfigurators() {
        FontAwesome5ProPageConfigurator.enableFamily(IconFamily.Classic);
        FontAwesome5ProPageConfigurator.setKitCode("abc123def4");
        assertEquals("abc123def4", FontAwesome5ProPageConfigurator.getKitCode());
        assertEquals("abc123def4", FontAwesome5PageConfigurator.getKitCode(), "the free configurator must skip its packages too");

        Page<?> page = new Page<>();
        assertSame(page, new FontAwesome5ProPageConfigurator().configure(page));
        String html = page.toString(true);
        assertTrue(html.contains("https://kit.fontawesome.com/abc123def4.js"), html);
        assertTrue(html.contains("crossorigin=\"anonymous\""), html);
        assertEquals(List.of(), proDependencies());
    }

    @Test
    void withoutAKitNoScriptIsInjected() {
        Page<?> page = new Page<>();
        new FontAwesome5ProPageConfigurator().configure(page);
        assertFalse(page.toString(true).contains("kit.fontawesome.com"));
    }

    @Test
    void familyFlagsCanBeEnabledAndDisabled() {
        assertFalse(FontAwesome5ProPageConfigurator.isFamilyEnabled(IconFamily.Vellum));
        FontAwesome5ProPageConfigurator.enableFamily(IconFamily.Vellum);
        assertTrue(FontAwesome5ProPageConfigurator.isFamilyEnabled(IconFamily.Vellum));
        assertEquals(Set.of(IconFamily.Vellum), FontAwesome5ProPageConfigurator.getEnabledFamilies());
        FontAwesome5ProPageConfigurator.disableFamily(IconFamily.Vellum);
        assertFalse(FontAwesome5ProPageConfigurator.isFamilyEnabled(IconFamily.Vellum));
    }

    @Test
    void theNpmrcPointsTheScopeAtTheFontAwesomeRegistryOnlyWhenAProKeyIsSet() {
        FontAwesomeNpmrcConfigurator npmrc = new FontAwesomeNpmrcConfigurator();
        assertEquals(Set.of(), npmrc.lines(), "without a Pro key no registry or token may be written");

        FontAwesome5ProPageConfigurator.setProKey("");
        assertEquals(Set.of(), npmrc.lines());

        FontAwesome5ProPageConfigurator.setProKey("test-token-not-a-real-key");
        assertEquals("test-token-not-a-real-key", FontAwesome5ProPageConfigurator.getProKey());
        String text = String.join("\n", npmrc.lines());
        assertTrue(text.contains("@fortawesome:registry=https://npm.fontawesome.com/"), text);
        assertTrue(text.contains("//npm.fontawesome.com/:_authToken=test-token-not-a-real-key"), text);
    }
}
