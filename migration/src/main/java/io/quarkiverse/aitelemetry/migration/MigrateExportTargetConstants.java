package io.quarkiverse.aitelemetry.migration;

import java.util.Set;

import org.openrewrite.ExecutionContext;
import org.openrewrite.Recipe;
import org.openrewrite.TreeVisitor;
import org.openrewrite.java.JavaIsoVisitor;
import org.openrewrite.java.tree.J;
import org.openrewrite.java.tree.TypeTree;
import org.openrewrite.java.tree.TypeUtils;

/**
 * Renames typed Langfuse export targets and member imports before moving the enum into core.
 * Other enums with an {@code ALL} constant keep their original values.
 */
public final class MigrateExportTargetConstants extends Recipe {
    private static final Set<String> OLD_TYPES = Set.of(
            "io.quarkiverse.langfuse.deployment.config.LangfuseOtelBuildTimeConfig$ExportTarget",
            "io.quarkiverse.aitelemetry.langfuse.deployment.config.LangfuseOtelBuildTimeConfig$ExportTarget");
    private static final String NEW_TYPE = "io.quarkiverse.aitelemetry.core.config.ExportTarget";

    /** {@inheritDoc} */
    @Override
    public String getDisplayName() {
        return "Migrate Langfuse export target constants";
    }

    /** {@inheritDoc} */
    @Override
    public String getDescription() {
        return "Rename enum constants before moving their type and redirect member imports in Java and Kotlin.";
    }

    private static String migrateConstant(String name) {
        return switch (name) {
            case "LANGFUSE_ONLY" -> "DEFAULT_EXPORTER";
            case "ALL" -> "ADDITIONAL_EXPORTER";
            default -> name;
        };
    }

    /** {@inheritDoc} */
    @Override
    public TreeVisitor<?, ExecutionContext> getVisitor() {
        return new JavaIsoVisitor<>() {
            @Override
            public J.Import visitImport(J.Import memberImport, ExecutionContext ctx) {
                var name = memberImport.getQualid();
                if ((name.getTarget() instanceof J.FieldAccess owner) && OLD_TYPES.stream()
                        .map(type -> type.replace('$', '.'))
                        .anyMatch(owner::isFullyQualifiedClassReference)) {
                    return memberImport.withQualid(name.withTarget(TypeTree.build(NEW_TYPE))
                            .withName(name.getName()
                                    .withSimpleName(migrateConstant(name.getSimpleName()))));
                }
                return memberImport;
            }

            @Override
            public J.Identifier visitIdentifier(J.Identifier identifier, ExecutionContext ctx) {
                var field = identifier.getFieldType();
                if ((field != null) && OLD_TYPES.stream()
                        .anyMatch(type -> TypeUtils.isOfClassType(field.getOwner(), type))) {
                    var replacement = migrateConstant(identifier.getSimpleName());
                    return identifier.withSimpleName(replacement)
                            .withFieldType(field.withName(replacement));
                }
                return identifier;
            }
        };
    }
}
