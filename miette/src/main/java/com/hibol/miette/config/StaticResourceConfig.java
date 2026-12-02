package com.hibol.miette.config;

import java.time.Duration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.CacheControl;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.resource.CssLinkResourceTransformer;
import org.springframework.web.servlet.resource.ResourceUrlEncodingFilter;
import org.springframework.web.servlet.resource.VersionResourceResolver;

/**
 * Cache navigateur des fichiers statiques.
 *
 * <p>Les fichiers à la racine de /static (feuille de style, SVG, images) sont servis sous une
 * URL contenant le hash de leur contenu (styles-3f2a...css) avec un cache d'un an : le navigateur
 * ne les redemande jamais, et un déploiement qui les modifie change l'URL, donc invalide le cache.
 * Les URL sont réécrites par ResourceUrlEncodingFilter dans les templates Thymeleaf (@{...}) et par
 * CssLinkResourceTransformer pour les url(...) à l'intérieur de styles.css.
 *
 * <p>Les modules JS ne peuvent pas être versionnés de la même façon : leurs import relatifs
 * ('./utils.js') ne passent pas par Thymeleaf. Ils sont donc revalidés à chaque page (304 si
 * inchangés), ce qui évite de mélanger deux versions d'un même graphe de modules après un déploiement.
 */
@Configuration
public class StaticResourceConfig implements WebMvcConfigurer {

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // Le suffixe de hash garde l'extension : styles-<hash>.css, paper-<hash>.webp, etc.
        registry.addResourceHandler("/styles*.css", "/*.svg", "/*.webp")
                .addResourceLocations("classpath:/static/")
                .setCacheControl(CacheControl.maxAge(Duration.ofDays(365)).cachePublic().immutable())
                .resourceChain(true)
                .addResolver(new VersionResourceResolver().addContentVersionStrategy("/**"))
                .addTransformer(new CssLinkResourceTransformer());

        registry.addResourceHandler("/js/**")
                .addResourceLocations("classpath:/static/js/")
                .setCacheControl(CacheControl.noCache());
    }

    /** Réécrit les liens @{/styles.css}, @{/paper.webp}... vers leur URL versionnée. */
    @Bean
    public ResourceUrlEncodingFilter resourceUrlEncodingFilter() {
        return new ResourceUrlEncodingFilter();
    }
}
