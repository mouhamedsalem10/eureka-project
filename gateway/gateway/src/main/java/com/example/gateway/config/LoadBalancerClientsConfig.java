package com.example.gateway.config;

import org.springframework.cloud.loadbalancer.annotation.LoadBalancerClient;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

/**
 * Partie 3 - Question 3 : stratégie de load balancing propre au service "candidat".
 *
 * Activée uniquement avec le profil "random-lb" afin de pouvoir d'abord observer
 * l'algorithme par défaut (question 2.b), puis tester Random :
 *
 *   mvnw spring-boot:run -Dspring-boot.run.profiles=random-lb
 *
 * IMPORTANT : la classe passée dans "configuration" (CandidatLoadBalancerConfig)
 * ne doit PAS être un @Configuration scanné par le contexte principal, sinon elle
 * deviendrait la stratégie de TOUS les services. D'où cette classe séparée.
 */
@Configuration
@Profile("random-lb")
@LoadBalancerClient(name = "candidat", configuration = CandidatLoadBalancerConfig.class)
public class LoadBalancerClientsConfig {
}
