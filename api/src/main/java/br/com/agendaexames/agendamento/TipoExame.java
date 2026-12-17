package br.com.agendaexames.agendamento;

/**
 * Tipos de exame de imagem oferecidos pela clínica.
 * Cada tipo tem uma duração padrão, usada para calcular o fim do exame
 * e evitar dois exames no mesmo equipamento ao mesmo tempo.
 */
public enum TipoExame {

    RESSONANCIA_MAGNETICA("Ressonância magnética", 45),
    TOMOGRAFIA("Tomografia computadorizada", 30),
    RAIO_X("Raio-X", 15),
    ULTRASSONOGRAFIA("Ultrassonografia", 30),
    MAMOGRAFIA("Mamografia", 20),
    DENSITOMETRIA("Densitometria óssea", 20);

    /** Maior duração entre todos os tipos, usada nas buscas de conflito de horário. */
    public static final int DURACAO_MAXIMA_MINUTOS = 45;

    private final String descricao;
    private final int duracaoMinutos;

    TipoExame(String descricao, int duracaoMinutos) {
        this.descricao = descricao;
        this.duracaoMinutos = duracaoMinutos;
    }

    public String getDescricao() {
        return descricao;
    }

    public int getDuracaoMinutos() {
        return duracaoMinutos;
    }
}
