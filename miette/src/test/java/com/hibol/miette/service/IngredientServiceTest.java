package com.hibol.miette.service;

import com.hibol.miette.entity.Ingredient;
import com.hibol.miette.repository.IngredientRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class IngredientServiceTest {

    @Mock IngredientRepository ingredientRepo;

    @InjectMocks IngredientService ingredientService;

    @Test
    void findOrCreate_ingredientInconnu_estCreeEtSauvegarde() {
        // GIVEN — l'ingrédient n'existe pas encore en base
        when(ingredientRepo.findByLabel("Farine")).thenReturn(Optional.empty());
        when(ingredientRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        // WHEN
        Ingredient result = ingredientService.findOrCreate("Farine");

        // THEN
        ArgumentCaptor<Ingredient> captor = ArgumentCaptor.forClass(Ingredient.class);
        verify(ingredientRepo).save(captor.capture());

        assertThat(captor.getValue().getLabel()).isEqualTo("Farine");
        assertThat(result.getLabel()).isEqualTo("Farine");
    }

    @Test
    void findOrCreate_ingredientExistant_estRetourneSansSave() {
        // GIVEN — l'ingrédient existe déjà
        Ingredient existant = new Ingredient();
        existant.setLabel("Sel");
        when(ingredientRepo.findByLabel("Sel")).thenReturn(Optional.of(existant));

        // WHEN
        Ingredient result = ingredientService.findOrCreate("Sel");

        // THEN — aucun save ne doit être appelé (rien à créer)
        verify(ingredientRepo, never()).save(any());
        assertThat(result).isSameAs(existant);
    }

    @Test
    void updateGlutenStrength_ingredientTrouve_valeurMiseAJour() {
        // GIVEN
        Ingredient ing = new Ingredient();
        ing.setLabel("Manitoba");
        when(ingredientRepo.findById(1L)).thenReturn(Optional.of(ing));
        when(ingredientRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        // WHEN
        ingredientService.updateGlutenStrength(1L, 1.0);

        // THEN
        ArgumentCaptor<Ingredient> captor = ArgumentCaptor.forClass(Ingredient.class);
        verify(ingredientRepo).save(captor.capture());
        assertThat(captor.getValue().getGlutenStrength()).isEqualTo(1.0);
    }

    @Test
    void updateGlutenStrength_valeurNull_effaceLaValeur() {
        // GIVEN — on efface une valeur existante en passant null
        Ingredient ing = new Ingredient();
        ing.setLabel("Farine T65");
        ing.setGlutenStrength(0.7);
        when(ingredientRepo.findById(2L)).thenReturn(Optional.of(ing));
        when(ingredientRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        // WHEN
        ingredientService.updateGlutenStrength(2L, null);

        // THEN
        ArgumentCaptor<Ingredient> captor = ArgumentCaptor.forClass(Ingredient.class);
        verify(ingredientRepo).save(captor.capture());
        assertThat(captor.getValue().getGlutenStrength()).isNull();
    }

    @Test
    void updateGlutenStrength_ingredientInconnu_aucunSave() {
        // GIVEN — l'id n'existe pas en base
        when(ingredientRepo.findById(99L)).thenReturn(Optional.empty());

        // WHEN
        ingredientService.updateGlutenStrength(99L, 0.5);

        // THEN — aucune sauvegarde ne doit avoir lieu
        verify(ingredientRepo, never()).save(any());
    }
}
