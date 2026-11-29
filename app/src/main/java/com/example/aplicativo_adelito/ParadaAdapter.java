package com.example.aplicativo_adelito;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;

import java.util.List;

public class ParadaAdapter extends ArrayAdapter<Registro> {

    public ParadaAdapter(Context context, List<Registro> paradasMaisRecentesPrimeiro) {
        super(context, 0, paradasMaisRecentesPrimeiro);
    }

    @NonNull
    @Override
    public View getView(int position, View convertView, @NonNull ViewGroup parent) {
        if (convertView == null) {
            convertView = LayoutInflater.from(getContext()).inflate(R.layout.item_parada, parent, false);
        }
        Registro registro = getItem(position);
        if (registro == null) return convertView;

        Context contexto = getContext();
        boolean maisRecente = position == 0;
        TextView txtNumero = convertView.findViewById(R.id.txtNumero);
        txtNumero.setText(String.valueOf(getCount() - position));
        txtNumero.setBackgroundResource(maisRecente ? R.drawable.bg_numero_destaque : R.drawable.bg_numero);
        txtNumero.setTextColor(ContextCompat.getColor(contexto, maisRecente ? R.color.branco : R.color.azul));
        convertView.findViewById(R.id.linhaTrajeto).setVisibility(position == getCount() - 1 ? View.INVISIBLE : View.VISIBLE);

        ((TextView) convertView.findViewById(R.id.txtLugar))
                .setText(registro.getCidade().isEmpty() ? Mapas.coordenadas(registro) : registro.getCidade());
        ((TextView) convertView.findViewById(R.id.txtResumo)).setText(contexto.getString(R.string.parada_resumo,
                registro.getDataCriacao(),
                contexto.getString(registro.getCondicao().nome),
                registro.resumoMidias(contexto.getResources())));
        ((TextView) convertView.findViewById(R.id.txtTemperatura))
                .setText(contexto.getString(R.string.temperatura_formato, registro.getTemperatura()));
        return convertView;
    }
}
