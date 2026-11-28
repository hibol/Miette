package com.hibol.miette.service;

import java.time.LocalDateTime;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import com.hibol.miette.dto.api.response.PhaseDto;
import com.hibol.miette.dto.api.response.RecipeDto;
import com.hibol.miette.dto.api.response.StepDto;
import com.hibol.miette.dto.api.response.IngredientDto;
import com.hibol.miette.entity.IngredientPhase;
import com.hibol.miette.entity.Phase;
import com.hibol.miette.entity.Recipe;
import com.hibol.miette.entity.RecipeTag;
import com.hibol.miette.entity.Step;
import com.hibol.miette.entity.Tag;
import com.hibol.miette.repository.AssetRepository;
import com.hibol.miette.repository.RecipeRepository;
import com.hibol.miette.repository.TagRepository;


@Service
@RequiredArgsConstructor
@Slf4j
public class RecipeWriteService {

    private final RecipeRepository recipeRepo;
    private final TagRepository tagRepo;
    private final IngredientService ingredientService;
    private final AssetRepository assetRepo;

    @Transactional
    public Recipe update(Long id, RecipeDto dto) {
        Recipe recipe = recipeRepo.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Recette introuvable"));

        // Titre
        recipe.setTitle(dto.title());

        // Updated at / by
        recipe.setUpdatedAt(LocalDateTime.now());
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null) recipe.setUpdatedBy(auth.getName());

        // Tags — clear et recrée
        recipe.getTags().clear();
        for (String tagLabel : dto.tags()) {
            Tag tag = tagRepo.findByLabel(tagLabel).orElseGet(() -> {
                Tag t = new Tag();
                t.setLabel(tagLabel);
                return tagRepo.save(t);
            });
            RecipeTag recipeTag = new RecipeTag();
            recipeTag.setRecipe(recipe);
            recipeTag.setTag(tag);
            recipe.getTags().add(recipeTag);
        }

        // Phases — clear et recrée
        recipe.getPhases().clear();
        for (int i = 0; i < dto.phases().size(); i++) {
            recipe.getPhases().add(buildPhase(dto.phases().get(i), i + 1, recipe));
        }

        Recipe saved = recipeRepo.save(recipe);
        log.info("✅ Recipe {} updated", saved.getId());
        return saved;
    }

    @Transactional
    public void setArchived(Long id, boolean archived) {
        Recipe recipe = recipeRepo.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Recette introuvable"));
        recipe.setArchived(archived);
        recipeRepo.save(recipe);
    }

    public void delete(Long id) {
        Recipe recipe = recipeRepo.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Recette introuvable"));

        List<Long> assetIds = recipe.getAssets().stream()
            .map(ra -> ra.getAsset().getId())
            .toList();

        recipeRepo.delete(recipe); // supprime aussi les RecipeAsset via orphanRemoval
        assetRepo.deleteAllById(assetIds);

        log.info("✅ Recipe {} deleted", id);
    }

    @Transactional
    public Recipe create(RecipeDto dto) {
        Recipe recipe = new Recipe();
        recipe.setTitle(dto.title());
        recipe.setCreatedAt(LocalDateTime.now());
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null) recipe.setCreatedBy(auth.getName());

        // Tags
        for (String tagLabel : dto.tags()) {
            Tag tag = tagRepo.findByLabel(tagLabel).orElseGet(() -> {
                Tag t = new Tag();
                t.setLabel(tagLabel);
                return tagRepo.save(t);
            });
            RecipeTag recipeTag = new RecipeTag();
            recipeTag.setRecipe(recipe);
            recipeTag.setTag(tag);
            recipe.getTags().add(recipeTag);
        }

        // Phases
        for (int i = 0; i < dto.phases().size(); i++) {
            recipe.getPhases().add(buildPhase(dto.phases().get(i), i + 1, recipe));
        }

        Recipe saved = recipeRepo.save(recipe);
        log.info("✅ Recipe {} created", saved.getId());
        return saved;
    }

    /**
     * Construit une Phase à partir d'un PhaseDto.
     * - Les ingrédients avec un label vide sont ignorés (évite de polluer la table ingredient).
     * - L'unité est stockée sur la ligne d'ingrédient de la recette, pas sur l'ingrédient partagé.
     * - Les étapes avec un label vide sont ignorées.
     */
    private Phase buildPhase(PhaseDto dto, int position, Recipe recipe) {
        Phase phase = new Phase();
        phase.setLabel(dto.label());
        phase.setPosition(position);
        phase.setRecipe(recipe);

        int ingPos = 0;
        for (IngredientDto ingDto : dto.ingredients()) {
            if (ingDto.label() == null || ingDto.label().isBlank()) continue;
            ingPos++;

            IngredientPhase ingPhase = new IngredientPhase();
            ingPhase.setIngredient(ingredientService.findOrCreate(ingDto.label()));
            ingPhase.setPhase(phase);
            ingPhase.setQuantity(ingDto.quantity());
            ingPhase.setUnit(ingDto.unit());
            ingPhase.setPosition(ingPos);
            phase.getIngredientPhases().add(ingPhase);
        }

        int stepPos = 0;
        for (StepDto stepDto : dto.steps()) {
            if (stepDto.label() == null || stepDto.label().isBlank()) continue;
            stepPos++;

            Step step = new Step();
            step.setLabel(stepDto.label());
            step.setPosition(stepPos);
            step.setPhase(phase);
            phase.getSteps().add(step);
        }

        return phase;
    }
}