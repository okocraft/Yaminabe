package net.okocraft.yaminabe.paper.plugin;

import io.papermc.paper.plugin.loader.PluginClasspathBuilder;
import io.papermc.paper.plugin.loader.PluginLoader;
import io.papermc.paper.plugin.loader.library.impl.MavenLibraryResolver;
import org.eclipse.aether.artifact.DefaultArtifact;
import org.eclipse.aether.graph.Dependency;
import org.eclipse.aether.graph.Exclusion;
import org.eclipse.aether.repository.RemoteRepository;
import org.jspecify.annotations.NullMarked;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Supplies Configurate's YAML loader when the server does not provide it.
 *
 * <p>Paper 26.4.1 and later provide a fork of it in {@code org.geysermc.configurate.yaml}, so
 * {@code org.spongepowered.configurate.yaml} is missing there. Servers that still provide it are left alone.
 */
@NullMarked
@SuppressWarnings("UnstableApiUsage")
public final class YaminabePaperLoader implements PluginLoader {

    private static final String YAML_LOADER_CLASS = "org.spongepowered.configurate.yaml.YamlConfigurationLoader";

    @Override
    public void classloader(PluginClasspathBuilder classpathBuilder) {
        if (isProvidedByServer()) {
            return;
        }

        classpathBuilder.getContext().getLogger().info("Loading configurate-yaml from Maven Central, because the server does not provide it.");

        var resolver = new MavenLibraryResolver();
        resolver.addRepository(new RemoteRepository.Builder("central", "default", MavenLibraryResolver.MAVEN_CENTRAL_DEFAULT_MIRROR).build());
        // The server provides the core, which configurate-yaml runs on.
        var exclusions = List.of(new Exclusion("org.spongepowered", "configurate-core", "*", "*"));
        resolver.addDependency(new Dependency(new DefaultArtifact("org.spongepowered:configurate-yaml:" + version()), null, null, exclusions));
        classpathBuilder.addLibrary(resolver);
    }

    private boolean isProvidedByServer() {
        try {
            Class.forName(YAML_LOADER_CLASS, false, this.getClass().getClassLoader());
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        }
    }

    private String version() {
        try (var in = this.getClass().getResourceAsStream("/configurate-yaml-version.txt")) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8).strip();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
