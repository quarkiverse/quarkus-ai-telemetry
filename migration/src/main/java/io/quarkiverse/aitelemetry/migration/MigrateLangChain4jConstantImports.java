package io.quarkiverse.aitelemetry.migration;

import java.util.Set;

import org.openrewrite.ExecutionContext;
import org.openrewrite.Recipe;
import org.openrewrite.TreeVisitor;
import org.openrewrite.java.JavaIsoVisitor;
import org.openrewrite.java.tree.J;
import org.openrewrite.java.tree.TypeTree;

/**
 * Moves member imports before ChangeType removes the original factory import. Otherwise, removing a
 * wildcard or explicit type import can also drop the import of a constant still used in the source.
 */
public class MigrateLangChain4jConstantImports extends Recipe {
    private static final Set<String> OLD_FACTORIES = Set.of(
            "io.quarkiverse.langfuse.runtime.langchain4j.LangfuseLangchain4jConfigSourceFactory",
            "io.quarkiverse.aitelemetry.langfuse.langchain4j.LangfuseLangchain4jConfigSourceFactory");
    private static final String CORE_FACTORY = "io.quarkiverse.aitelemetry.core.langchain4j.LangChain4jTracingConfigSourceFactory";

    @Override
    public String getDisplayName() {
        return "Migrate LangChain4j tracing constant imports";
    }

    @Override
    public String getDescription() {
        return "Redirects Java and Kotlin imports of Langfuse capture constants to the core tracing factory.";
    }

    @Override
    public TreeVisitor<?, ExecutionContext> getVisitor() {
        return new JavaIsoVisitor<>() {
            @Override
            public J.Import visitImport(J.Import memberImport, ExecutionContext ctx) {
                var name = memberImport.getQualid();
                if ((name.getTarget() instanceof J.FieldAccess owner) && OLD_FACTORIES.stream()
                        .anyMatch(owner::isFullyQualifiedClassReference)) {
                    return memberImport.withQualid(name.withTarget(TypeTree.build(CORE_FACTORY)));
                }
                return memberImport;
            }
        };
    }
}
