package com.example.aplicativo_adelito;

public enum Condicao {
    SOL(R.string.sol, R.drawable.ic_sol, R.color.sol_fundo),
    NUBLADO(R.string.nublado, R.drawable.ic_nublado, R.color.nublado_fundo),
    CHUVA(R.string.chuva, R.drawable.ic_chuva, R.color.azul_claro);

    public final int nome;
    public final int icone;
    public final int fundo;

    Condicao(int nome, int icone, int fundo) {
        this.nome = nome;
        this.icone = icone;
        this.fundo = fundo;
    }
}
