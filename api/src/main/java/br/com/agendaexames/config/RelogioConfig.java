package br.com.agendaexames.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.ZoneId;

/**
 * O "relógio" da aplicação vira um bean para os testes poderem fixar a data e hora
 * (assim um teste não quebra só porque o dia mudou).
 */
@Configuration
public class RelogioConfig {

    @Bean
    Clock clock() {
        return Clock.system(ZoneId.of("America/Sao_Paulo"));
    }
}
