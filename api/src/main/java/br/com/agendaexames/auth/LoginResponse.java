package br.com.agendaexames.auth;

import java.time.Instant;

public record LoginResponse(String token, String tipo, Instant expiraEm, String nome, String papel) {
}
