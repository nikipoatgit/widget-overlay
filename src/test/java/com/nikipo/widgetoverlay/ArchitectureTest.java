package com.nikipo.widgetoverlay;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.library.Architectures.layeredArchitecture;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

/** Keeps the packages independent. docs/architecture.md shows the same rules as a picture. */
class ArchitectureTest {

    private static final String BASE = "com.nikipo.widgetoverlay";

    private final JavaClasses classes = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS).importPackages(BASE);

    @Test
    void packagesHaveNoCircularDependencies() {
        slices().matching(BASE + ".(**)").should().beFreeOfCycles().check(classes);
    }

    @Test
    void packagesOnlyUseThoseBelowThem() {
        layeredArchitecture().consideringOnlyDependenciesInAnyPackage(BASE + "..")
                .layer("start").definedBy(BASE)
                .layer("ui").definedBy(BASE + ".ui")
                .layer("ui.page").definedBy(BASE + ".ui.page")
                .layer("ui.control").definedBy(BASE + ".ui.control")
                .layer("editor").definedBy(BASE + ".overlay.editor..")
                .layer("export").definedBy(BASE + ".export")
                .layer("export.model").definedBy(BASE + ".export.model")
                .layer("project").definedBy(BASE + ".project")
                .layer("overlay").definedBy(BASE + ".overlay")
                .layer("style families").definedBy(BASE + ".overlay.style.*")
                .layer("style").definedBy(BASE + ".overlay.style")
                .layer("widget").definedBy(BASE + ".overlay.widget")
                .layer("overlay.model").definedBy(BASE + ".overlay.model")
                .layer("media").definedBy(BASE + ".media")
                .layer("telemetry").definedBy(BASE + ".telemetry..")
                .layer("settings").definedBy(BASE + ".settings")
                .layer("update").definedBy(BASE + ".update")
                .layer("util").definedBy(BASE + ".util")
                .whereLayer("start").mayNotBeAccessedByAnyLayer()
                .whereLayer("ui.page").mayNotBeAccessedByAnyLayer()
                .whereLayer("ui").mayOnlyBeAccessedByLayers("start", "ui.page")
                .whereLayer("editor").mayOnlyBeAccessedByLayers("ui.page")
                .whereLayer("ui.control").mayOnlyBeAccessedByLayers("ui", "ui.page", "editor")
                .whereLayer("export").mayOnlyBeAccessedByLayers("start", "ui.page")
                .whereLayer("project").mayOnlyBeAccessedByLayers("ui", "ui.page", "editor", "export")
                .whereLayer("overlay").mayOnlyBeAccessedByLayers("editor", "export")
                .whereLayer("style families").mayOnlyBeAccessedByLayers("overlay")
                .whereLayer("style").mayOnlyBeAccessedByLayers("overlay", "style families")
                .whereLayer("settings").mayOnlyBeAccessedByLayers("ui", "ui.page", "ui.control", "editor")
                .whereLayer("update").mayOnlyBeAccessedByLayers("ui")
                .whereLayer("update").mayOnlyAccessLayers("widget", "util")
                .check(classes);
    }

    @Test
    void styleFamiliesDoNotUseEachOther() {
        slices().matching(BASE + ".overlay.style.(*)").should().notDependOnEachOther().check(classes);
    }
}
