package com.hibol.miette.dto;

import com.hibol.miette.dto.api.response.RecipeDto;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Régression : le front envoie une nouvelle recette (création ou collage)
 * sans le champ "archived". Avec Jackson 3, un champ primitif absent d'un record
 * est traité comme null et provoque "Cannot map `null` into type `boolean`".
 */
class RecipeDtoDeserializationTest {

    private final ObjectMapper mapper = JsonMapper.builder().build();

    @Test
    void deserialize_sansChampArchived_ne_plante_pas() throws Exception {
        // GIVEN : le JSON tel que l'envoie le front pour une nouvelle recette
        String json = """
            {"id":null,"title":"Briochettes","tags":[],"assets":[],"phases":[]}
            """;

        // WHEN
        RecipeDto dto = mapper.readValue(json, RecipeDto.class);

        // THEN
        assertThat(dto.title()).isEqualTo("Briochettes");
        assertThat(dto.archived()).isNull();
    }
}
