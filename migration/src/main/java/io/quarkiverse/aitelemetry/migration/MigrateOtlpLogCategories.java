package io.quarkiverse.aitelemetry.migration;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

import org.openrewrite.ExecutionContext;
import org.openrewrite.Recipe;
import org.openrewrite.SourceFile;
import org.openrewrite.Tree;
import org.openrewrite.TreeVisitor;
import org.openrewrite.internal.ListUtils;
import org.openrewrite.properties.tree.Properties;
import org.openrewrite.yaml.tree.Yaml;

/** Moves exact exporter logger keys while leaving overlapping categories for manual review. */
public final class MigrateOtlpLogCategories extends Recipe {
    private static final String CORE = "io.quarkiverse.aitelemetry.core.otel.";
    private static final Map<String, String> CATEGORIES = Map.of(
            "LangfuseOtelConfigSourceFactory", "config",
            "LangfuseSpanProcessor", "processor",
            "LangfuseHttpClientOptionsCustomizer", "transport",
            "FailureLoggingSpanExporter", "transport",
            "FilteringAISpanExporter", "filter",
            "LangfuseAttributeEnrichingSpanExporter", "contributors");
    private static final Pattern LOGGER = Pattern.compile(
            "^(%[^.]+[.])?quarkus[.]log[.]category[.]\\\"?(io[.]quarkiverse[.](?:(?:langfuse[.]runtime|aitelemetry[.]langfuse)[.]otel|aitelemetry[.]core[.]otel)[.]([A-Za-z]+))\\\"?(?:[.][^.]+)?$");

    /** {@inheritDoc} */
    @Override
    public String getDisplayName() {
        return "Migrate Langfuse exporter logging categories";
    }

    /** {@inheritDoc} */
    @Override
    public String getDescription() {
        return "Updates exact exporter class categories and leaves overlapping settings for manual review.";
    }

    /** {@inheritDoc} */
    @Override
    public TreeVisitor<?, ExecutionContext> getVisitor() {
        return new TreeVisitor<Tree, ExecutionContext>() {
            @Override
            public Tree preVisit(Tree tree, ExecutionContext ctx) {
                stopAfterPreVisit();
                if ((tree instanceof SourceFile file) && isApplicationConfig(file)) {
                    var changes = new CategoryChanges();
                    changes.visitConfig(file, false);
                    return changes.visitConfig(file, true);
                }
                return tree;
            }
        };
    }

    private static boolean isApplicationConfig(SourceFile file) {
        var path = file.getSourcePath();
        var name = path.getFileName()
                .toString();
        return name.matches("application.*[.](properties|ya?ml)") || path.endsWith("META-INF/microprofile-config.properties");
    }

    private record Target(String profile, String category) {
    }

    private static final class CategoryChanges {
        private final Map<Target, Set<String>> origins = new HashMap<>();

        private SourceFile visitConfig(SourceFile file, boolean rewrite) {
            if (file instanceof Properties.File properties) {
                return properties.withContent(ListUtils.map(properties.getContent(), content -> {
                    if (content instanceof Properties.Entry entry) {
                        var key = entry.getKeySource();
                        var updated = migrateKey("", key, rewrite);
                        return key.equals(updated) ? entry : entry.withKey(updated);
                    }
                    return content;
                }));
            } else if (file instanceof Yaml.Documents documents) {
                return documents.withDocuments(ListUtils.map(documents.getDocuments(),
                        document -> document.withBlock(visitMapping(document.getBlock(), "", rewrite))));
            }
            return file;
        }

        private Yaml.Block visitMapping(Yaml.Block block, String prefix, boolean rewrite) {
            if (block instanceof Yaml.Mapping mapping) {
                return mapping.withEntries(ListUtils.map(mapping.getEntries(), entry -> {
                    if (entry.getKey() instanceof Yaml.Scalar scalar) {
                        var key = scalar.getValue();
                        var updated = migrateKey(prefix, key, rewrite);
                        if (!key.equals(updated)) {
                            return entry.withKey(scalar.withValue(updated));
                        }
                        return entry.withValue(visitMapping(entry.getValue(), "%s%s.".formatted(prefix, key), rewrite));
                    }
                    return entry;
                }));
            }
            return block;
        }

        private String migrateKey(String prefix, String key, boolean rewrite) {
            var matcher = LOGGER.matcher(prefix.concat(key));
            if (!matcher.matches() || !key.contains(matcher.group(2))) {
                return key;
            }
            var current = matcher.group(2);
            var name = matcher.group(3);
            var category = current.startsWith(CORE) ? name : CATEGORIES.get(name);
            if (category == null) {
                return key;
            }
            var target = new Target(Optional.ofNullable(matcher.group(1)).orElse(""), category);
            if (!rewrite) {
                origins.computeIfAbsent(target, ignored -> new HashSet<>())
                        .add(current);
            } else if (!current.startsWith(CORE) && (origins.get(target).size() == 1)) {
                return key.replace(current, CORE.concat(category));
            }
            return key;
        }
    }
}
