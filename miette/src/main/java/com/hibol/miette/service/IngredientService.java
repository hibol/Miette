package com.hibol.miette.service;

import com.hibol.miette.entity.Ingredient;
import com.hibol.miette.repository.IngredientRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class IngredientService {

    private final IngredientRepository ingredientRepo;

    public List<Ingredient> findAllSorted() {
        return ingredientRepo.findAllByOrderByLabelAsc();
    }

    public List<Ingredient> findFlourIngredients() {
        return ingredientRepo.findFlourIngredients();
    }

    @Transactional
    public void updateGlutenStrength(Long id, Double value) {
        ingredientRepo.findById(id).ifPresent(ing -> {
            ing.setGlutenStrength(value);
            ingredientRepo.save(ing);
        });
    }

    public List<Ingredient> findOrphans() {
        return ingredientRepo.findOrphans();
    }

    @Transactional
    public int deleteOrphans() {
        List<Ingredient> orphans = ingredientRepo.findOrphans();
        ingredientRepo.deleteAll(orphans);
        return orphans.size();
    }

    /**
     * Retourne l'ingrédient existant portant ce label, ou le crée s'il est inconnu.
     * L'unité n'est pas portée par l'ingrédient (partagé entre recettes) mais par
     * sa ligne dans chaque recette (IngredientPhase).
     */
    @Transactional
    public Ingredient findOrCreate(String label) {
        return ingredientRepo.findByLabel(label).orElseGet(() -> {
            Ingredient ing = new Ingredient();
            ing.setLabel(label);
            return ingredientRepo.save(ing);
        });
    }
}
