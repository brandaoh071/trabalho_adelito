package com.example.aplicativo_adelito;

public class Midia {

    public static final String TIPO_FOTO = "FOTO";
    public static final String TIPO_VIDEO = "VIDEO";

    private long id;
    private final String tipo;
    private final String caminho;

    public Midia(String tipo, String caminho) {
        this.tipo = tipo;
        this.caminho = caminho;
    }

    public Midia(long id, String tipo, String caminho) {
        this(tipo, caminho);
        this.id = id;
    }

    public boolean isFoto() {
        return TIPO_FOTO.equals(tipo);
    }

    public boolean isNova() {
        return id == 0;
    }

    public long getId() { return id; }
    public String getTipo() { return tipo; }
    public String getCaminho() { return caminho; }

    public void setId(long id) { this.id = id; }
}
