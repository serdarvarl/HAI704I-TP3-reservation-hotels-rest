package fr.umontpellier.hai704i.agence.configuration;

import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

import fr.umontpellier.hai704i.agence.client.ClientHotel;

/**
 * Un client par hôtel, d'après la liste hotel.bases : des couples nom=adresse
 * (jamais d'adresse dans le code).
 */
@Configuration
public class Hotels {

    @Bean
    List<ClientHotel> clientsHotels(RestClient.Builder builder,
                                    @Value("${hotel.bases}") List<String> bases,
                                    @Value("${hotel.delai-ms:2000}") long delaiMs) {
        return bases.stream()
                .map(couple -> {
                    int egal = couple.indexOf('=');
                    return new ClientHotel(builder, couple.substring(0, egal),
                            couple.substring(egal + 1), delaiMs);
                })
                .toList();
    }
}