package fr.umontpellier.hai704i.comparateur.configuration;

import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

import fr.umontpellier.hai704i.comparateur.client.ClientAgence;

/**
 * Un client par agence, d'après la liste agence.bases : des couples nom=adresse
 * (jamais d'adresse dans le code).
 */
@Configuration
public class Agences {

    @Bean
    List<ClientAgence> clientsAgences(RestClient.Builder builder,
                                      @Value("${agence.bases}") List<String> bases,
                                      @Value("${agence.delai-ms:5000}") long delaiMs) {
        return bases.stream()
                .map(couple -> {
                    int egal = couple.indexOf('=');
                    return new ClientAgence(builder, couple.substring(0, egal),
                            couple.substring(egal + 1), delaiMs);
                })
                .toList();
    }
}