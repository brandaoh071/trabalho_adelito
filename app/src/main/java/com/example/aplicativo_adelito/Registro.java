package com.example.aplicativo_adelito;

import android.content.res.Resources;
import android.text.TextUtils;

import java.util.ArrayList;
import java.util.List;

public class Registro {

    private long id;
    private Condicao condicao = Condicao.SOL;
    private int temperatura;
    private String observacao = "";
    private String dataCriacao = "";
    private long momento;
    private Double latitude;
    private Double longitude;
    private String cidade = "";
    private final List<Midia> midias = new ArrayList<>();

    public boolean isNovo() {
        return id == 0;
    }

    public boolean temLocal() {
        return latitude != null && longitude != null;
    }

    public Midia getCapa() {
        return midias.isEmpty() ? null : midias.get(0);
    }

    public String resumoMidias(Resources recursos) {
        int fotos = 0;
        for (Midia midia : midias) {
            if (midia.isFoto()) fotos++;
        }
        int videos = midias.size() - fotos;
        List<String> partes = new ArrayList<>();
        if (fotos > 0) partes.add(recursos.getQuantityString(R.plurals.fotos, fotos, fotos));
        if (videos > 0) partes.add(recursos.getQuantityString(R.plurals.videos, videos, videos));
        return TextUtils.join(", ", partes);
    }

    public long getId() { return id; }
    public Condicao getCondicao() { return condicao; }
    public int getTemperatura() { return temperatura; }
    public String getObservacao() { return observacao; }
    public String getDataCriacao() { return dataCriacao; }
    public long getMomento() { return momento; }
    public Double getLatitude() { return latitude; }
    public Double getLongitude() { return longitude; }
    public String getCidade() { return cidade; }
    public List<Midia> getMidias() { return midias; }

    public void setId(long id) { this.id = id; }
    public void setCondicao(Condicao condicao) { this.condicao = condicao; }
    public void setTemperatura(int temperatura) { this.temperatura = temperatura; }
    public void setObservacao(String observacao) { this.observacao = observacao == null ? "" : observacao; }
    public void setDataCriacao(String dataCriacao) { this.dataCriacao = dataCriacao; }
    public void setMomento(long momento) { this.momento = momento; }
    public void setCidade(String cidade) { this.cidade = cidade == null ? "" : cidade; }

    public void setPosicao(Double latitude, Double longitude) {
        this.latitude = latitude;
        this.longitude = longitude;
    }
}
